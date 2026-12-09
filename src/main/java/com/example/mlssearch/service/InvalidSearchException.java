package com.example.mlssearch.service;

/** Signals that a search request contains a supportedly parsed but invalid filter value. */
public class InvalidSearchException extends RuntimeException {
    /** Creates a validation exception with a user-readable explanation. */
    public InvalidSearchException(String message) {
        super(message);
    }
}
