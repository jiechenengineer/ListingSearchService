package com.example.mlssearch.repository.jpa;

import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.repository.ListingCatalog;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** PostgreSQL-backed catalog adapter. */
@Repository
public class PostgresListingCatalog implements ListingCatalog {
    private final SpringDataListingRepository listings;

    public PostgresListingCatalog(SpringDataListingRepository listings) {
        this.listings = listings;
    }

    @Override
    public List<MlsListing> findAll() {
        return listings.findAll().stream().map(ListingEntity::toListing).toList();
    }

    @Override
    public Optional<MlsListing> findBySourceAndId(String source, String id) {
        return listings.findBySourceIgnoreCaseAndId(source, id).map(ListingEntity::toListing);
    }
}
