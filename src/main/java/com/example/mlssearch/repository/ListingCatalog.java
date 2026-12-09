package com.example.mlssearch.repository;

import com.example.mlssearch.domain.MlsListing;

import java.util.List;
import java.util.Optional;

/** Outbound port used by application services to access MLS listing records. */
public interface ListingCatalog {
    /** Returns every listing available from this catalog. */
    List<MlsListing> findAll();

    /** Finds a listing by its source-local identifier, ignoring source case. */
    Optional<MlsListing> findBySourceAndId(String source, String id);
}
