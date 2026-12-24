interface Env {
  RAWG_API_KEY: string;
}

interface RawgPlatform {
  platform?: {
    slug?: string;
  };
}

interface RawgGame {
  name?: string;
  background_image?: string | null;
  background_image_additional?: string | null;
  platforms?: Array<RawgPlatform | null> | null;
}

interface RawgResponse {
  results?: Array<RawgGame | null>;
}

interface PreslyGame {
  label: string;
  link: string | null;
  title: string;
}

const CACHE_TTL_SECONDS = 6 * 60 * 60;
const PAGE_SIZE = 40;
const CATALOGUE_ORDERINGS = ["-added", "-released"] as const;

// Presly currently selects games by title, so the catalogue must not return
// multiple entries with the same normalized title.
const PLATFORM_PRIORITY: Record<string, number> = {
  "playstation-5": 1,
  playstation5: 1,
  "xbox-series-x": 2,
  "xbox-series-s": 3,
  "nintendo-switch": 4,
  "playstation-4": 5,
  playstation4: 5,
  "xbox-one": 6,
  "nintendo-3ds": 7,
  "wii-u": 8,
  playstation3: 9,
  xbox360: 10,
  wii: 11,
  "nintendo-ds": 12,
  playstation2: 13,
  psp: 14,
  vita: 15,
  gamecube: 16,
  "game-boy-advance": 17,
  xbox: 18,
};

function toPreslyPlatform(
  platforms: Array<RawgPlatform | null> | null | undefined
): { label: string; priority: number } | null {
  const supported = (platforms ?? [])
    .map((entry) => {
      const slug = entry?.platform?.slug;
      return typeof slug === "string" ? slug.toLowerCase() : undefined;
    })
    .filter((slug): slug is string => Boolean(slug && Object.hasOwn(PLATFORM_PRIORITY, slug)))
    .sort((a, b) => PLATFORM_PRIORITY[a] - PLATFORM_PRIORITY[b]);

  const selected = supported[0];
  if (!selected) return null;

  const labelAliases: Record<string, string> = {
    playstation5: "playstation-5",
    playstation4: "playstation-4",
    "xbox-series-x": "xbox",
    "xbox-series-s": "xbox",
    "xbox-one": "xbox",
    "wii-u": "wii-u",
    playstation3: "playstation-3",
    xbox360: "xbox-360",
    playstation2: "playstation-2",
    vita: "playstation-vita",
  };
  const label = labelAliases[selected] ?? selected;

  return { label, priority: PLATFORM_PRIORITY[selected] };
}

function toArtworkUrl(value: string | null | undefined): string | null {
  if (!value) return null;

  try {
    const url = new URL(value);
    return url.protocol === "https:" ? url.toString() : null;
  } catch {
    return null;
  }
}

interface GameArtwork {
  url: string;
  quality: 1 | 2;
}

function toGameArtwork(game: RawgGame): GameArtwork | null {
  const primary = toArtworkUrl(game.background_image);
  if (primary) return { url: primary, quality: 2 };

  const additional = toArtworkUrl(game.background_image_additional);
  return additional ? { url: additional, quality: 1 } : null;
}

function toPreslyGames(results: Array<RawgGame | null>): PreslyGame[] {
  const selectedGames = new Map<
    string,
    { game: PreslyGame; priority: number; artworkQuality: 0 | 1 | 2 }
  >();

  for (const game of results) {
    if (!game || typeof game !== "object") continue;

    const title = typeof game.name === "string"
      ? game.name.trim().replace(/\s+/g, " ")
      : "";
    const platform = toPreslyPlatform(game.platforms);
    const titleKey = title?.normalize("NFKC").toLowerCase();

    if (!title || !platform || !titleKey) continue;

    const current = selectedGames.get(titleKey);
    const artwork = toGameArtwork(game);

    if (current) {
      if (artwork && artwork.quality > current.artworkQuality) {
        current.game.link = artwork.url;
        current.artworkQuality = artwork.quality;
      }

      if (current.priority <= platform.priority) continue;

      selectedGames.set(titleKey, {
        priority: platform.priority,
        artworkQuality: Math.max(current.artworkQuality, artwork?.quality ?? 0) as 0 | 1 | 2,
        game: {
          label: platform.label,
          link: current.game.link,
          title: current.game.title,
        },
      });
      continue;
    }

    selectedGames.set(titleKey, {
      priority: platform.priority,
      artworkQuality: artwork?.quality ?? 0,
      game: {
        label: platform.label,
        link: artwork?.url ?? null,
        title,
      },
    });
  }

  return Array.from(selectedGames.values(), ({ game }) => game);
}

async function fetchRawgPage(
  apiKey: string,
  ordering: string,
  page: number
): Promise<Array<RawgGame | null>> {
  const rawgUrl = new URL("https://api.rawg.io/api/games");
  rawgUrl.searchParams.set("key", apiKey);
  rawgUrl.searchParams.set("parent_platforms", "2,3,7");
  rawgUrl.searchParams.set("ordering", ordering);
  rawgUrl.searchParams.set("page", String(page));
  rawgUrl.searchParams.set("page_size", String(PAGE_SIZE));

  const upstream = await fetch(rawgUrl, {
    headers: {
      Accept: "application/json",
      "User-Agent": "Presly-Android-Game-Catalogue",
    },
  });

  if (!upstream.ok) {
    throw new Error("Game catalogue provider is unavailable");
  }

  const payload = (await upstream.json()) as RawgResponse;
  if (!payload || !Array.isArray(payload.results)) {
    throw new Error("Game catalogue provider returned an invalid response");
  }

  return payload.results;
}

async function fetchRawgFeed(apiKey: string, ordering: string): Promise<Array<RawgGame | null>> {
  const firstPage = await fetchRawgPage(apiKey, ordering, 1);
  if (firstPage.length < PAGE_SIZE) return firstPage;

  // Only pay for a second page when the first page is full.
  const secondPage = await fetchRawgPage(apiKey, ordering, 2);
  return [...firstPage, ...secondPage];
}

function json(body: unknown, status = 200, headers: HeadersInit = {}): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "X-Content-Type-Options": "nosniff",
      ...headers,
    },
  });
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);

    if (request.method !== "GET") {
      return json({ error: "Method not allowed" }, 405, { Allow: "GET" });
    }

    if (url.pathname === "/") {
      return json({
        name: "Presly API",
        status: "ok",
        provider: "RAWG",
        endpoints: {
          health: "/health",
          games: "/games",
        },
      });
    }

    if (url.pathname === "/health") {
      return json({ status: "ok" });
    }

    if (url.pathname !== "/games") {
      return json({ error: "Not found" }, 404);
    }

    if (!env.RAWG_API_KEY) {
      return json({ error: "Game catalogue is not configured" }, 503);
    }

    const cacheKey = new Request(new URL("/games", url.origin).toString(), {
      method: "GET",
    });
    const cache = caches.default;
    try {
      const cached = await cache.match(cacheKey);
      if (cached) return cached;
    } catch {
      // A cache outage should not make the catalogue unavailable.
    }

    try {
      const resultSets = await Promise.all(
        CATALOGUE_ORDERINGS.map((ordering) => fetchRawgFeed(env.RAWG_API_KEY, ordering))
      );
      const games = toPreslyGames(resultSets.flat());
      const response = json(games, 200, {
        "Cache-Control": `public, max-age=${CACHE_TTL_SECONDS}, s-maxage=${CACHE_TTL_SECONDS}`,
      });

      try {
        await cache.put(cacheKey, response.clone());
      } catch {
        // Return fresh data even when the cache cannot store it.
      }
      return response;
    } catch {
      return json({ error: "Unable to load the game catalogue" }, 502);
    }
  },
};
