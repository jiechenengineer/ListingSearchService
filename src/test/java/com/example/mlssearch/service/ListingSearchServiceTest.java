package com.example.mlssearch.service;

import com.example.mlssearch.api.InvalidSearchException;
import com.example.mlssearch.api.PageResponse;
import com.example.mlssearch.api.ListingSearchResult;
import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.domain.Status;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ListingSearchServiceTest {
    private final ListingSearchService service = new ListingSearchService(
            new InMemoryListingCatalog(),
            Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC));

    @Test
    void filtersByCityAndDescriptionKeywordThenPaginates() {
        PageResponse<ListingSearchResult> result = service.search(
                new BigDecimal("400000"), new BigDecimal("700000"), 3,
                "Federal Way", "kitchen", new BigDecimal("650000"), 0, 1);

        assertEquals(2, result.totalElements());
        assertEquals(1, result.results().size());
        assertEquals(2, result.totalPages());
        assertEquals(true, result.hasNext());
        assertEquals("Federal Way", result.results().getFirst().listing().city());
    }

    @Test
    void rejectsMinPriceGreaterThanMaxPrice() {
        assertThrows(InvalidSearchException.class, () -> service.search(
                new BigDecimal("800000"), new BigDecimal("400000"), null,
                null, null, null, 0, 10));
    }

    @Test
    void rejectsZeroPageSize() {
        assertThrows(InvalidSearchException.class, () -> service.search(
                null, null, null, null, null, null, 0, 0));
    }

    @Test
    void rejectsNegativePricesBedroomsAndNonPositiveBudget() {
        assertThrows(InvalidSearchException.class, () -> service.search(
                new BigDecimal("-1"), null, null, null, null, null, 0, 10));
        assertThrows(InvalidSearchException.class, () -> service.search(
                null, new BigDecimal("-1"), null, null, null, null, 0, 10));
        assertThrows(InvalidSearchException.class, () -> service.search(
                null, null, -1, null, null, null, 0, 10));
        assertThrows(InvalidSearchException.class, () -> service.search(
                null, null, null, null, null, BigDecimal.ZERO, 0, 10));
        assertThrows(InvalidSearchException.class, () -> service.search(
                null, null, null, "c".repeat(101), null, null, 0, 10));
        assertThrows(InvalidSearchException.class, () -> service.search(
                null, null, null, null, "k".repeat(201), null, 0, 10));
    }

    @Test
    void rejectsNegativePageAndPageSizeAboveLimit() {
        assertThrows(InvalidSearchException.class, () -> service.search(
                null, null, null, null, null, null, -1, 10));
        assertThrows(InvalidSearchException.class, () -> service.search(
                null, null, null, null, null, null, 0, 101));
    }

    @Test
    void returnsEmptyPageForCityWithNoMatches() {
        PageResponse<ListingSearchResult> result = service.search(
                null, null, null, "No Such City", null, null, 0, 10);

        assertEquals(0, result.totalElements());
        assertEquals(0, result.totalPages());
        assertEquals(0, result.results().size());
        assertEquals(false, result.hasNext());
    }

    @Test
    void handlesPaginationBoundariesAndOutOfRangePage() {
        PageResponse<ListingSearchResult> first = service.search(
                null, null, null, null, null, null, 0, 5);
        assertEquals(64, first.totalElements());
        assertEquals(13, first.totalPages());
        assertEquals(5, first.results().size());
        assertEquals(false, first.hasPrevious());
        assertEquals(true, first.hasNext());

        PageResponse<ListingSearchResult> last = service.search(
                null, null, null, null, null, null, 12, 5);
        assertEquals(4, last.results().size());
        assertEquals(true, last.hasPrevious());
        assertEquals(false, last.hasNext());

        PageResponse<ListingSearchResult> pastEnd = service.search(
                null, null, null, null, null, null, 13, 5);
        assertEquals(0, pastEnd.results().size());
        assertEquals(13, pastEnd.totalPages());
        assertEquals(true, pastEnd.hasPrevious());
        assertEquals(false, pastEnd.hasNext());
    }

    @Test
    void tiedScoresUseStableSourceAndIdOrdering() {
        MlsListing zulu = listing("2", "ZULU");
        MlsListing alphaTwo = listing("2", "ALPHA");
        MlsListing alphaOne = listing("1", "ALPHA");
        ListingCatalog tiedCatalog = new ListingCatalog() {
            @Override public List<MlsListing> findAll() { return List.of(zulu, alphaTwo, alphaOne); }
            @Override public Optional<MlsListing> findBySourceAndId(String source, String id) {
                return findAll().stream().filter(l -> l.source().equals(source) && l.id().equals(id)).findFirst();
            }
        };
        ListingSearchService tiedService = new ListingSearchService(tiedCatalog,
                Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC));

        PageResponse<ListingSearchResult> result = tiedService.search(
                null, null, null, null, null, new BigDecimal("500000"), 0, 10);

        assertEquals(List.of("ALPHA:1", "ALPHA:2", "ZULU:2"), result.results().stream()
                .map(item -> item.listing().source() + ":" + item.listing().id()).toList());
        assertEquals(result.results().get(0).relevanceScore(), result.results().get(1).relevanceScore());
    }

    private static MlsListing listing(String id, String source) {
        return new MlsListing(id, source, "1 Main St", "Seattle", "WA", "98101",
                new BigDecimal("500000"), 3, 2.0, 1500, 47.6, -122.3,
                LocalDate.parse("2026-12-01"), Status.active, "Sample home");
    }

    @Test
    void sameListingIdCanExistInDifferentSources() {
        assertEquals(true, new InMemoryListingCatalog().findBySourceAndId("MLS_A", "1001").isPresent());
        assertEquals(true, new InMemoryListingCatalog().findBySourceAndId("MLS_B", "1001").isPresent());
    }

    @Test
    void statusEnumAcceptsOnlyThreeValuesAndSerializesInLowercase() {
        assertEquals(Status.active, Status.fromValue("active"));
        assertEquals(Status.pending, Status.fromValue("PENDING"));
        assertEquals(Status.sold, Status.fromValue("sold"));
        assertThrows(IllegalArgumentException.class, () -> Status.fromValue("withdrawn"));
        assertEquals(List.of("active", "pending", "sold"),
                java.util.Arrays.stream(Status.values()).map(Status::value).toList());
    }

    @Test
    void catalogContainsFiftyAdditionalListingsIncludingAllProvidedExamples() {
        InMemoryListingCatalog catalog = new InMemoryListingCatalog();
        assertEquals(64, catalog.findAll().size());
        assertTrue(catalog.findBySourceAndId("MLS_A", "A1").isPresent());
        assertTrue(catalog.findBySourceAndId("MLS_B", "B11").isPresent());
        assertEquals(Status.pending, catalog.findBySourceAndId("MLS_A", "A7").orElseThrow().status());
        assertTrue(catalog.findAll().stream().anyMatch(listing -> listing.status() == Status.sold));
    }
}
