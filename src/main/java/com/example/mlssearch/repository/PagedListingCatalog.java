package com.example.mlssearch.repository;

import com.example.mlssearch.domain.MlsListing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Optional catalog capability for filtering, ranking, and paging in the database. */
public interface PagedListingCatalog extends ListingCatalog {
    CatalogPage findPage(BigDecimal minPrice, BigDecimal maxPrice, Integer minBedrooms,
                         String city, String keyword, BigDecimal targetBudget,
                         LocalDate today, int page, int pageSize);

    record CatalogPage(List<MlsListing> listings, long totalElements) {
    }
}
