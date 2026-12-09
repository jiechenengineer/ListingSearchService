# MLS Listing Search

A runnable Spring Boot REST application with a browser-based search page. It contains synthetic listings from multiple MLS feeds; it does not connect to a real MLS provider.

The application registers a UTC `Clock` bean (`TimeConfiguration`) and injects it into `ListingSearchService`. This keeps production time handling explicit and allows tests to pass a fixed clock for deterministic scoring.

## Requirements

- JDK 21 (or newer)
- Apache Maven 3.6.3+

## Run locally

From the project root:

```bash
mvn spring-boot:run
```

Open <http://localhost:8080>.

Run the tests:

```bash
mvn test
```

Build an executable JAR:

```bash
mvn clean package
java -jar target/mls-listing-search-1.0.0.jar
```

## Search API

`GET /api/listings/search`

| Query parameter | Type | Meaning |
|---|---|---|
| `minPrice` | decimal | Minimum list price in USD (inclusive) |
| `maxPrice` | decimal | Maximum list price in USD (inclusive) |
| `minBedrooms` | integer | Minimum bedroom count (inclusive) |
| `city` | string | Case-insensitive exact city match |
| `keyword` | string | Case-insensitive substring match against `description` only |
| `targetBudget` | decimal | Budget used for ranking; must be greater than zero |
| `page` | integer | Zero-based page number; default `0` |
| `pageSize` | integer | Results per page, from `1` to `100`; default `10` |

Example:

```bash
curl 'http://localhost:8080/api/listings/search?minPrice=400000&maxPrice=628000&minBedrooms=3&city=Federal%20Way&keyword=kitchen&targetBudget=650000&page=0&pageSize=5'
```

Example response shape:

```json
{
  "results": [
    {
      "listing": {
        "id": "1001",
        "source": "MLS_A",
        "address": "3128 SW Example Street",
        "city": "Federal Way",
        "state": "WA",
        "zip": "98023",
        "price": 625000,
        "bedrooms": 4,
        "bathrooms": 2.5,
        "sqft": 2240,
        "latitude": 47.2912,
        "longitude": -122.3612,
        "listedDate": "2026-11-29",
        "status": "active",
        "description": "Updated craftsman home with remodeled kitchen, open living area, fenced yard, and two-car garage."
      },
      "relevanceScore": 94.17,
      "budgetFitScore": 96.15,
      "recencyScore": 90.48
    }
  ],
  "page": 0,
  "pageSize": 5,
  "totalElements": 1,
  "totalPages": 1,
  "hasPrevious": false,
  "hasNext": false
}
```

Other sample endpoints:

- `GET /api/listings/sources` — distinct source names.
- `GET /api/listings/{source}/{id}` — retrieve one listing. Both source and id are required because IDs are not globally unique across feeds.

## Ranking approach

Filtering is applied before scoring. If `targetBudget` is provided:

```text
budgetDeviation = abs(listingPrice - targetBudget) / targetBudget
budgetFitScore  = 100 * max(0, 1 - budgetDeviation)
recencyScore    = 100 * exp(-ageInDays / 90)
relevanceScore  = 0.65 * budgetFitScore + 0.35 * recencyScore
```

Scores are clamped to the `0..100` range and rounded to two decimal places. A listing at the exact target budget gets a budget-fit score of 100; a listing at least 100% away gets 0. Recency decays smoothly with a 90-day time constant. When no target budget is supplied, recency score is used as the relevance score. Ties are broken by newer `listedDate`, then `source`, then `id` for deterministic results.

This is a transparent baseline, not a learned relevance model. A production system could tune the weights using click/save/contact outcomes and add location distance, status, source quality, and personalized preferences.

## Validation and error behavior

Invalid requests return HTTP `400` with a JSON error body, for example:

```json
{
  "timestamp": "2026-12-08T20:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "minPrice must be less than or equal to maxPrice.",
  "path": "/api/listings/search"
}
```

The API rejects negative prices, `minPrice > maxPrice`, negative bedrooms, non-positive target budgets, negative page numbers, page sizes outside `1..100`, overlong keywords, and query parameters that cannot be parsed as the requested type. A valid search with no matches returns HTTP `200` with an empty `results` array and `totalPages: 0`.

## Data model and production notes

`MlsListing` contains the requested fields. `listedDate` is represented by `LocalDate` and serialized as an ISO date. `price` uses `BigDecimal` to avoid floating-point money arithmetic. `id` is only unique within a source, so the lookup key is `(source, id)`.

`MlsListing.status` uses the `Status` enum with exactly three values: `active`, `pending`, and `sold`. JSON uses these lowercase values; unsupported values are rejected. `InMemoryListingCatalog` provides 64 synthetic listings (the original 14 plus 50 additional examples) for local execution. For production, implement `ListingCatalog` using your database or feed adapters. MLS data access, licensing, refresh cadence, deduplication, address normalization, and source-specific status mapping are intentionally outside this demo.
