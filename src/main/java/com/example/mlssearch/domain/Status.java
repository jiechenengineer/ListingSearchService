package com.example.mlssearch.domain;

import java.util.Locale;

/** Listing lifecycle status exposed as lowercase active, pending, or sold. */
public enum Status {
    active,
    pending,
    sold;

    /** Returns this status as its lowercase API value. */
    public String value() { return name(); }

    /** Parses a status value case-insensitively, rejecting values outside the enum. */
    public static Status fromValue(String value) {
        if (value == null) return null;
        try {
            return Status.valueOf(value.trim().toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("status must be one of: active, pending, sold.");
        }
    }
}
