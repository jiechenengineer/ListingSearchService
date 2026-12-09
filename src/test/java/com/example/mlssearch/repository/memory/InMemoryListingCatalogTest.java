package com.example.mlssearch.repository.memory;

import com.example.mlssearch.domain.MlsListing;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the immutable in-memory catalog's listing contents and lookup semantics. */
class InMemoryListingCatalogTest {
    private final InMemoryListingCatalog catalog = new InMemoryListingCatalog();

    /** Contains the base listings and all fifty added examples. */
    @Test
    void returnsAllSampleListings() {
        List<MlsListing> listings = catalog.findAll();

        assertEquals(64, listings.size());
        assertTrue(listings.stream().anyMatch(listing -> listing.id().equals("A1")));
        assertTrue(listings.stream().anyMatch(listing -> listing.id().equals("S38")));
    }

    /** Matches source without regard to case while preserving identifier case. */
    @Test
    void looksUpByCaseInsensitiveSourceAndExactIdentifier() {
        assertTrue(catalog.findBySourceAndId("mls_a", "A1").isPresent());
        assertFalse(catalog.findBySourceAndId("MLS_A", "a1").isPresent());
    }

    /** Returns an empty optional for an unknown source and identifier pair. */
    @Test
    void returnsEmptyWhenNoListingMatches() {
        assertTrue(catalog.findBySourceAndId("UNKNOWN", "missing").isEmpty());
    }

    /** Prevents callers from mutating the shared sample catalog. */
    @Test
    void returnedListingsAreImmutable() {
        assertThrows(UnsupportedOperationException.class, () -> catalog.findAll().clear());
    }
}
