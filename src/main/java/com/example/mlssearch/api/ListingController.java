package com.example.mlssearch.api;

import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.service.ListingSearchService;
import com.example.mlssearch.repository.ListingCatalog;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

/** Exposes HTTP endpoints for searching and retrieving MLS listings. */
@RestController
@RequestMapping("/api/listings")
public class ListingController {
    private final ListingSearchService searchService;
    private final ListingCatalog catalog;

    /** Creates the controller with the search use case and catalog lookup port. */
    public ListingController(ListingSearchService searchService, ListingCatalog catalog) {
        this.searchService = searchService;
        this.catalog = catalog;
    }

    /** Searches listings using optional filters, budget ranking, and page controls. */
    @GetMapping("/search")
    public PageResponse<ListingSearchResult> search(
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer minBedrooms,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) BigDecimal targetBudget,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize
    ) {
        return searchService.search(minPrice, maxPrice, minBedrooms, city,
                keyword, targetBudget, page, pageSize);
    }

    /** Retrieves a listing; both source and id are required because IDs are source-local. */
    @GetMapping("/{source}/{id}")
    public MlsListing getBySourceAndId(@PathVariable String source, @PathVariable String id) {
        return catalog.findBySourceAndId(source, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No listing found for source='" + source + "' and id='" + id + "'."));
    }

    /** Returns sorted, distinct source identifiers present in the catalog. */
    @GetMapping("/sources")
    public List<String> sources() {
        return catalog.findAll().stream()
                .map(MlsListing::source)
                .distinct()
                .sorted()
                .toList();
    }
}
