import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import worker from "./index";

const cache = {
  match: vi.fn(),
  put: vi.fn(),
};

const env = { RAWG_API_KEY: "test-key" };

function request(path: string, method = "GET") {
  return new Request(`https://presly.example${path}`, { method });
}

function rawgResponse(results: unknown) {
  return new Response(JSON.stringify({ results }), {
    status: 200,
    headers: { "Content-Type": "application/json" },
  });
}

describe("game catalogue worker", () => {
  beforeEach(() => {
    cache.match.mockReset().mockResolvedValue(undefined);
    cache.put.mockReset().mockResolvedValue(undefined);
    vi.stubGlobal("caches", { default: cache });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("returns service information from the API root without calling RAWG", async () => {
    const fetchMock = vi.fn();
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/"), env);
    expect(response.status).toBe(200);
    await expect(response.json()).resolves.toEqual({
      name: "Presly API",
      status: "ok",
      provider: "RAWG",
      endpoints: {
        health: "/health",
        games: "/games",
      },
    });
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("returns a healthy status without calling RAWG", async () => {
    const fetchMock = vi.fn();
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/health"), env);
    expect(response.status).toBe(200);
    await expect(response.json()).resolves.toEqual({ status: "ok" });
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("rejects methods other than GET", async () => {
    const response = await worker.fetch(request("/games", "POST"), env);
    expect(response.status).toBe(405);
    expect(response.headers.get("Allow")).toBe("GET");
  });

  it("returns 404 for unknown routes", async () => {
    const response = await worker.fetch(request("/unknown"), env);
    expect(response.status).toBe(404);
  });

  it("reports a missing RAWG key without making an upstream request", async () => {
    const fetchMock = vi.fn();
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), { RAWG_API_KEY: "" });
    expect(response.status).toBe(503);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("maps supported platforms and returns the existing Android shape", async () => {
    const fetchMock = vi.fn().mockImplementation(() => rawgResponse([
      {
        name: "  Example   Game ",
        background_image: "https://media.example/game.jpg",
        platforms: [
          { platform: { slug: "playstation-4" } },
          { platform: { slug: "playstation-5" } },
        ],
      },
      {
        name: "Another Game",
        background_image: "http://media.example/unsafe.jpg",
        platforms: [{ platform: { slug: "xbox-series-x" } }],
      },
      {
        name: "Unsupported",
        platforms: [{ platform: { slug: "pc" } }],
      },
    ])));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    expect(response.status).toBe(200);
    await expect(response.json()).resolves.toEqual([
      {
        label: "playstation-5",
        link: "https://media.example/game.jpg",
        title: "Example Game",
      },
      {
        label: "xbox",
        link: null,
        title: "Another Game",
      },
    ]);
    expect(response.headers.get("Cache-Control")).toContain("21600");
    expect(cache.put).toHaveBeenCalledOnce();
    expect(fetchMock).toHaveBeenCalledTimes(2);
    const requestedOrderings = fetchMock.mock.calls
      .map(([url]) => new URL(String(url)).searchParams.get("ordering"));
    expect(requestedOrderings).toEqual(["-added", "-released"]);
    for (const [url] of fetchMock.mock.calls) {
      const parsed = new URL(String(url));
      expect(parsed.searchParams.get("page_size")).toBe("40");
      expect(parsed.searchParams.get("page")).toBe("1");
      expect(parsed.searchParams.get("parent_platforms")).toBe("2,3,7");
    }
  });

  it("fetches a second page only when a feed's first page is full", async () => {
    const fullPage = Array.from({ length: 40 }, (_, index) => ({
      name: `Page One Game ${index + 1}`,
      platforms: [{ platform: { slug: "playstation-5" } }],
    }));
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(rawgResponse(fullPage))
      .mockResolvedValueOnce(rawgResponse([
        { name: "Release Feed Game", platforms: [{ platform: { slug: "playstation-4" } }] },
      ]))
      .mockResolvedValueOnce(rawgResponse([
        { name: "Page Two Game", platforms: [{ platform: { slug: "xbox-one" } }] },
      ]));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    const games = await response.json() as Array<{ title: string }>;
    expect(response.status).toBe(200);
    expect(games).toHaveLength(42);
    expect(games.some((game) => game.title === "Page Two Game")).toBe(true);
    expect(fetchMock).toHaveBeenCalledTimes(3);
    const requestedPages = fetchMock.mock.calls.map(([url]) => {
      const parsed = new URL(String(url));
      return [parsed.searchParams.get("ordering"), parsed.searchParams.get("page")];
    });
    expect(requestedPages).toEqual([
      ["-added", "1"],
      ["-released", "1"],
      ["-added", "2"],
    ]);
  });

  it("keeps every supported RAWG console slug mapped to an Android platform label", async () => {
    const cases = [
      ["PlayStation 5 hyphenated", "playstation-5", "playstation-5"],
      ["PlayStation 5 compact", "playstation5", "playstation-5"],
      ["Xbox Series X", "xbox-series-x", "xbox"],
      ["Xbox Series S", "xbox-series-s", "xbox"],
      ["Nintendo Switch", "nintendo-switch", "nintendo-switch"],
      ["PlayStation 4 hyphenated", "playstation-4", "playstation-4"],
      ["PlayStation 4 compact", "playstation4", "playstation-4"],
      ["Xbox One", "xbox-one", "xbox"],
      ["Nintendo 3DS", "nintendo-3ds", "nintendo-3ds"],
      ["Wii U", "wii-u", "wii-u"],
      ["PlayStation 3", "playstation3", "playstation-3"],
      ["Xbox 360", "xbox360", "xbox-360"],
      ["Wii", "wii", "wii"],
      ["Nintendo DS", "nintendo-ds", "nintendo-ds"],
      ["PlayStation 2", "playstation2", "playstation-2"],
      ["PSP", "psp", "psp"],
      ["PlayStation Vita", "vita", "playstation-vita"],
      ["GameCube", "gamecube", "gamecube"],
      ["Game Boy Advance", "game-boy-advance", "game-boy-advance"],
      ["Original Xbox", "xbox", "xbox"],
    ] as const;
    const results = cases.map(([name, slug]) => ({
      name,
      platforms: [{ platform: { slug } }],
    }));
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(rawgResponse(results))
      .mockResolvedValueOnce(rawgResponse([]));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    const games = await response.json() as Array<{ title: string; label: string }>;

    expect(response.status).toBe(200);
    expect(games).toEqual(cases.map(([title, , label]) => ({ title, label })));
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });

  it("includes supported legacy consoles with distinct platform labels", async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(rawgResponse([
        { name: "PlayStation 3 Game", platforms: [{ platform: { slug: "playstation3" } }] },
        { name: "Xbox 360 Game", platforms: [{ platform: { slug: "xbox360" } }] },
        { name: "Wii Game", platforms: [{ platform: { slug: "wii" } }] },
        { name: "Wii U Game", platforms: [{ platform: { slug: "wii-u" } }] },
        { name: "Nintendo DS Game", platforms: [{ platform: { slug: "nintendo-ds" } }] },
        { name: "PlayStation 2 Game", platforms: [{ platform: { slug: "playstation2" } }] },
      ]))
      .mockResolvedValueOnce(rawgResponse([]));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    await expect(response.json()).resolves.toEqual([
      { label: "playstation-3", link: null, title: "PlayStation 3 Game" },
      { label: "xbox-360", link: null, title: "Xbox 360 Game" },
      { label: "wii", link: null, title: "Wii Game" },
      { label: "wii-u", link: null, title: "Wii U Game" },
      { label: "nintendo-ds", link: null, title: "Nintendo DS Game" },
      { label: "playstation-2", link: null, title: "PlayStation 2 Game" },
    ]);
  });

  it("removes duplicate titles regardless of RAWG slug or letter case", async () => {
    vi.stubGlobal("fetch", vi.fn().mockImplementation(() => rawgResponse([
      {
        name: "Same Game",
        background_image: "https://media.example/xbox.jpg",
        platforms: [{ platform: { slug: "xbox-series-x" } }],
      },
      {
        name: " same   game ",
        background_image: "https://media.example/playstation.jpg",
        platforms: [{ platform: { slug: "playstation-5" } }],
      },
    ])));

    const response = await worker.fetch(request("/games"), env);
    const games = await response.json() as Array<{ title: string; label: string; link: string }>;
    expect(games).toHaveLength(1);
    expect(games[0]).toEqual({
      title: "Same Game",
      label: "playstation-5",
      link: "https://media.example/playstation.jpg",
    });
  });


  it("normalizes Unicode compatibility characters and spaces before deduplication", async () => {
    const fetchMock = vi.fn().mockImplementation(() => rawgResponse([
      {
        name: "Ｆｉｎａｌ　Ｆａｎｔａｓｙ VII",
        platforms: [{ platform: { slug: "xbox-series-x" } }],
      },
      {
        name: "Final Fantasy VII",
        platforms: [{ platform: { slug: "playstation-5" } }],
      },
    ]));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    await expect(response.json()).resolves.toEqual([
      {
        label: "playstation-5",
        link: null,
        title: "Final Fantasy VII",
      },
    ]);
  });

  it("does not merge titles with distinct edition subtitles", async () => {
    const fetchMock = vi.fn().mockImplementation(() => rawgResponse([
      {
        name: "Example Game",
        platforms: [{ platform: { slug: "playstation-5" } }],
      },
      {
        name: "Example Game: Remastered",
        platforms: [{ platform: { slug: "playstation-5" } }],
      },
    ]));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    await expect(response.json()).resolves.toEqual([
      { label: "playstation-5", link: null, title: "Example Game" },
      { label: "playstation-5", link: null, title: "Example Game: Remastered" },
    ]);
  });

  it("uses additional RAWG artwork when the primary image is unavailable", async () => {
    const fetchMock = vi.fn().mockImplementation(() => rawgResponse([
      {
        name: "Additional Artwork Game",
        background_image: "http://media.example/insecure.jpg",
        background_image_additional: "https://media.example/alternate.jpg",
        platforms: [{ platform: { slug: "playstation-5" } }],
      },
      {
        name: "Fallback Artwork Game",
        background_image_additional: "https://media.example/fallback.jpg",
        platforms: [{ platform: { slug: "xbox-one" } }],
      },
    ]));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    await expect(response.json()).resolves.toEqual([
      {
        label: "playstation-5",
        link: "https://media.example/alternate.jpg",
        title: "Additional Artwork Game",
      },
      {
        label: "xbox",
        link: "https://media.example/fallback.jpg",
        title: "Fallback Artwork Game",
      },
    ]);
  });

  it("keeps primary artwork when a preferred platform only has an additional image", async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(rawgResponse([
        {
          name: "Artwork Quality Game",
          background_image_additional: "https://media.example/additional.jpg",
          platforms: [{ platform: { slug: "playstation-5" } }],
        },
      ]))
      .mockResolvedValueOnce(rawgResponse([
        {
          name: "Artwork Quality Game",
          background_image: "https://media.example/primary.jpg",
          platforms: [{ platform: { slug: "playstation-4" } }],
        },
      ]));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    await expect(response.json()).resolves.toEqual([
      {
        label: "playstation-5",
        link: "https://media.example/primary.jpg",
        title: "Artwork Quality Game",
      },
    ]);
  });

  it("upgrades additional artwork when a primary image appears in another record", async () => {
    const fetchMock = vi.fn().mockImplementation(() => rawgResponse([
      {
        name: "Artwork Upgrade Game",
        background_image_additional: "https://media.example/additional.jpg",
        platforms: [{ platform: { slug: "playstation-5" } }],
      },
      {
        name: "Artwork Upgrade Game",
        background_image: "https://media.example/primary.jpg",
        platforms: [{ platform: { slug: "playstation-4" } }],
      },
    ]));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    await expect(response.json()).resolves.toEqual([
      {
        label: "playstation-5",
        link: "https://media.example/primary.jpg",
        title: "Artwork Upgrade Game",
      },
    ]);
  });

  it("merges artwork across the added and release feeds", async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(rawgResponse([
        {
          name: "Cross-feed Game",
          platforms: [{ platform: { slug: "xbox-series-x" } }],
        },
      ]))
      .mockResolvedValueOnce(rawgResponse([
        {
          name: "Cross-feed Game",
          background_image: "https://media.example/cover.jpg",
          platforms: [{ platform: { slug: "playstation-5" } }],
        },
      ]));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    await expect(response.json()).resolves.toEqual([
      {
        label: "playstation-5",
        link: "https://media.example/cover.jpg",
        title: "Cross-feed Game",
      },
    ]);
  });

  it("ignores malformed platform entries and inherited object keys", async () => {
    vi.stubGlobal("fetch", vi.fn().mockImplementation(() => rawgResponse([
      {
        name: "Safe Game",
        platforms: [
          null,
          { platform: { slug: "toString" } },
          { platform: { slug: "playstation-5" } },
        ],
      },
      {
        name: "Unsupported Prototype Key",
        platforms: [{ platform: { slug: "constructor" } }],
      },
    ])));

    const response = await worker.fetch(request("/games"), env);
    expect(response.status).toBe(200);
    await expect(response.json()).resolves.toEqual([
      { label: "playstation-5", link: null, title: "Safe Game" },
    ]);
  });

  it("returns 502 when RAWG responds with an error", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(new Response("Unavailable", { status: 429 })));

    const response = await worker.fetch(request("/games"), env);
    expect(response.status).toBe(502);
  });

  it("returns 502 when RAWG returns an invalid payload", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(new Response(JSON.stringify({ results: {} }))));

    const response = await worker.fetch(request("/games"), env);
    expect(response.status).toBe(502);
  });

  it("returns 502 when the upstream request throws", async () => {
    vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new Error("network failure")));

    const response = await worker.fetch(request("/games"), env);
    expect(response.status).toBe(502);
  });

  it("serves a cached response without contacting RAWG", async () => {
    const cached = new Response("[]", { status: 200 });
    cache.match.mockResolvedValue(cached);
    const fetchMock = vi.fn();
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    expect(response).toBe(cached);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("continues when the cache cannot be read", async () => {
    cache.match.mockRejectedValue(new Error("cache unavailable"));
    const fetchMock = vi.fn().mockImplementation(() => rawgResponse([
      { name: "Fresh Game", platforms: [{ platform: { slug: "playstation-5" } }] },
    ]));
    vi.stubGlobal("fetch", fetchMock);

    const response = await worker.fetch(request("/games"), env);
    expect(response.status).toBe(200);
    await expect(response.json()).resolves.toEqual([
      { label: "playstation-5", link: null, title: "Fresh Game" },
    ]);
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });

  it("returns fresh data when the cache cannot store it", async () => {
    cache.put.mockRejectedValue(new Error("cache unavailable"));
    vi.stubGlobal("fetch", vi.fn().mockImplementation(() => rawgResponse([
      { name: "Fresh Game", platforms: [{ platform: { slug: "playstation-5" } }] },
    ])));

    const response = await worker.fetch(request("/games"), env);
    expect(response.status).toBe(200);
    await expect(response.json()).resolves.toEqual([
      { label: "playstation-5", link: null, title: "Fresh Game" },
    ]);
  });

});
