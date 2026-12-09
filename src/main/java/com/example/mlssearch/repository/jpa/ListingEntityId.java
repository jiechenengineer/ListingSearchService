package com.example.mlssearch.repository.jpa;

import java.io.Serializable;
import java.util.Objects;

/** Composite key used because listing IDs are scoped to their MLS source. */
public class ListingEntityId implements Serializable {
    private String source;
    private String id;

    public ListingEntityId() {
    }

    public ListingEntityId(String source, String id) {
        this.source = source;
        this.id = id;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ListingEntityId that)) return false;
        return Objects.equals(source, that.source) && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(source, id);
    }
}
