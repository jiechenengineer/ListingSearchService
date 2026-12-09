package com.example.mlssearch.service;

/** Signals that a listing catalog returned data that cannot safely be searched. */
public class CatalogDataException extends RuntimeException {
    /** Creates an exception with a safe description of the invalid catalog response. */
    public CatalogDataException(String message) {
        super(message);
    }
}
