package com.example.mlssearch.api;

import java.util.List;

/** A small page envelope that is independent of Spring Data. */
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
