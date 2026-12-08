package com.example.mlssearch.service;

import com.example.mlssearch.domain.MlsListing;

import java.util.List;
import java.util.Optional;

public interface ListingCatalog {
    List<MlsListing> findAll();

    Optional<MlsListing> findBySourceAndId(String source, String id);
}
