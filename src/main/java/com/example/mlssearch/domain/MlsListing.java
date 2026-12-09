package com.example.mlssearch.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A listing as received from one MLS feed. The pair (source, id), not id alone,
 * identifies a record because different feeds may reuse the same ID. The record
 * contains normalized typed listing data used by search and the API.
 */
public record MlsListing(
        String id,
        String source,
        String address,
        String city,
        String state,
        String zip,
        BigDecimal price,
        Integer bedrooms,
        Double bathrooms,
        Integer sqft,
        Double latitude,
        Double longitude,
        LocalDate listedDate,
        Status status,
        String description
) {
}
