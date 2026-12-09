package com.example.mlssearch.api;

import com.example.mlssearch.domain.MlsListing;

/** Search result with an explainable relevance score and score-component breakdown. */
public record ListingSearchResult(
        MlsListing listing,
        double relevanceScore,
        Double budgetFitScore,
        double recencyScore
) {
}
