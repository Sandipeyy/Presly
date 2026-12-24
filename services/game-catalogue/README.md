# Presly Game Catalogue

A small Cloudflare Worker that supplies the console game list used by Presly.

## Routes

- `GET /` — API name, status, provider, and available routes.
- `GET /health` — basic deployment check.
- `GET /games` — returns the existing Android response shape:

```json
[
  {
    "label": "playstation-5",
    "link": "https://...",
    "title": "Example game"
  }
]
```

The worker keeps the Android response shape unchanged. It returns one supported console platform per title because the current Android selection model identifies entries by game title. When a game supports several consoles, the worker uses a fixed preference order rather than returning duplicate titles. The catalogue includes current consoles and selected legacy systems: PlayStation 2/3/4/5, Xbox, Xbox 360/One/Series, Nintendo Switch, Wii/Wii U, Nintendo DS/3DS, GameCube, Game Boy Advance, PSP, and PlayStation Vita. The catalogue combines two RAWG result sets—recently added games and games ordered by release date—then merges duplicates. Game titles are normalized with Unicode NFKC and whitespace cleanup before duplicate detection; distinct edition subtitles are kept separate. When duplicate records are merged, a valid primary background image is preferred over an additional image, regardless of which record supplies it. If no primary image is available, the worker uses RAWG’s additional background image when supplied.

## Data source

Game metadata and artwork URLs come from the RAWG API. The API key is a Cloudflare Worker secret; it must never be added to the Android app or committed to this repository.

The console catalogue screen includes a clickable RAWG attribution link. Keep it visible whenever RAWG data or artwork is used. The Worker is deployed at `https://presly.977senpai.workers.dev`, and Android uses it for game catalogue requests. Other shared API routes continue to use the existing Kizzy service. Review RAWG's current API terms before public use:

- https://rawg.io/apidocs
- https://rawg.io/tos_api

This worker is intended only for Presly. It is not a general-purpose data API and must not be used to redistribute RAWG data to other products or businesses.

## Tests

Run the Worker tests from this directory:

```sh
npm install
npm test
```

The tests cover the API root and health routes, current and legacy platform mapping, duplicate titles, artwork URL validation, caching, and upstream failures. They use mocked RAWG responses and do not require an API key or Cloudflare account.

## Deploy

Install Wrangler, authenticate with Cloudflare, then run:

```sh
npx wrangler secret put RAWG_API_KEY
npx wrangler deploy
```

Check the deployment with `/health`, then `/games`.

## Caching and limits

Successful catalogue responses are cached for six hours at the Cloudflare edge. The worker starts with one 40-game page for each of two feeds: one ordered by when RAWG added the record and one ordered by release date. It requests page two for a feed only when that feed’s first page is full. A refresh therefore uses two requests normally and at most four when both feeds have another full page. The combined results are deduplicated before they reach Android. The six-hour cache reduces repeat requests, although Cloudflare edge caches are location-specific and do not guarantee a single global refresh.

The Android app uses a separate games-only base URL for this Worker. Keep the shared Kizzy API base URL for unrelated routes such as `/image`, `/upload`, `/user`, and `/contributors`; do not replace the shared `BASE_URL`.
