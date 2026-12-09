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
## To clean
From the project root:

```bash
mvn clean install
```

Build an executable JAR:

```bash
mvn clean package

java -jar target/mls-listing-search-1.0.0.jar
```

## Project structure

The Java source uses packages organized by responsibility. Keep HTTP concerns at the edge, search behavior in the service layer, and listing data types independent of Spring.

```text
src/main/java/com/example/mlssearch/
├── MlsSearchApplication.java        # Spring Boot entry point
├── api/                             # HTTP controllers, API records, and error mapping
├── config/                          # Shared Spring configuration, including the UTC Clock
├── domain/                          # Core listing model and lifecycle enum
├── repository/                      # ListingCatalog data-access port
│   └── memory/                      # In-memory/demo adapter for ListingCatalog
└── service/                         # Search use case and service-level validation exception

src/test/java/com/example/mlssearch/
├── api/                             # Controller behavior tests
├── repository/memory/               # In-memory catalog tests
└── service/                         # Filtering, scoring, validation, and pagination tests
```

`api` should contain request/response contracts, controllers, and HTTP exception handling; it should delegate rather than implement ranking or data storage. `service` should contain application operations and business rules. `domain` should hold framework-independent listing concepts. `repository` defines the catalog boundary; implementations belong in a named adapter subpackage such as `repository.memory` or a future `repository.sql`. `config` is reserved for Spring wiring and shared infrastructure configuration. Tests mirror these responsibilities so each component can be checked in isolation.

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
curl 'http://localhost:8080/api/listings/search?minPrice=200000&maxPrice=1000000&minBedrooms=3&city=Springfield&keyword=kitchen&targetBudget=650000&page=0&pageSize=5'
```

Example response shape:

```json
{
  "results" : [ {
    "listing" : {
      "id" : "A2",
      "source" : "MLS_A",
      "address" : "456 Oak Ave",
      "city" : "Springfield",
      "state" : "VA",
      "zip" : "22150",
      "price" : 525000,
      "bedrooms" : 3,
      "bathrooms" : 2.0,
      "sqft" : 1450,
      "latitude" : 38.7791,
      "longitude" : -77.1901,
      "listedDate" : "2026-09-02",
      "status" : "active",
      "description" : "Updated kitchen, fenced yard, close to schools."
    },
    "relevanceScore" : 64.28,
    "budgetFitScore" : 80.77,
    "recencyScore" : 33.66
  }, {
    "listing" : {
      "id" : "B8",
      "source" : "MLS_B",
      "address" : "456 Oak Avenue",
      "city" : "Springfield",
      "state" : "VA",
      "zip" : "22151",
      "price" : 527500,
      "bedrooms" : 3,
      "bathrooms" : 2.0,
      "sqft" : 1450,
      "latitude" : 38.7791,
      "longitude" : -77.1901,
      "listedDate" : "2026-08-30",
      "status" : "sold",
      "description" : "Renovated kitchen, fenced backyard, near schools."
    },
    "relevanceScore" : 64.14,
    "budgetFitScore" : 81.15,
    "recencyScore" : 32.56
  } ],
  "page" : 0,
  "pageSize" : 5,
  "totalElements" : 2,
  "totalPages" : 1,
  "hasPrevious" : false,
  "hasNext" : false
}
```

Other sample endpoints:

- `GET /api/listings/sources` — distinct source names.
- Example:

```bash
curl 'http://localhost:8080/api/listings/sources'
```

Example response shape:

```json
[ "MLS_A", "MLS_B", "MLS_C", "MLS_D" ]
```

- `GET /api/listings/{source}/{id}` — retrieve one listing. Not supported so far.

## Ranking approach
Filtering is applied before scoring. Matching listings are ranked using two independent dimensions: budget fit and listing recency.

### 1. Budget Fit Score

When `targetBudget` is provided, it represents the buyer's maximum comfortable budget.
Listings within budget receive a score of 100. Listings exceeding the budget receive an exponentially decreasing score.

```text
overBudgetRatio = max(0, (listingPrice - targetBudget) / targetBudget)
budgetFitScore = 100 * exp(-BUDGET_PENALTY_FACTOR * overBudgetRatio)
```

The default configuration is:

```text
BUDGET_PENALTY_FACTOR = 2.0
```

For example, with a $1,000,000 target budget:

```text
Listing Price    Over-Budget Ratio    Budget Fit Score
$800,000         0%                   100.00
$1,000,000       0%                   100.00
$1,050,000       5%                    90.48
$1,200,000       20%                   67.03
```

This approach reflects the preference for properties within budget while progressively penalizing properties above the buyer's comfortable spending limit.

### 2. Recency Score

Listing freshness is calculated using exponential decay with a configurable half-life.

```text
ageInDays = max(0, daysBetween(listedDate, today))
recencyScore = 100 * pow(0.5, ageInDays / RECENCY_HALF_LIFE_DAYS)
```

The default configuration is:

```text
RECENCY_HALF_LIFE_DAYS = 30
```

For example:

```text
Listing Age    Recency Score
0 days         100.00
7 days          85.05
15 days         70.71
30 days         50.00
60 days         25.00
90 days         12.50
```

Future-dated listings are treated as newly listed to prevent recency scores from exceeding 100.

### 3. Final Relevance Score

When a target budget is provided, the final score is a weighted combination of budget fit and recency.

```text
relevanceScore =  BUDGET_WEIGHT * budgetFitScore + RECENCY_WEIGHT * recencyScore
```

The default configuration is:

```text
BUDGET_WEIGHT  = 0.65    // 65% budget fit
RECENCY_WEIGHT = 0.35    // 35% recency

BUDGET_WEIGHT + RECENCY_WEIGHT = 1.0
```

Example:

```text
Target budget:          $1,000,000
Listing price:          $1,050,000
Listing age:             7 days

Budget fit score:       90.48
Recency score:          85.05

Relevance score:
    = 0.65 * 90.48 + 0.35 * 85.05
    = 88.58
```

When no target budget is supplied, budget scoring is skipped and the recency score alone determines the relevance score.

```text
if targetBudget == null:
    budgetFitScore = null
    relevanceScore = recencyScore
else:
    relevanceScore =
        BUDGET_WEIGHT * budgetFitScore
        + RECENCY_WEIGHT * recencyScore
```

Both weights must be non-negative and sum to `1.0`.

Scores are maintained within the `0..100` range and rounded to two decimal places for API responses. Unrounded component scores are used when calculating the final weighted score.

### 4. Ranking Order

Listings are sorted using the following criteria, in order:

```text
1. relevanceScore DESC
2. listedDate     DESC NULLS LAST
3. source         ASC  NULLS LAST
4. id             ASC  NULLS LAST
```

This provides deterministic ranking when multiple listings have identical relevance scores and listing dates.

All matching listings are scored and sorted before pagination is applied, ensuring each page reflects the global ranking.

## Design Decisions and Trade-offs

The implementation prioritizes predictable search behavior, understandable relevance scoring, clear validation, and a simple REST API. The following trade-offs were made.

### 1. Optional Search Filters

- All search filters are optional. A null or blank city or keyword disables that filter.
- City matching is case-insensitive but exact, rather than partial.
- Keyword matching is case-insensitive and searches listing descriptions only.

**Trade-off:** This provides a flexible and predictable API without requiring users to supply a city. However, exact city matching and description-only keyword searches are less flexible than fuzzy, partial, or multi-field search.

### 2. Heuristic Relevance Scoring

When a target budget is provided, the relevance score combines:

- **Budget fit: 65%** — uses a symmetric linear penalty based on the relative difference between listing price and target budget.
- **Recency: 35%** — uses exponential decay with a 90-day decay constant.

When no target budget is provided, recency alone determines the relevance score.

**Trade-off:** The scoring algorithm is transparent, inexpensive, and easy to tune. However, the weights and decay period are fixed heuristics rather than values learned from user behavior or historical search data. Listings significantly above or below the target budget can receive a budget-fit score of zero.

### 3. Deterministic Ranking

Listings are ordered by:

1. Relevance score, descending.
2. Listing date, newest first.
3. Source, ascending.
4. Listing ID, ascending.

Null listing dates receive a recency score of zero and are sorted after dated listings when other ranking values are equal.

Scores are rounded to two decimal places in the response. Ranking therefore uses the rounded relevance score, meaning listings with very close underlying scores can become tied and be ordered by the secondary criteria.

**Trade-off:** Deterministic tie-breakers make results reproducible and easier to test. Rounding improves response readability but can reduce ranking precision for very close scores.

### 4. In-Memory Filtering, Ranking, and Pagination

The service retrieves catalog listings, applies filters, calculates scores, sorts all matching results, and then applies pagination.

Approximate complexity for a catalog containing N listings and M matching listings:

- Filtering and scoring: O(N).
- Sorting: O(M log M).
- Memory: O(M) for the ranked results.

**Trade-off:** Sorting before pagination guarantees that each page reflects the global ranking, rather than ranking only a subset of listings. The approach is straightforward for a small, in-memory catalog but consumes more memory and processing time as the catalog grows. A database-backed implementation with appropriate indexes and query support would be more suitable at larger scale.

### 5. Bounded, Zero-Based Pagination

- Page numbering starts at zero.
- The default page is 0.
- The default page size is 10.
- Page size must be between 1 and 100.
- Pagination metadata includes total elements, total pages, and previous/next-page indicators.

**Trade-off:** Bounded page sizes protect the service from excessively large responses. However, the maximum page size limits how many results a client can retrieve in one request.

### 6. Fail-Fast Input Validation

All search parameters are validated before catalog access or scoring begins. Validation covers negative prices, invalid price ranges, unreasonable numeric values, text-length limits, invalid budgets, and invalid pagination parameters.

The service throws `InvalidSearchException` when validation fails. It reports the first encountered validation error rather than collecting all errors in one response.

**Trade-off:** Fail-fast validation keeps the implementation simple and prevents invalid requests from triggering unnecessary work. The client may need multiple attempts to discover and correct all invalid parameters.

### 7. Monetary Precision and Scoring Calculations

`BigDecimal` is used for price and budget comparisons to avoid floating-point errors in monetary filtering. The scoring calculation converts values to `double` because the recency formula uses exponential decay.

**Trade-off:** This keeps monetary filtering precise while making the scoring formula straightforward. The calculated relevance scores are approximate floating-point values rather than exact decimal monetary values.

### 8. Predictable Time-Based Scoring

The service injects a `Clock` and obtains one reference date for each search request. Missing listing dates receive a recency score of zero, while future listing dates are treated as having an age of zero days.

**Trade-off:** Injecting the clock makes date-based calculations deterministic and easier to test. Treating future dates as current prevents negative listing ages, but does not distinguish future-dated records from newly listed properties.

### 9. Source-Qualified Listing Identifiers

The listing retrieval endpoint requires both source and ID because listing IDs are only guaranteed to be unique within their respective MLS sources.

The sources endpoint returns distinct source identifiers in sorted order.

**Trade-off:** Including the source avoids ambiguity when different MLS providers reuse the same listing ID. Clients must retain both values when referencing a listing.

### 10. Catalog Data Integrity

The search service checks for a null catalog result and null listing entries and raises `CatalogDataException` rather than proceeding with invalid catalog data. The scoring and filtering logic also relies on required listing fields, such as price, satisfying the domain model's data-integrity requirements.

**Trade-off:** Rejecting invalid catalog data is preferable to returning misleading or incomplete search results. However, catalog-level validation and error handling add responsibility to the service and repository boundary.

---

### Future Improvements

The current implementation is intentionally lightweight. Depending on catalog size and product requirements, potential improvements include:

- Move filtering, sorting, and pagination into a database query.
- Make relevance weights and recency decay configurable.
- Support partial, fuzzy, or multi-field keyword search.
- Collect multiple validation errors in a single response.
- Add comprehensive catalog-record validation and monitoring.
- Consider cursor-based pagination if the catalog becomes large or changes frequently.

# Appendix
## Representative sample MlsListing data for demo purposes
| id | source | address | city | state | zip | price | bedrooms | bathrooms | sqft | latitude | longitude | listedDate | status | description |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1001 | MLS_A | 3128 SW Example Street | Federal Way | WA | 98023 | 625000 | 4 | 2.5 | 2240 | 47.2912 | -122.3612 | 2026-11-29 | sold | Updated craftsman home with remodeled kitchen, open living area, fenced yard, and two-car garage. |
| 1001B | MLS_B | 3128 Southwest Example Street | Federal Way | WA | 98023 | 629000 | 4 | 2.5 | 2240 | 47.2912 | -122.3612 | 2026-11-27 | active | Bright craftsman with renovated kitchen, fenced backyard, and easy access to parks and commuter routes. |
| 1002 | MLS_A | 1817 N Junett Street | Tacoma | WA | 98406 | 549000 | 3 | 2.0 | 1760 | 47.2581 | -122.4868 | 2026-12-02 | active | Charming North Tacoma home with hardwood floors, updated bathrooms, and a sunny deck. |
| 1003 | MLS_A | 7421 26th Avenue NW | Seattle | WA | 98117 | 899000 | 3 | 2.5 | 1980 | 47.6821 | -122.3895 | 2026-11-24 | active | Move-in ready Ballard home with modern finishes, efficient layout, and a private garden. |
| 2001 | MLS_B | 904 S 3rd Street | Renton | WA | 98055 | 485000 | 3 | 1.75 | 1640 | 47.4659 | -122.2071 | 2026-12-04 | active | Well-maintained home with a renovated kitchen, large deck, and convenient transit access. |
| 2002 | MLS_B | 1520 S 12th Street | Tacoma | WA | 98405 | 415000 | 2 | 1.0 | 1210 | 47.2508 | -122.4593 | 2026-11-18 | active | Classic bungalow with original character, updated electrical, and a detached garage. |
| 1004 | MLS_A | 2806 SW 312th Place | Federal Way | WA | 98023 | 715000 | 5 | 3.0 | 2860 | 47.3270 | -122.3650 | 2026-12-01 | active | Spacious five-bedroom home with bonus room, renovated kitchen, and covered outdoor patio. |
| 3001 | MLS_C | 410 Cedar Avenue | Auburn | WA | 98002 | 399000 | 3 | 1.5 | 1380 | 47.3043 | -122.2285 | 2026-11-15 | active | Affordable rambler with a large lot, fresh paint, and room for gardening. |
| 3002 | MLS_C | 1208 Lake Washington Boulevard | Renton | WA | 98056 | 1095000 | 4 | 3.5 | 3120 | 47.5001 | -122.1902 | 2026-12-05 | active | Lake-view property with open-concept living, chef kitchen, and spacious primary suite. |
| 1005 | MLS_A | 67 W Main Street | Auburn | WA | 98001 | 565000 | 4 | 2.75 | 2100 | 47.3073 | -122.2364 | 2026-10-30 | sold | Updated two-story home close to downtown, schools, and neighborhood shopping. |
| 2003 | MLS_B | 2214 NE 12th Street | Renton | WA | 98056 | 675000 | 4 | 2.5 | 2350 | 47.5057 | -122.1787 | 2026-11-09 | active | Quiet residential setting with a remodeled primary bath, fireplace, and fenced yard. |
| 4001 | MLS_D | 905 Market Street | Kirkland | WA | 98033 | 1250000 | 3 | 2.5 | 2050 | 47.6769 | -122.2060 | 2026-12-03 | active | Contemporary home near waterfront parks with premium appliances and a rooftop deck. |
| 4002 | MLS_D | 7810 S 120th Street | Seattle | WA | 98178 | 520000 | 4 | 2.0 | 1875 | 47.4960 | -122.2390 | 2026-11-21 | sold | Well-cared-for home with renovated kitchen, large backyard, and easy freeway access. |
| 4003 | MLS_D | 1515 S 3rd Avenue | Sequim | WA | 98382 | 610000 | 3 | 2.0 | 1920 | 48.0780 | -123.1010 | 2026-11-12 | active | One-level home with mountain views, open floor plan, and a landscaped garden. |
| A1 | MLS_A | 123 Main St, Apt 4B | Springfield | VA | 22150 | 450000 | 2 | 1.5 | 980 | 38.7893 | -77.1873 | 2026-08-29 | active | Bright top-floor condo near shops and transit. Pet friendly. |
| B7 | MLS_B | 123 Main Street, Unit 4B | Springfield | VA | 22150 | 452000 | 2 | 1.5 | 980 | 38.7893 | -77.1873 | 2026-08-27 | active | Top floor condo, walk to shopping. Pets allowed. |
| A2 | MLS_A | 456 Oak Ave | Springfield | VA | 22150 | 525000 | 3 | 2.0 | 1450 | 38.7791 | -77.1901 | 2026-09-02 | active | Updated kitchen, fenced yard, close to schools. |
| B8 | MLS_B | 456 Oak Avenue | Springfield | VA | 22151 | 527500 | 3 | 2.0 | 1450 | 38.7791 | -77.1901 | 2026-08-30 | sold | Renovated kitchen, fenced backyard, near schools. |
| A3 | MLS_A | 789 Pine Rd | Fairfax | VA | 22030 | 399000 | 2 | 1.0 | 850 | 38.8462 | -77.3064 | 2026-09-01 | active | Cozy starter home, no pets. |
| B9 | MLS_B | 789 Pine Rd | Fairfax | VA | 22030 | 399500 | 2 | 1.0 | 850 | 38.8462 | -77.3064 | 2026-08-25 | active | Cozy starter home, pets not permitted. |
| A4 | MLS_A | 22 Birch Ln | Reston | VA | 20190 | 610000 | 4 | 3.0 | 2100 | 38.9586 | -77.3570 | 2026-09-03 | sold | Spacious family home near Reston Town Center. Pets welcome. |
| B10 | MLS_B | 100 Maple Dr | Reston | VA | 20190 | 585000 | 3 | 2.5 | 1900 | 38.9601 | -77.3499 | 2026-08-20 | active | Townhome with 2-car garage, community pool. |
| A5 | MLS_A | 55 Elm Ct | Vienna | VA | 22180 | 470000 | 3 | 2.0 | 1300 | 38.9012 | -77.2653 | 2026-09-04 | active | Quiet cul-de-sac, walkable to Metro. No pets. |
| B11 | MLS_B | 55 Elm Court | Vienna | VA | 22180 | 465000 | 3 | 2.0 | 1300 | 38.9012 | -77.2653 | 2026-08-15 | sold | Peaceful street, close to Metro. Pet restrictions apply. |
| A6 | MLS_A | 300 Cedar Blvd | Manassas | VA | 20110 | 415000 | 3 | 2.0 | 1600 | 38.7509 | -77.4753 | 2026-08-10 | active | Split-level home, large driveway, pets allowed. |
| A7 | MLS_A | 42 Willow Way | Chantilly | VA | 20151 | 540000 | 4 | 2.5 | 1950 | 38.8909 | -77.4316 | 2026-07-28 | pending | Corner lot, recently painted, no pets due to HOA. |
| S1 | MLS_A | 100 Lakeview Drive | Alexandria | VA | 22100 | 360000 | 2 | 1.0 | 900 | 38.6000 | -77.5000 | 2026-08-01 | active | Sample lakeview home with updated interior, outdoor space, and convenient local access. |
| S2 | MLS_B | 117 Cedar Road | Arlington | VA | 22101 | 373750 | 3 | 1.5 | 931 | 38.6120 | -77.4870 | 2026-08-02 | pending | Sample cedar home with updated interior, outdoor space, and convenient local access. |
| S3 | MLS_C | 134 Meadow Drive | Herndon | VA | 22102 | 387500 | 4 | 2.0 | 962 | 38.6240 | -77.4740 | 2026-08-03 | sold | Sample meadow home with updated interior, outdoor space, and convenient local access. |
| S4 | MLS_D | 151 Park Road | Leesburg | VA | 22103 | 401250 | 5 | 2.5 | 993 | 38.6360 | -77.4610 | 2026-08-04 | active | Sample park home with updated interior, outdoor space, and convenient local access. |
| S5 | MLS_A | 168 Sunrise Drive | Woodbridge | VA | 22104 | 415000 | 2 | 1.0 | 1024 | 38.6480 | -77.4480 | 2026-08-05 | pending | Sample sunrise home with updated interior, outdoor space, and convenient local access. |
| S6 | MLS_B | 185 Forest Road | Falls Church | VA | 22105 | 428750 | 3 | 1.5 | 1055 | 38.6600 | -77.4350 | 2026-08-06 | sold | Sample forest home with updated interior, outdoor space, and convenient local access. |
| S7 | MLS_C | 202 Hilltop Drive | Alexandria | VA | 22106 | 442500 | 4 | 2.0 | 1086 | 38.6720 | -77.4220 | 2026-08-07 | active | Sample hilltop home with updated interior, outdoor space, and convenient local access. |
| S8 | MLS_D | 219 Lakeview Road | Arlington | VA | 22107 | 456250 | 5 | 2.5 | 1117 | 38.6840 | -77.4090 | 2026-08-08 | pending | Sample lakeview home with updated interior, outdoor space, and convenient local access. |
| S9 | MLS_A | 236 Cedar Drive | Herndon | VA | 22108 | 470000 | 2 | 1.0 | 1148 | 38.6960 | -77.3960 | 2026-08-09 | sold | Sample cedar home with updated interior, outdoor space, and convenient local access. |
| S10 | MLS_B | 253 Meadow Road | Leesburg | VA | 22109 | 483750 | 3 | 1.5 | 1179 | 38.7080 | -77.3830 | 2026-08-10 | active | Sample meadow home with updated interior, outdoor space, and convenient local access. |
| S11 | MLS_C | 270 Park Drive | Woodbridge | VA | 22110 | 497500 | 4 | 2.0 | 1210 | 38.7200 | -77.3700 | 2026-08-11 | pending | Sample park home with updated interior, outdoor space, and convenient local access. |
| S12 | MLS_D | 287 Sunrise Road | Falls Church | VA | 22111 | 511250 | 5 | 2.5 | 1241 | 38.7320 | -77.3570 | 2026-08-12 | sold | Sample sunrise home with updated interior, outdoor space, and convenient local access. |
| S13 | MLS_A | 304 Forest Drive | Alexandria | VA | 22112 | 525000 | 2 | 1.0 | 1272 | 38.7440 | -77.3440 | 2026-08-13 | active | Sample forest home with updated interior, outdoor space, and convenient local access. |
| S14 | MLS_B | 321 Hilltop Road | Arlington | VA | 22113 | 538750 | 3 | 1.5 | 1303 | 38.7560 | -77.3310 | 2026-08-14 | pending | Sample hilltop home with updated interior, outdoor space, and convenient local access. |
| S15 | MLS_C | 338 Lakeview Drive | Herndon | VA | 22114 | 552500 | 4 | 2.0 | 1334 | 38.7680 | -77.3180 | 2026-08-15 | sold | Sample lakeview home with updated interior, outdoor space, and convenient local access. |
| S16 | MLS_D | 355 Cedar Road | Leesburg | VA | 22115 | 566250 | 5 | 2.5 | 1365 | 38.7800 | -77.3050 | 2026-08-16 | active | Sample cedar home with updated interior, outdoor space, and convenient local access. |
| S17 | MLS_A | 372 Meadow Drive | Woodbridge | VA | 22116 | 580000 | 2 | 1.0 | 1396 | 38.7920 | -77.2920 | 2026-08-17 | pending | Sample meadow home with updated interior, outdoor space, and convenient local access. |
| S18 | MLS_B | 389 Park Road | Falls Church | VA | 22117 | 593750 | 3 | 1.5 | 1427 | 38.8040 | -77.2920 | 2026-08-18 | sold | Sample park home with updated interior, outdoor space, and convenient local access. |
| S19 | MLS_C | 406 Sunrise Drive | Alexandria | VA | 22118 | 607500 | 4 | 2.0 | 1458 | 38.8160 | -77.2920 | 2026-08-19 | active | Sample sunrise home with updated interior, outdoor space, and convenient local access. |
| S20 | MLS_D | 423 Forest Road | Arlington | VA | 22119 | 621250 | 5 | 2.5 | 1489 | 38.8280 | -77.2920 | 2026-08-20 | pending | Sample forest home with updated interior, outdoor space, and convenient local access. |
| S21 | MLS_A | 440 Hilltop Drive | Herndon | VA | 22120 | 635000 | 2 | 1.0 | 1520 | 38.6000 | -77.5000 | 2026-08-21 | sold | Sample hilltop home with updated interior, outdoor space, and convenient local access. |
| S22 | MLS_B | 457 Lakeview Road | Leesburg | VA | 22121 | 648750 | 3 | 1.5 | 1551 | 38.6120 | -77.4870 | 2026-08-22 | active | Sample lakeview home with updated interior, outdoor space, and convenient local access. |
| S23 | MLS_C | 474 Cedar Drive | Woodbridge | VA | 22122 | 662500 | 4 | 2.0 | 1582 | 38.6240 | -77.4740 | 2026-08-23 | pending | Sample cedar home with updated interior, outdoor space, and convenient local access. |
| S24 | MLS_D | 491 Meadow Road | Falls Church | VA | 22123 | 676250 | 5 | 2.5 | 1613 | 38.6360 | -77.4610 | 2026-08-24 | sold | Sample meadow home with updated interior, outdoor space, and convenient local access. |
| S25 | MLS_A | 508 Park Drive | Alexandria | VA | 22124 | 690000 | 2 | 1.0 | 1644 | 38.6480 | -77.4480 | 2026-08-25 | active | Sample park home with updated interior, outdoor space, and convenient local access. |
| S26 | MLS_B | 525 Sunrise Road | Arlington | VA | 22125 | 703750 | 3 | 1.5 | 1675 | 38.6600 | -77.4350 | 2026-08-26 | pending | Sample sunrise home with updated interior, outdoor space, and convenient local access. |
| S27 | MLS_C | 542 Forest Drive | Herndon | VA | 22126 | 717500 | 4 | 2.0 | 1706 | 38.6720 | -77.4220 | 2026-08-27 | sold | Sample forest home with updated interior, outdoor space, and convenient local access. |
| S28 | MLS_D | 559 Hilltop Road | Leesburg | VA | 22127 | 731250 | 5 | 2.5 | 1737 | 38.6840 | -77.4090 | 2026-08-28 | active | Sample hilltop home with updated interior, outdoor space, and convenient local access. |
| S29 | MLS_A | 576 Lakeview Drive | Woodbridge | VA | 22128 | 745000 | 2 | 1.0 | 1768 | 38.6960 | -77.3960 | 2026-08-29 | pending | Sample lakeview home with updated interior, outdoor space, and convenient local access. |
| S30 | MLS_B | 593 Cedar Road | Falls Church | VA | 22129 | 758750 | 3 | 1.5 | 1799 | 38.7080 | -77.3830 | 2026-08-30 | sold | Sample cedar home with updated interior, outdoor space, and convenient local access. |
| S31 | MLS_C | 610 Meadow Drive | Alexandria | VA | 22130 | 772500 | 4 | 2.0 | 1830 | 38.7200 | -77.3700 | 2026-08-31 | active | Sample meadow home with updated interior, outdoor space, and convenient local access. |
| S32 | MLS_D | 627 Park Road | Arlington | VA | 22131 | 786250 | 5 | 2.5 | 1861 | 38.7320 | -77.3570 | 2026-09-01 | pending | Sample park home with updated interior, outdoor space, and convenient local access. |
| S33 | MLS_A | 644 Sunrise Drive | Herndon | VA | 22132 | 800000 | 2 | 1.0 | 1892 | 38.7440 | -77.3440 | 2026-09-02 | sold | Sample sunrise home with updated interior, outdoor space, and convenient local access. |
| S34 | MLS_B | 661 Forest Road | Leesburg | VA | 22133 | 813750 | 3 | 1.5 | 1923 | 38.7560 | -77.3310 | 2026-09-03 | active | Sample forest home with updated interior, outdoor space, and convenient local access. |
| S35 | MLS_C | 678 Hilltop Drive | Woodbridge | VA | 22134 | 827500 | 4 | 2.0 | 1954 | 38.7680 | -77.3180 | 2026-09-04 | pending | Sample hilltop home with updated interior, outdoor space, and convenient local access. |
| S36 | MLS_D | 695 Lakeview Road | Falls Church | VA | 22135 | 841250 | 5 | 2.5 | 1985 | 38.7800 | -77.3050 | 2026-09-05 | sold | Sample lakeview home with updated interior, outdoor space, and convenient local access. |
| S37 | MLS_A | 712 Cedar Drive | Alexandria | VA | 22136 | 855000 | 2 | 1.0 | 2016 | 38.7920 | -77.2920 | 2026-09-06 | active | Sample cedar home with updated interior, outdoor space, and convenient local access. |
| S38 | MLS_B | 729 Meadow Road | Arlington | VA | 22137 | 868750 | 3 | 1.5 | 2047 | 38.8040 | -77.2920 | 2026-09-07 | pending | Sample meadow home with updated interior, outdoor space, and convenient local access. |
