
package com.example.mlssearch.api;

import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.domain.Status;
import com.example.mlssearch.repository.ListingCatalog;
import com.example.mlssearch.service.ListingSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** Tests listing controller behavior and HTTP request binding. */
class ListingControllerTest {

    private ListingSearchService searchService;
    private ListingCatalog catalog;
    private ListingController controller;
    private MockMvc mockMvc;

    /** Creates isolated controller dependencies before each test. */
    @BeforeEach
    void setUp() {
        searchService = mock(ListingSearchService.class);
        catalog = mock(ListingCatalog.class);
        controller = new ListingController(searchService, catalog);

        // Exercises Spring MVC request mapping and parameter conversion.
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    /**
     * Verifies that all query values are passed unchanged
     * to the search service.
     */
    @Test
    void searchDelegatesFiltersAndPagination() {
        PageResponse<ListingSearchResult> expected =
                new PageResponse<>(List.of(), 2, 7, 0, 0, false, false);

        when(searchService.search(
                new BigDecimal("100"),
                new BigDecimal("500"),
                2,
                "Seattle",
                "deck",
                new BigDecimal("400"),
                2,
                7
        )).thenReturn(expected);

        PageResponse<ListingSearchResult> actual = controller.search(
                new BigDecimal("100"),
                new BigDecimal("500"),
                2,
                "Seattle",
                "deck",
                new BigDecimal("400"),
                2,
                7
        );

        assertEquals(expected, actual);

        verify(searchService).search(
                new BigDecimal("100"),
                new BigDecimal("500"),
                2,
                "Seattle",
                "deck",
                new BigDecimal("400"),
                2,
                7
        );

        verifyNoMoreInteractions(searchService, catalog);
    }

    /**
     * Verifies malformed numeric query parameters return HTTP 400.
     *
     * Spring MVC must reject invalid values before invoking the controller
     * or search service.
     */
    @ParameterizedTest(name = "Invalid {0}={1} returns HTTP 400")
    @CsvSource({
            "minPrice, not-a-number",
            "maxPrice, 1.2.3",
            "minBedrooms, three",
            "targetBudget, not-a-number",
            "page, first",
            "pageSize, ten"
    })
    void malformedNumericQueryParameterReturnsBadRequest(
            String parameterName,
            String invalidValue
    ) throws Exception {

        mockMvc.perform(
                        get("/api/listings/search")
                                .param(parameterName, invalidValue)
                )
                .andExpect(status().isBadRequest());

        // Request binding should fail before business logic is invoked.
        verifyNoInteractions(searchService, catalog);
    }

    /**
     * Verifies empty optional text filters are accepted by request binding.
     *
     * Blank city and keyword values are valid inputs. The service is
     * responsible for normalizing them and disabling those filters.
     */
    @Test
    void blankTextFiltersAreAcceptedByRequestBinding() throws Exception {
        PageResponse<ListingSearchResult> expected =
                new PageResponse<>(List.of(), 0, 0, 0, 0, false, false);

        when(searchService.search(
                null, null, null, "", "   ", null, 0, 10
        )).thenReturn(expected);

        mockMvc.perform(
                        get("/api/listings/search")
                                .param("city", "")
                                .param("keyword", "   ")
                )
                .andExpect(status().isOk());

        verify(searchService).search(
                null, null, null, "", "   ", null, 0, 10
        );

        verifyNoMoreInteractions(searchService, catalog);
    }

    /** Converts invalid catalog data into a controlled HTTP 500 response. */
    @Test
    void nullCatalogListingReturnsSafeInternalServerError() throws Exception {
        when(catalog.findAll()).thenReturn(java.util.Arrays.asList(sampleListing(), null));
        ListingSearchService catalogBackedService = new ListingSearchService(
                catalog,
                Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC)
        );
        MockMvc catalogMvc = MockMvcBuilders
                .standaloneSetup(new ListingController(catalogBackedService, catalog))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        catalogMvc.perform(get("/api/listings/search"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected server error occurred."));

        verify(catalog).findAll();
        verifyNoMoreInteractions(catalog);
    }

    /** Returns the source-local listing when it exists. */
    @Test
    void getBySourceAndIdReturnsFoundListing() {
        MlsListing expected = sampleListing();

        when(catalog.findBySourceAndId("MLS_A", "1"))
                .thenReturn(Optional.of(expected));

        assertEquals(
                expected,
                controller.getBySourceAndId("MLS_A", "1")
        );

        verify(catalog).findBySourceAndId("MLS_A", "1");
        verifyNoMoreInteractions(searchService, catalog);
    }

    /** Returns HTTP 404 when the source and identifier pair does not exist. */
    @Test
    void getBySourceAndIdReturnsNotFoundWhenMissing() {
        when(catalog.findBySourceAndId("MLS_A", "missing"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.getBySourceAndId("MLS_A", "missing")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(catalog).findBySourceAndId("MLS_A", "missing");
        verifyNoMoreInteractions(searchService, catalog);
    }

    /** Returns distinct source identifiers in alphabetical order. */
    @Test
    void sourcesAreDistinctAndSorted() {
        when(catalog.findAll()).thenReturn(List.of(
                sampleListing(),
                sampleListing("MLS_B", "2"),
                sampleListing("MLS_A", "3")
        ));

        assertEquals(
                List.of("MLS_A", "MLS_B"),
                controller.sources()
        );

        verify(catalog).findAll();
        verifyNoMoreInteractions(searchService, catalog);
    }

    /** Creates a valid fixture listing for controller tests. */
    private static MlsListing sampleListing() {
        return sampleListing("MLS_A", "1");
    }

    /** Creates a fixture listing with the requested source and identifier. */
    private static MlsListing sampleListing(String source, String id) {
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
                LocalDate.parse("2026-12-01"),
                Status.active,
                "Sample listing"
        );
    }
}
