# Presly Game Catalogue

A small Cloudflare Worker that supplies the console game list used by Presly.

## Routes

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

The worker keeps the Android contract unchanged. It returns one supported console platform per title because the current Android selection model identifies entries by game title. When a game supports several consoles, the worker uses a fixed preference order rather than returning duplicate titles.

## Data source

Game metadata and artwork URLs come from the RAWG API. The API key is a Cloudflare Worker secret; it must never be added to the Android app or committed to this repository.

RAWG attribution and an active link to RAWG must be visible in the Presly game catalogue UI before this endpoint is used in a public app release. Review RAWG's current API terms before deployment:

- https://rawg.io/apidocs
- https://rawg.io/tos_api

This worker is intended only for Presly. It is not a general-purpose data API and must not be used to redistribute RAWG data to other products or businesses.

## Tests

Run the Worker tests from this directory:

```sh
npm install
npm test
```

The tests cover route handling, platform mapping, duplicate titles, artwork URL validation, caching, and upstream failures. They use mocked RAWG responses and do not require an API key or Cloudflare account.

## Deploy

Install Wrangler, authenticate with Cloudflare, then run:

```sh
npx wrangler secret put RAWG_API_KEY
npx wrangler deploy
```

Check the deployment with `/health`, then `/games`.

## Caching and limits

Successful catalogue responses are cached for six hours at the Cloudflare edge. The worker requests one page of 40 recently added console games. This keeps provider traffic low while allowing the catalogue to refresh without an Android app update.

The Android app must continue using the existing Kizzy API base URL for unrelated routes such as `/image`, `/upload`, `/user`, and `/contributors`. When the worker is deployed, configure a separate games-only base URL; do not replace the shared `BASE_URL`.
