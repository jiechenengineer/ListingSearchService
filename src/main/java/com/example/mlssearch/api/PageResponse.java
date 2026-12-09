package com.example.mlssearch.api;

import java.util.List;

/** Page envelope with results, totals, and navigation flags, independent of Spring Data. */
public record PageResponse<T>(
        List<T> results,
        int page,
        int pageSize,
        long totalElements,
        int totalPages,
        boolean hasPrevious,
        boolean hasNext
) {
}
