# Milestone 3 API contracts — verified 2026-12-23

Verified against public documentation and schemas; no authenticated API calls were made.

| Service | Verified contract | Limits and app policy |
| --- | --- | --- |
| [OpenRouter OpenAPI](https://openrouter.ai/openapi.json), [Response Healing](https://openrouter.ai/docs/guides/features/plugins/response-healing) | Bearer-auth `POST /api/v1/chat/completions`; `messages`, `response_format.type=json_schema`, nested `json_schema.strict`, `provider.require_parameters`, `plugins: [{"id":"response-healing"}]`. Read `choices[].message.content` and `finish_reason`. Healing requires non-streaming. `max_tokens` is deprecated in the schema; use `max_completion_tokens`. | Context/output maxima and structured-output support depend on the selected model/provider. App caps article input at 32,000 UTF-16 units (without splitting surrogate pairs), requests up to 10,000 completion tokens and uses at most 300 entries. No app-level retry or model switch. |
| [TMDb v3 index](https://developer.themoviedb.org/llms.txt), [movie search](https://developer.themoviedb.org/reference/search-movie), [TV search](https://developer.themoviedb.org/reference/search-tv) | Bearer-auth `GET /3/search/movie?query=…&year=…` and `GET /3/search/tv?query=…&first_air_date_year=…`. Read `results` with `id`, `title`/`name`, `release_date`/`first_air_date`, `poster_path` (nullable) and `popularity`. | One page per query; retry once without the year only if the filtered result page is empty. Titles sent for matching are limited to 300 characters by the app. |
| [MDBList docs](https://api.mdblist.com/docs/), [live schema used by docs](https://api.mdblist.com/schema/?format=json), [examples](https://github.com/linaspurinis/api.mdblist.com/blob/main/apiary.apib), [usage limits](https://docs.mdblist.com/docs/api) | `POST /tmdb/movie/` or `/tmdb/show/` with `apikey` query parameter and `{"ids":[278,238,424]}` as JSON. Live schema specifies integer TMDb IDs (the older Trakt example uses strings) and a top-level response array. Correlate via `ids.tmdb`, **not** the top-level MDBList `id`; read `ratings[].source`, optional `score`, and `url`. | Non-empty batches of **at most 200 IDs**; the app deduplicates IDs and splits by media type. The documented free daily limit is 1,000 requests; limits vary by tier, and the service can return 429. No retry on quota failure. |

Of the article data, only the supplied text and selected media type go to OpenRouter. TMDb
receives title queries and optional years; MDBList receives TMDb IDs. The cache stores extracted titles and
results, not the article body. No HTTP logger is installed, and HTTP redirects are disabled to
avoid forwarding credentials to another origin.
