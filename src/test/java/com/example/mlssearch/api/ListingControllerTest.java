package com.example.mlssearch.api;

import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.domain.Status;
import com.example.mlssearch.repository.ListingCatalog;
import com.example.mlssearch.service.ListingSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/** Unit tests for the listing HTTP controller's delegation and response behavior. */
class ListingControllerTest {
    private ListingSearchService searchService;
    private ListingCatalog catalog;
    private ListingController controller;

    /** Creates isolated controller dependencies before each test. */
    @BeforeEach
    void setUp() {
        searchService = mock(ListingSearchService.class);
        catalog = mock(ListingCatalog.class);
        controller = new ListingController(searchService, catalog);
    }

    /** Verifies that all query values are passed unchanged to the search service. */
    @Test
    void searchDelegatesFiltersAndPagination() {
        PageResponse<ListingSearchResult> expected = new PageResponse<>(List.of(), 2, 7, 0, 0, false, false);
        when(searchService.search(new BigDecimal("100"), new BigDecimal("500"), 2,
                "Seattle", "deck", new BigDecimal("400"), 2, 7)).thenReturn(expected);

        PageResponse<ListingSearchResult> actual = controller.search(new BigDecimal("100"),
                new BigDecimal("500"), 2, "Seattle", "deck", new BigDecimal("400"), 2, 7);

        assertEquals(expected, actual);
        verify(searchService).search(new BigDecimal("100"), new BigDecimal("500"), 2,
                "Seattle", "deck", new BigDecimal("400"), 2, 7);
        verifyNoMoreInteractions(searchService, catalog);
    }

    /** Returns the source-local listing when it exists. */
    @Test
    void getBySourceAndIdReturnsFoundListing() {
        MlsListing expected = sampleListing();
        when(catalog.findBySourceAndId("MLS_A", "1")).thenReturn(Optional.of(expected));

        assertEquals(expected, controller.getBySourceAndId("MLS_A", "1"));
        verify(catalog).findBySourceAndId("MLS_A", "1");
        verifyNoMoreInteractions(searchService, catalog);
    }

    /** Returns HTTP 404 when the source and identifier pair does not exist. */
    @Test
    void getBySourceAndIdReturnsNotFoundWhenMissing() {
        when(catalog.findBySourceAndId("MLS_A", "missing")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> controller.getBySourceAndId("MLS_A", "missing"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(catalog).findBySourceAndId("MLS_A", "missing");
        verifyNoMoreInteractions(searchService, catalog);
    }

    /** Returns distinct source identifiers in alphabetical order. */
    @Test
    void sourcesAreDistinctAndSorted() {
        when(catalog.findAll()).thenReturn(List.of(sampleListing(), sampleListing("MLS_B", "2"),
                sampleListing("MLS_A", "3")));

        assertEquals(List.of("MLS_A", "MLS_B"), controller.sources());
        verify(catalog).findAll();
        verifyNoMoreInteractions(searchService, catalog);
    }

    /** Creates a valid fixture listing for controller tests. */
    private static MlsListing sampleListing() {
        return sampleListing("MLS_A", "1");
    }

    /** Creates a fixture listing with the requested source and identifier. */
    private static MlsListing sampleListing(String source, String id) {
        return new MlsListing(id, source, "1 Main St", "Seattle", "WA", "98101",
                new BigDecimal("500000"), 3, 2.0, 1500, 47.6, -122.3,
                LocalDate.parse("2026-12-01"), Status.active, "Sample listing");
    }
}
