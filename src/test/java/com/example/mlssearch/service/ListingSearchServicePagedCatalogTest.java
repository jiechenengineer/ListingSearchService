package com.example.mlssearch.service;

import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.domain.Status;
import com.example.mlssearch.repository.PagedListingCatalog;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/** Verifies service integration with a database-paged catalog. */
class ListingSearchServicePagedCatalogTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    @Test
    void delegatesCriteriaAndBuildsPageMetadataFromDatabaseResult() {
        PagedListingCatalog catalog = mock(PagedListingCatalog.class);
        MlsListing listing = new MlsListing(
                "L-1", "MLS_A", "1 Main St", "Seattle", "WA", "98101",
                new BigDecimal("500000"), 3, 2.0f, 1500, 47.6f, -122.3f,
                TODAY.minusDays(1), Status.active, "Deck and garden");
        when(catalog.findPage(new BigDecimal("400000"), new BigDecimal("700000"), 3,
                "Seattle", "deck", new BigDecimal("500000"), TODAY, 1, 10))
                .thenReturn(new PagedListingCatalog.CatalogPage(List.of(listing), 23));

        Clock clock = Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC);
        ListingSearchService service = new ListingSearchService(catalog, clock);
        var response = service.search(new BigDecimal("400000"), new BigDecimal("700000"), 3,
                "Seattle", " DECK ", new BigDecimal("500000"), 1, 10);

        verify(catalog).findPage(new BigDecimal("400000"), new BigDecimal("700000"), 3,
                "Seattle", "deck", new BigDecimal("500000"), TODAY, 1, 10);
        verifyNoMoreInteractions(catalog);
        assertEquals(23, response.totalElements());
        assertEquals(3, response.totalPages());
        assertEquals(1, response.page());
        assertTrue(response.hasPrevious());
        assertTrue(response.hasNext());
        assertEquals(List.of(listing), response.results().stream()
                .map(result -> result.listing()).toList());
        assertTrue(response.results().get(0).relevanceScore() > 0.0);
    }
}
