package com.example.mlssearch.repository;

import com.example.mlssearch.domain.MlsListing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Optional catalog capability for filtering, ranking, and paging in the database.
 * Implementations must apply filters before ordering and paging, preserve the
 * service ranking order, and return the count of every matching row.
 */
public interface PagedListingCatalog extends ListingCatalog {
    /**
     * Returns one zero-based page and the total number of rows matching the filters.
     * A PostgreSQL implementation uses native SQL with {@code LIMIT}/{@code OFFSET}
     * and a separate count query. The score order is rounded relevance descending,
     * listed date descending with null dates last, source ascending, then ID ascending.
     *
     * @param today fixed reference date used by recency ranking
     * @param page zero-based page index
     * @param pageSize maximum number of rows in the returned page
     * @param minPrice inclusive minimum price, or null when inactive
     * @param maxPrice inclusive maximum price, or null when inactive
     * @param minBedrooms inclusive bedroom minimum, or null when inactive
     * @param city normalized exact city filter, or null when inactive
     * @param keyword normalized description substring, or null when inactive
     * @param targetBudget budget used in relevance ranking, or null when inactive
     * @return one page and the total count of all matching rows
     */
    CatalogPage findPage(BigDecimal minPrice, BigDecimal maxPrice, Integer minBedrooms,
                         String city, String keyword, BigDecimal targetBudget,
                         LocalDate today, int page, int pageSize);

    /** One page of listings and the total number of filtered matches. */
    record CatalogPage(List<MlsListing> listings, long totalElements) {
    }
}
