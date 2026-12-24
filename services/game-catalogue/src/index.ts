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
  platforms?: RawgPlatform[] | null;
}

interface RawgResponse {
  results?: RawgGame[];
}

interface PreslyGame {
  label: string;
  link: string | null;
  title: string;
}

const CACHE_TTL_SECONDS = 6 * 60 * 60;
const PAGE_SIZE = 40;

// Presly currently selects games by title, so the catalogue must not return
// multiple entries with the same normalized title.
const PLATFORM_PRIORITY: Record<string, number> = {
  "playstation-5": 1,
  "xbox-series-x": 2,
  "xbox-series-s": 3,
  "nintendo-switch": 4,
  "playstation-4": 5,
  "xbox-one": 6,
  "nintendo-3ds": 7,
  "wii-u": 8,
};

function toPreslyLabel(platforms: RawgPlatform[] | null | undefined): string | null {
  const supported = (platforms ?? [])
    .map((entry) => entry.platform?.slug?.toLowerCase())
    .filter((slug): slug is string => Boolean(slug && slug in PLATFORM_PRIORITY))
    .sort((a, b) => PLATFORM_PRIORITY[a] - PLATFORM_PRIORITY[b]);

  const selected = supported[0];
  if (!selected) return null;

  if (selected === "xbox-series-x" || selected === "xbox-series-s" || selected === "xbox-one") {
    return "xbox";
  }

  if (selected === "wii-u") return "wii";
  return selected;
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

function toPreslyGames(results: RawgGame[]): PreslyGame[] {
  const seenTitles = new Set<string>();
  const games: PreslyGame[] = [];

  for (const game of results) {
    const title = game.name?.trim().replace(/\s+/g, " ");
    const label = toPreslyLabel(game.platforms);
    const titleKey = title?.normalize("NFKC").toLowerCase();

    if (!title || !label || !titleKey || seenTitles.has(titleKey)) continue;
    seenTitles.add(titleKey);

    games.push({
      label,
      link: toArtworkUrl(game.background_image),
      title,
    });
  }

  return games;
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

    const rawgUrl = new URL("https://api.rawg.io/api/games");
    rawgUrl.searchParams.set("key", env.RAWG_API_KEY);
    rawgUrl.searchParams.set("parent_platforms", "2,3,7");
    rawgUrl.searchParams.set("ordering", "-added");
    rawgUrl.searchParams.set("page_size", String(PAGE_SIZE));

    try {
      const upstream = await fetch(rawgUrl, {
        headers: {
          Accept: "application/json",
          "User-Agent": "Presly-Android-Game-Catalogue",
        },
      });

      if (!upstream.ok) {
        return json({ error: "Game catalogue provider is unavailable" }, 502);
      }

      const payload = (await upstream.json()) as RawgResponse;
      if (!Array.isArray(payload.results)) {
        return json({ error: "Game catalogue provider returned an invalid response" }, 502);
      }

      const games = toPreslyGames(payload.results);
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
