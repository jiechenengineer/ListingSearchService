
package com.example.mlssearch.service;

import com.example.mlssearch.api.ListingSearchResult;
import com.example.mlssearch.api.PageResponse;
import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.domain.Status;
import com.example.mlssearch.repository.ListingCatalog;
import com.example.mlssearch.support.SampleListingCatalog;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ListingSearchServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-08T00:00:00Z"),
            ZoneOffset.UTC
    );

    private final ListingSearchService service = new ListingSearchService(
            new SampleListingCatalog(),
            FIXED_CLOCK
    );

    /**
     * Verifies price, bedroom, city, and description filters
     * are applied before ranking and pagination.
     */
    @Test
    void filtersByCityAndDescriptionKeywordThenPaginates() {
        PageResponse<ListingSearchResult> result = service.search(
                new BigDecimal("400000"),
                new BigDecimal("700000"),
                3,
                "Federal Way",
                "kitchen",
                new BigDecimal("650000"),
                0,
                1
        );

        assertEquals(2, result.totalElements());
        assertEquals(1, result.results().size());
        assertEquals(2, result.totalPages());
        assertFalse(result.hasPrevious());
        assertTrue(result.hasNext());

        assertEquals(
                "Federal Way",
                result.results().getFirst().listing().city()
        );
    }

    /**
     * Verifies that every returned listing contains the minimum
     * information required by the search results UI.
     */
    @Test
    void returnsRequiredListingDisplayFields() {
        PageResponse<ListingSearchResult> result = service.search(
                null, null, null, null, null, null, 0, 10
        );

        assertFalse(result.results().isEmpty());

        for (ListingSearchResult item : result.results()) {
            MlsListing listing = item.listing();

            assertNotNull(listing.address());
            assertNotNull(listing.price());
            assertNotNull(listing.bedrooms());

            assertTrue(Double.isFinite(item.relevanceScore()));
            assertTrue(Double.isFinite(item.recencyScore()));
        }
    }

    /**
     * Verifies that all matching listings are ranked before pagination.
     * The highest-scoring listing must appear on the first page,
     * regardless of the original catalog order.
     */
    @Test
    void ranksAllMatchingListingsBeforeApplyingPagination() {
        MlsListing older = listing(
                "1", "MLS_A", LocalDate.parse("2026-12-01")
        );

        MlsListing newer = listing(
                "2", "MLS_A", LocalDate.parse("2026-12-07")
        );

        MlsListing newest = listing(
                "3", "MLS_A", LocalDate.parse("2026-12-08")
        );

        // Deliberately provide listings in reverse ranking order.
        ListingSearchService rankingService =
                createService(List.of(older, newer, newest));

        PageResponse<ListingSearchResult> firstPage =
                rankingService.search(
                        null, null, null, null, null,
                        new BigDecimal("500000"), 0, 1
                );

        PageResponse<ListingSearchResult> secondPage =
                rankingService.search(
                        null, null, null, null, null,
                        new BigDecimal("500000"), 1, 1
                );

        assertEquals(3, firstPage.totalElements());
        assertEquals(3, firstPage.totalPages());

        assertEquals(
                "3",
                firstPage.results().getFirst().listing().id()
        );

        assertEquals(
                "2",
                secondPage.results().getFirst().listing().id()
        );

        assertTrue(
                firstPage.results().getFirst().relevanceScore()
                        > secondPage.results().getFirst().relevanceScore()
        );

        assertTrue(firstPage.hasNext());
        assertTrue(secondPage.hasPrevious());
    }

    /**
     * Verifies that newer listings receive higher recency scores.
     */
    @Test
    void newerListingReceivesHigherRelevanceScore() {
        MlsListing older = listing(
                "1", "MLS_A", LocalDate.parse("2026-12-01")
        );

        MlsListing newer = listing(
                "2", "MLS_A", LocalDate.parse("2026-12-07")
        );

        ListingSearchService rankingService =
                createService(List.of(older, newer));

        PageResponse<ListingSearchResult> result =
                rankingService.search(
                        null, null, null, null, null,
                        new BigDecimal("500000"), 0, 10
                );

        assertEquals(
                List.of("2", "1"),
                result.results().stream()
                        .map(item -> item.listing().id())
                        .toList()
        );

        assertTrue(
                result.results().get(0).relevanceScore()
                        > result.results().get(1).relevanceScore()
        );
    }

    /**
     * Verifies deterministic source and ID ordering when
     * relevance scores and listing dates are identical.
     */
    @Test
    void tiedScoresAndDatesUseSourceAndIdOrdering() {
        MlsListing zulu = listing("2", "ZULU");
        MlsListing alphaTwo = listing("2", "ALPHA");
        MlsListing alphaOne = listing("1", "ALPHA");

        ListingSearchService rankingService =
                createService(List.of(zulu, alphaTwo, alphaOne));

        PageResponse<ListingSearchResult> result =
                rankingService.search(
                        null, null, null, null, null,
                        new BigDecimal("500000"), 0, 10
                );

        assertEquals(
                List.of("ALPHA:1", "ALPHA:2", "ZULU:2"),
                result.results().stream()
                        .map(item -> item.listing().source()
                                + ":" + item.listing().id())
                        .toList()
        );

        assertEquals(
                result.results().get(0).relevanceScore(),
                result.results().get(1).relevanceScore()
        );
    }

    /**
     * Rejects an inverted price range.
     */
    @Test
    void rejectsMinPriceGreaterThanMaxPrice() {
        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        new BigDecimal("800000"),
                        new BigDecimal("400000"),
                        null, null, null, null, 0, 10
                )
        );
    }

    /**
     * Rejects a page size of zero.
     */
    @Test
    void rejectsZeroPageSize() {
        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, null, null, null, null, 0, 0
                )
        );
    }

    /**
     * Rejects negative prices, bedrooms, and non-positive budgets.
     */
    @Test
    void rejectsNegativePricesBedroomsAndNonPositiveBudget() {
        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        new BigDecimal("-1"), null,
                        null, null, null, null, 0, 10
                )
        );

        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, new BigDecimal("-1"),
                        null, null, null, null, 0, 10
                )
        );

        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, -1,
                        null, null, null, 0, 10
                )
        );

        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, null,
                        null, null, BigDecimal.ZERO, 0, 10
                )
        );

        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, null,
                        "c".repeat(101), null, null, 0, 10
                )
        );

        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, null,
                        null, "k".repeat(201), null, 0, 10
                )
        );
    }

    /**
     * Rejects negative pages and page sizes above the supported limit.
     */
    @Test
    void rejectsNegativePageAndPageSizeAboveLimit() {
        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, null, null, null, null, -1, 10
                )
        );

        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, null, null, null, null, 0, 101
                )
        );
    }

    /**
     * Rejects extreme and overflow-inducing request values.
     * Also verifies specific validation error messages.
     */
    @Test
    void rejectsExtremeInputsWithSpecificErrors() {
        InvalidSearchException hugeMinimum = assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        new BigDecimal("1E+100"),
                        null, null, null, null, null, 0, 10
                )
        );

        assertEquals(
                "minPrice is too large.",
                hugeMinimum.getMessage()
        );

        InvalidSearchException hugeMaximum = assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, new BigDecimal("1E+100"),
                        null, null, null, null, 0, 10
                )
        );

        assertEquals(
                "maxPrice is too large.",
                hugeMaximum.getMessage()
        );

        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, 101,
                        null, null, null, 0, 10
                )
        );

        InvalidSearchException hugeBudget = assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, null, null, null,
                        new BigDecimal("1E+100"), 0, 10
                )
        );

        assertEquals(
                "targetBudget is too large.",
                hugeBudget.getMessage()
        );

        InvalidSearchException excessiveOffset = assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, null, null, null,
                        null, Integer.MAX_VALUE, 100
                )
        );

        assertEquals(
                "Requested page is too large.",
                excessiveOffset.getMessage()
        );

        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, null, null, null, null, null, 10
                )
        );

        assertThrows(
                InvalidSearchException.class,
                () -> service.search(
                        null, null, null, null, null, null, 0, null
                )
        );
    }

    /**
     * Accepts supported upper boundaries and returns no matching listings.
     */
    @Test
    void acceptsDocumentedMaximumFilterBoundaries() {
        PageResponse<ListingSearchResult> result = service.search(
                new BigDecimal("999999999999999"),
                new BigDecimal("999999999999999"),
                100,
                "x".repeat(100),
                "k".repeat(200),
                new BigDecimal("999999999999999"),
                21_474_836,
                100
        );

        assertEquals(0, result.totalElements());
        assertTrue(result.results().isEmpty());
    }

    /**
     * Returns an empty page when no listings match the city filter.
     */
    @Test
    void returnsEmptyPageForCityWithNoMatches() {
        PageResponse<ListingSearchResult> result = service.search(
                null, null, null,
                "No Such City", null, null, 0, 10
        );

        assertEquals(0, result.totalElements());
        assertEquals(0, result.totalPages());
        assertTrue(result.results().isEmpty());
        assertFalse(result.hasNext());
        assertFalse(result.hasPrevious());
    }

    /**
     * Handles first, final, and beyond-final pages.
     */
    @Test
    void handlesPaginationBoundariesAndOutOfRangePage() {
        PageResponse<ListingSearchResult> first = service.search(
                null, null, null, null, null, null, 0, 5
        );

        assertEquals(64, first.totalElements());
        assertEquals(13, first.totalPages());
        assertEquals(5, first.results().size());
        assertFalse(first.hasPrevious());
        assertTrue(first.hasNext());

        PageResponse<ListingSearchResult> last = service.search(
                null, null, null, null, null, null, 12, 5
        );

        assertEquals(4, last.results().size());
        assertTrue(last.hasPrevious());
        assertFalse(last.hasNext());

        PageResponse<ListingSearchResult> pastEnd = service.search(
                null, null, null, null, null, null, 13, 5
        );

        assertTrue(pastEnd.results().isEmpty());
        assertEquals(13, pastEnd.totalPages());
        assertTrue(pastEnd.hasPrevious());
        assertFalse(pastEnd.hasNext());
    }

    /**
     * Verifies that the same listing ID can exist in different sources.
     */
    @Test
    void sameListingIdCanExistInDifferentSources() {
        SampleListingCatalog catalog = new SampleListingCatalog();

        assertTrue(
                catalog.findBySourceAndId("MLS_A", "1001").isPresent()
        );

        assertTrue(
                catalog.findBySourceAndId("MLS_B", "1001B").isPresent()
        );
    }

    /**
     * Verifies supported lifecycle states and lowercase serialization.
     */
    @Test
    void statusEnumAcceptsOnlyThreeValuesAndSerializesInLowercase() {
        assertEquals(Status.active, Status.fromValue("active"));
        assertEquals(Status.pending, Status.fromValue("PENDING"));
        assertEquals(Status.sold, Status.fromValue("sold"));

        assertThrows(
                IllegalArgumentException.class,
                () -> Status.fromValue("withdrawn")
        );

        assertEquals(
                List.of("active", "pending", "sold"),
                java.util.Arrays.stream(Status.values())
                        .map(Status::value)
                        .toList()
        );
    }

    /**
     * Verifies seeded listings and supplied sample examples.
     */
    @Test
    void catalogContainsFiftyAdditionalListingsIncludingAllProvidedExamples() {
        SampleListingCatalog catalog = new SampleListingCatalog();

        assertEquals(64, catalog.findAll().size());

        assertTrue(
                catalog.findBySourceAndId("MLS_A", "A1").isPresent()
        );

        assertTrue(
                catalog.findBySourceAndId("MLS_B", "B11").isPresent()
        );

        assertEquals(
                Status.pending,
                catalog.findBySourceAndId("MLS_A", "A7")
                        .orElseThrow()
                        .status()
        );

        assertTrue(
                catalog.findAll().stream()
                        .anyMatch(listing -> listing.status() == Status.sold)
        );
    }

    // -------------------------------------------------------------------------
    // Tests for validation, normalization, and scoring behavior
    // -------------------------------------------------------------------------

    /**
     * Verifies invalid inputs are rejected before catalog access.
     *
     * This ensures request validation happens once before retrieving
     * or scoring individual listings.
     */
    @Test
    void validatesInputsBeforeAccessingCatalog() {
        CountingListingCatalog catalog =
                new CountingListingCatalog(
                        List.of(listing("1", "MLS_A"))
                );

        ListingSearchService testService =
                new ListingSearchService(catalog, FIXED_CLOCK);

        // Invalid minimum price.
        assertThrows(
                InvalidSearchException.class,
                () -> testService.search(
                        new BigDecimal("-1"), null,
                        null, null, null, null, 0, 10
                )
        );

        // Invalid target budget.
        assertThrows(
                InvalidSearchException.class,
                () -> testService.search(
                        null, null, null,
                        null, null, BigDecimal.ZERO, 0, 10
                )
        );

        // Invalid pagination.
        assertThrows(
                InvalidSearchException.class,
                () -> testService.search(
                        null, null, null,
                        null, null, null, 0, 0
                )
        );

        // No invalid request should access the catalog.
        assertEquals(0, catalog.findAllCalls);
        assertEquals(0, catalog.findBySourceAndIdCalls);
    }

    /** Rejects a catalog that returns null instead of a listing collection. */
    @Test
    void rejectsNullCatalogResult() {
        ListingCatalog nullCatalog = new ListingCatalog() {
            @Override
            public List<MlsListing> findAll() {
                return null;
            }

            @Override
            public Optional<MlsListing> findBySourceAndId(String source, String id) {
                return Optional.empty();
            }
        };
        ListingSearchService nullCatalogService = new ListingSearchService(nullCatalog, FIXED_CLOCK);

        CatalogDataException exception = assertThrows(
                CatalogDataException.class,
                () -> nullCatalogService.search(null, null, null, null, null, null, 0, 10)
        );

        assertEquals("Listing catalog returned invalid data.", exception.getMessage());
    }

    /** Rejects a catalog collection containing a null listing before filtering begins. */
    @Test
    void rejectsNullListingInCatalogResult() {
        ListingSearchService nullEntryService = createService(
                java.util.Arrays.asList(listing("1", "MLS_A"), null)
        );

        CatalogDataException exception = assertThrows(
                CatalogDataException.class,
                () -> nullEntryService.search(null, null, null, null, null, null, 0, 10)
        );

        assertEquals("Listing catalog returned invalid data.", exception.getMessage());
    }

    /** Reads the catalog once and reuses that snapshot for validation and ranking. */
    @Test
    void readsCatalogSnapshotOnlyOnce() {
        CountingListingCatalog catalog = new CountingListingCatalog(
                List.of(listing("1", "MLS_A")));
        ListingSearchService testService = new ListingSearchService(catalog, FIXED_CLOCK);

        testService.search(null, null, null, null, null, null, 0, 10);

        assertEquals(1, catalog.findAllCalls);
    }

    /**
     * Verifies null, empty, and whitespace-only city and keyword
     * values disable their respective filters.
     */
    @Test
    void blankCityAndKeywordDisableTheirFilters() {
        PageResponse<ListingSearchResult> withoutFilters =
                service.search(
                        null, null, null,
                        null, null, null,
                        0, 100
                );

        PageResponse<ListingSearchResult> withEmptyFilters =
                service.search(
                        null, null, null,
                        "", "", null,
                        0, 100
                );

        PageResponse<ListingSearchResult> withWhitespaceFilters =
                service.search(
                        null, null, null,
                        "   ", " \t ", null,
                        0, 100
                );

        assertEquals(64, withoutFilters.totalElements());

        assertEquals(
                withoutFilters.totalElements(),
                withEmptyFilters.totalElements()
        );

        assertEquals(
                withoutFilters.totalElements(),
                withWhitespaceFilters.totalElements()
        );

        assertEquals(
                withoutFilters.results().stream()
                        .map(item -> item.listing().id())
                        .toList(),
                withEmptyFilters.results().stream()
                        .map(item -> item.listing().id())
                        .toList()
        );

        assertEquals(
                withoutFilters.results().stream()
                        .map(item -> item.listing().id())
                        .toList(),
                withWhitespaceFilters.results().stream()
                        .map(item -> item.listing().id())
                        .toList()
        );
    }

    /**
     * Verifies city and keyword values are normalized before filtering.
     */
    @Test
    void trimsCityAndNormalizesKeywordBeforeFiltering() {
        ListingSearchService testService =
                createService(List.of(listing("1", "MLS_A")));

        PageResponse<ListingSearchResult> result = testService.search(
                null,
                null,
                null,
                "  sEaTtLe  ",
                "  SAMPLE  ",
                null,
                0,
                10
        );

        assertEquals(1, result.totalElements());
        assertEquals(1, result.results().size());

        assertEquals(
                "1",
                result.results().getFirst().listing().id()
        );
    }

    /**
     * Verifies that a null target budget disables budget scoring
     * and uses recency as the final relevance score.
     */
    @Test
    void usesRecencyScoreOnlyWhenTargetBudgetIsNull() {
        MlsListing oldListing = listing(
                "1",
                "MLS_A",
                LocalDate.parse("2026-09-09")
        );

        ListingSearchService testService =
                createService(List.of(oldListing));

        PageResponse<ListingSearchResult> result = testService.search(
                null, null, null,
                null, null, null,
                0, 10
        );

        ListingSearchResult scored = result.results().getFirst();

        assertNull(scored.budgetFitScore());

        // Exactly 90 days old with a 90-day exponential decay constant.
        assertEquals(36.79, scored.recencyScore(), 0.01);

        assertEquals(
                scored.recencyScore(),
                scored.relevanceScore()
        );
    }

    /**
     * Verifies the final relevance score is calculated using
     * the configured budget and recency weights.
     */
    @Test
    void calculatesWeightedRelevanceScoreCorrectly() {
        MlsListing currentListing = listing(
                "1",
                "MLS_A",
                LocalDate.parse("2026-12-08")
        );

        ListingSearchService testService =
                createService(List.of(currentListing));

        PageResponse<ListingSearchResult> result = testService.search(
                null,
                null,
                null,
                null,
                null,
                new BigDecimal("1000000"),
                0,
                10
        );

        ListingSearchResult scored = result.results().getFirst();

        // Listing price: $500,000.
        // Target budget: $1,000,000.
        // Budget fit: 50.
        assertEquals(50.0, scored.budgetFitScore(), 0.001);

        // Listing age: 0 days.
        // Recency score: 100.
        assertEquals(100.0, scored.recencyScore(), 0.001);

        // 50 * 0.65 + 100 * 0.35 = 67.5.
        assertEquals(67.50, scored.relevanceScore(), 0.001);
    }

    /**
     * Verifies that listings above and below the target budget
     * receive equal scores for equal percentage deviations.
     */
    @Test
    void budgetFitScoreTreatsPriceDeviationsSymmetrically() {
        MlsListing belowBudget = listingWithPrice(
                "1",
                "MLS_A",
                new BigDecimal("900000")
        );

        MlsListing aboveBudget = listingWithPrice(
                "2",
                "MLS_A",
                new BigDecimal("1100000")
        );

        ListingSearchService testService =
                createService(List.of(belowBudget, aboveBudget));

        PageResponse<ListingSearchResult> result = testService.search(
                null,
                null,
                null,
                null,
                null,
                new BigDecimal("1000000"),
                0,
                10
        );

        assertEquals(2, result.results().size());

        for (ListingSearchResult scored : result.results()) {
            assertEquals(90.0, scored.budgetFitScore(), 0.001);
        }
    }

    /**
     * Verifies future-dated listings never receive a recency score
     * greater than 100.
     */
    @Test
    void futureListingDateDoesNotProduceRecencyAbove100() {
        MlsListing futureListing = listing(
                "1",
                "MLS_A",
                LocalDate.parse("2026-12-15")
        );

        ListingSearchService testService =
                createService(List.of(futureListing));

        PageResponse<ListingSearchResult> result = testService.search(
                null, null, null,
                null, null, null,
                0, 10
        );

        ListingSearchResult scored = result.results().getFirst();

        assertEquals(100.0, scored.recencyScore(), 0.001);
        assertEquals(100.0, scored.relevanceScore(), 0.001);
    }

    /**
     * Verifies listings with missing listing dates receive
     * a recency score of zero.
     */
    @Test
    void nullListingDateReceivesZeroRecencyScore() {
        MlsListing listingWithNullDate = listing(
                "1",
                "MLS_A",
                null
        );

        ListingSearchService testService =
                createService(List.of(listingWithNullDate));

        PageResponse<ListingSearchResult> result = testService.search(
                null, null, null,
                null, null, null,
                0, 10
        );

        ListingSearchResult scored = result.results().getFirst();

        assertEquals(0.0, scored.recencyScore(), 0.001);
        assertEquals(0.0, scored.relevanceScore(), 0.001);
    }

    /** Verifies price bounds and minimum bedrooms include exact boundary values. */
    @Test
    void priceAndBedroomFiltersIncludeTheirBoundaries() {
        MlsListing atBoundary = listingWithPrice("boundary", "MLS_A",
                new BigDecimal("500000"));
        MlsListing belowMinimum = listingWithPrice("below", "MLS_A",
                new BigDecimal("499999"));
        MlsListing aboveMaximum = listingWithPrice("above", "MLS_A",
                new BigDecimal("500001"));
        MlsListing fewerBedrooms = new MlsListing(
                "fewer", "MLS_A", "1 Main St", "Seattle", "WA", "98101",
                new BigDecimal("500000"), 2, 2.0f, 1500, 47.6f, -122.3f,
                LocalDate.parse("2026-12-08"), Status.active, "Sample listing");
        ListingSearchService testService = createService(
                List.of(atBoundary, belowMinimum, aboveMaximum, fewerBedrooms));

        PageResponse<ListingSearchResult> result = testService.search(
                new BigDecimal("500000"), new BigDecimal("500000"), 3,
                null, null, null, 0, 10);

        assertEquals(1, result.totalElements());
        assertEquals("boundary", result.results().getFirst().listing().id());
    }

    /** Verifies budget-fit scores bottom out at zero for large price deviations. */
    @Test
    void budgetFitScoreNeverBecomesNegative() {
        ListingSearchService testService = createService(List.of(
                listingWithPrice("expensive", "MLS_A", new BigDecimal("2000000"))));

        ListingSearchResult scored = testService.search(
                null, null, null, null, null, new BigDecimal("500000"), 0, 10)
                .results().getFirst();

        assertEquals(0.0, scored.budgetFitScore(), 0.001);
        assertEquals(35.0, scored.relevanceScore(), 0.001);
    }

    // -------------------------------------------------------------------------
    // Test helpers
    // -------------------------------------------------------------------------

    /**
     * Creates a service with a custom catalog for ranking tests.
     */
    private static ListingSearchService createService(
            List<MlsListing> listings
    ) {
        ListingCatalog catalog = new ListingCatalog() {

            @Override
            public List<MlsListing> findAll() {
                return listings;
            }

            @Override
            public Optional<MlsListing> findBySourceAndId(
                    String source,
                    String id
            ) {
                return listings.stream()
                        .filter(listing ->
                                listing.source().equals(source)
                                        && listing.id().equals(id))
                        .findFirst();
            }
        };

        return new ListingSearchService(catalog, FIXED_CLOCK);
    }

    /**
     * Creates a listing with a fixed date for deterministic tie tests.
     */
    private static MlsListing listing(String id, String source) {
        return listing(
                id,
                source,
                LocalDate.parse("2026-12-01")
        );
    }

    /**
     * Creates a listing with a specified listing date.
     */
    private static MlsListing listing(
            String id,
            String source,
            LocalDate listedDate
    ) {
        return new MlsListing(
                id,
                source,
                "1 Main St",
                "Seattle",
                "WA",
                "98101",
                new BigDecimal("500000"),
                3,
                2.0f,
                1500,
                47.6f,
                -122.3f,
                listedDate,
                Status.active,
                "Sample home"
        );
    }

    /**
     * Creates a listing with a custom price.
     */
    private static MlsListing listingWithPrice(
            String id,
            String source,
            BigDecimal price
    ) {
        return new MlsListing(
                id,
                source,
                "1 Main St",
                "Seattle",
                "WA",
                "98101",
                price,
                3,
                2.0f,
                1500,
                47.6f,
                -122.3f,
                LocalDate.parse("2026-12-08"),
                Status.active,
                "Sample home"
        );
    }

    /**
     * Catalog implementation that tracks access for validation tests.
     */
    private static class CountingListingCatalog implements ListingCatalog {

        private final List<MlsListing> listings;

        private int findAllCalls;
        private int findBySourceAndIdCalls;

        private CountingListingCatalog(List<MlsListing> listings) {
            this.listings = listings;
        }

        @Override
        public List<MlsListing> findAll() {
            findAllCalls++;
            return listings;
        }

        @Override
        public Optional<MlsListing> findBySourceAndId(
                String source,
                String id
        ) {
            findBySourceAndIdCalls++;

            return listings.stream()
                    .filter(listing ->
                            listing.source().equals(source)
                                    && listing.id().equals(id))
                    .findFirst();
        }
    }
}
