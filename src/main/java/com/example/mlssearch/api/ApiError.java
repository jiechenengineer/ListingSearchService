package com.example.mlssearch.api;

import java.time.Instant;

/** Structured error response returned by the REST API. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path
) {
}
