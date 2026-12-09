package com.example.mlssearch.support;

import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.domain.Status;
import com.example.mlssearch.repository.ListingCatalog;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Test fixture containing representative sample listings. */
public class SampleListingCatalog implements ListingCatalog {
    private final List<MlsListing> listings = buildListings();

    /** Builds the immutable demonstration dataset. */
    private static List<MlsListing> buildListings() {
        return List.copyOf(java.util.Arrays.asList(
                listing("1001", "MLS_A", "3128 SW Example Street", "Federal Way", "WA", "98023", "625000", 4, 2.5f, 2240, 47.2912f, -122.3612f, "2026-11-29", "sold",
                        "Updated craftsman home with remodeled kitchen, open living area, fenced yard, and two-car garage."),
                listing("1001B", "MLS_B", "3128 Southwest Example Street", "Federal Way", "WA", "98023", "629000", 4, 2.5f, 2240, 47.2912f, -122.3612f, "2026-11-27", "active",
                        "Bright craftsman with renovated kitchen, fenced backyard, and easy access to parks and commuter routes."),
                listing("1002", "MLS_A", "1817 N Junett Street", "Tacoma", "WA", "98406", "549000", 3, 2.0f, 1760, 47.2581f, -122.4868f, "2026-12-02", "active",
                        "Charming North Tacoma home with hardwood floors, updated bathrooms, and a sunny deck."),
                listing("1003", "MLS_A", "7421 26th Avenue NW", "Seattle", "WA", "98117", "899000", 3, 2.5f, 1980, 47.6821f, -122.3895f, "2026-11-24", "active",
                        "Move-in ready Ballard home with modern finishes, efficient layout, and a private garden."),
                listing("2001", "MLS_B", "904 S 3rd Street", "Renton", "WA", "98055", "485000", 3, 1.75f, 1640, 47.4659f, -122.2071f, "2026-12-04", "active",
                        "Well-maintained home with a renovated kitchen, large deck, and convenient transit access."),
                listing("2002", "MLS_B", "1520 S 12th Street", "Tacoma", "WA", "98405", "415000", 2, 1.0f, 1210, 47.2508f, -122.4593f, "2026-11-18", "active",
                        "Classic bungalow with original character, updated electrical, and a detached garage."),
                listing("1004", "MLS_A", "2806 SW 312th Place", "Federal Way", "WA", "98023", "715000", 5, 3.0f, 2860, 47.3270f, -122.3650f, "2026-12-01", "active",
                        "Spacious five-bedroom home with bonus room, renovated kitchen, and covered outdoor patio."),
                listing("3001", "MLS_C", "410 Cedar Avenue", "Auburn", "WA", "98002", "399000", 3, 1.5f, 1380, 47.3043f, -122.2285f, "2026-11-15", "active",
                        "Affordable rambler with a large lot, fresh paint, and room for gardening."),
                listing("3002", "MLS_C", "1208 Lake Washington Boulevard", "Renton", "WA", "98056", "1095000", 4, 3.5f, 3120, 47.5001f, -122.1902f, "2026-12-05", "active",
                        "Lake-view property with open-concept living, chef kitchen, and spacious primary suite."),
                listing("1005", "MLS_A", "67 W Main Street", "Auburn", "WA", "98001", "565000", 4, 2.75f, 2100, 47.3073f, -122.2364f, "2026-10-30", "sold",
                        "Updated two-story home close to downtown, schools, and neighborhood shopping."),
                listing("2003", "MLS_B", "2214 NE 12th Street", "Renton", "WA", "98056", "675000", 4, 2.5f, 2350, 47.5057f, -122.1787f, "2026-11-09", "active",
                        "Quiet residential setting with a remodeled primary bath, fireplace, and fenced yard."),
                listing("4001", "MLS_D", "905 Market Street", "Kirkland", "WA", "98033", "1250000", 3, 2.5f, 2050, 47.6769f, -122.2060f, "2026-12-03", "active",
                        "Contemporary home near waterfront parks with premium appliances and a rooftop deck."),
                listing("4002", "MLS_D", "7810 S 120th Street", "Seattle", "WA", "98178", "520000", 4, 2.0f, 1875, 47.4960f, -122.2390f, "2026-11-21", "sold",
                        "Well-cared-for home with renovated kitchen, large backyard, and easy freeway access."),
                listing("4003", "MLS_D", "1515 S 3rd Avenue", "Sequim", "WA", "98382", "610000", 3, 2.0f, 1920, 48.0780f, -123.1010f, "2026-11-12", "active",
                        "One-level home with mountain views, open floor plan, and a landscaped garden."),
                listing("A1", "MLS_A", "123 Main St, Apt 4B", "Springfield", "VA", "22150", "450000", 2, 1.5f, 980, 38.7893f, -77.1873f, "2026-08-29", "active",
                        "Bright top-floor condo near shops and transit. Pet friendly."),
                listing("B7", "MLS_B", "123 Main Street, Unit 4B", "Springfield", "VA", "22150", "452000", 2, 1.5f, 980, 38.7893f, -77.1873f, "2026-08-27", "active",
                        "Top floor condo, walk to shopping. Pets allowed."),
                listing("A2", "MLS_A", "456 Oak Ave", "Springfield", "VA", "22150", "525000", 3, 2.0f, 1450, 38.7791f, -77.1901f, "2026-09-02", "active",
                        "Updated kitchen, fenced yard, close to schools."),
                listing("B8", "MLS_B", "456 Oak Avenue", "Springfield", "VA", "22151", "527500", 3, 2.0f, 1450, 38.7791f, -77.1901f, "2026-08-30", "sold",
                        "Renovated kitchen, fenced backyard, near schools."),
                listing("A3", "MLS_A", "789 Pine Rd", "Fairfax", "VA", "22030", "399000", 2, 1.0f, 850, 38.8462f, -77.3064f, "2026-09-01", "active",
                        "Cozy starter home, no pets."),
                listing("B9", "MLS_B", "789 Pine Rd", "Fairfax", "VA", "22030", "399500", 2, 1.0f, 850, 38.8462f, -77.3064f, "2026-08-25", "active",
                        "Cozy starter home, pets not permitted."),
                listing("A4", "MLS_A", "22 Birch Ln", "Reston", "VA", "20190", "610000", 4, 3.0f, 2100, 38.9586f, -77.3570f, "2026-09-03", "sold",
                        "Spacious family home near Reston Town Center. Pets welcome."),
                listing("B10", "MLS_B", "100 Maple Dr", "Reston", "VA", "20190", "585000", 3, 2.5f, 1900, 38.9601f, -77.3499f, "2026-08-20", "active",
                        "Townhome with 2-car garage, community pool."),
                listing("A5", "MLS_A", "55 Elm Ct", "Vienna", "VA", "22180", "470000", 3, 2.0f, 1300, 38.9012f, -77.2653f, "2026-09-04", "active",
                        "Quiet cul-de-sac, walkable to Metro. No pets."),
                listing("B11", "MLS_B", "55 Elm Court", "Vienna", "VA", "22180", "465000", 3, 2.0f, 1300, 38.9012f, -77.2653f, "2026-08-15", "sold",
                        "Peaceful street, close to Metro. Pet restrictions apply."),
                listing("A6", "MLS_A", "300 Cedar Blvd", "Manassas", "VA", "20110", "415000", 3, 2.0f, 1600, 38.7509f, -77.4753f, "2026-08-10", "active",
                        "Split-level home, large driveway, pets allowed."),
                listing("A7", "MLS_A", "42 Willow Way", "Chantilly", "VA", "20151", "540000", 4, 2.5f, 1950, 38.8909f, -77.4316f, "2026-07-28", "pending",
                        "Corner lot, recently painted, no pets due to HOA."),
                listing("S1", "MLS_A", "100 Lakeview Drive", "Alexandria", "VA", "22100", "360000", 2, 1.0f, 900, 38.6000f, -77.5000f, "2026-08-01", "active",
                        "Sample lakeview home with updated interior, outdoor space, and convenient local access."),
                listing("S2", "MLS_B", "117 Cedar Road", "Arlington", "VA", "22101", "373750", 3, 1.5f, 931, 38.6120f, -77.4870f, "2026-08-02", "pending",
                        "Sample cedar home with updated interior, outdoor space, and convenient local access."),
                listing("S3", "MLS_C", "134 Meadow Drive", "Herndon", "VA", "22102", "387500", 4, 2.0f, 962, 38.6240f, -77.4740f, "2026-08-03", "sold",
                        "Sample meadow home with updated interior, outdoor space, and convenient local access."),
                listing("S4", "MLS_D", "151 Park Road", "Leesburg", "VA", "22103", "401250", 5, 2.5f, 993, 38.6360f, -77.4610f, "2026-08-04", "active",
                        "Sample park home with updated interior, outdoor space, and convenient local access."),
                listing("S5", "MLS_A", "168 Sunrise Drive", "Woodbridge", "VA", "22104", "415000", 2, 1.0f, 1024, 38.6480f, -77.4480f, "2026-08-05", "pending",
                        "Sample sunrise home with updated interior, outdoor space, and convenient local access."),
                listing("S6", "MLS_B", "185 Forest Road", "Falls Church", "VA", "22105", "428750", 3, 1.5f, 1055, 38.6600f, -77.4350f, "2026-08-06", "sold",
                        "Sample forest home with updated interior, outdoor space, and convenient local access."),
                listing("S7", "MLS_C", "202 Hilltop Drive", "Alexandria", "VA", "22106", "442500", 4, 2.0f, 1086, 38.6720f, -77.4220f, "2026-08-07", "active",
                        "Sample hilltop home with updated interior, outdoor space, and convenient local access."),
                listing("S8", "MLS_D", "219 Lakeview Road", "Arlington", "VA", "22107", "456250", 5, 2.5f, 1117, 38.6840f, -77.4090f, "2026-08-08", "pending",
                        "Sample lakeview home with updated interior, outdoor space, and convenient local access."),
                listing("S9", "MLS_A", "236 Cedar Drive", "Herndon", "VA", "22108", "470000", 2, 1.0f, 1148, 38.6960f, -77.3960f, "2026-08-09", "sold",
                        "Sample cedar home with updated interior, outdoor space, and convenient local access."),
                listing("S10", "MLS_B", "253 Meadow Road", "Leesburg", "VA", "22109", "483750", 3, 1.5f, 1179, 38.7080f, -77.3830f, "2026-08-10", "active",
                        "Sample meadow home with updated interior, outdoor space, and convenient local access."),
                listing("S11", "MLS_C", "270 Park Drive", "Woodbridge", "VA", "22110", "497500", 4, 2.0f, 1210, 38.7200f, -77.3700f, "2026-08-11", "pending",
                        "Sample park home with updated interior, outdoor space, and convenient local access."),
                listing("S12", "MLS_D", "287 Sunrise Road", "Falls Church", "VA", "22111", "511250", 5, 2.5f, 1241, 38.7320f, -77.3570f, "2026-08-12", "sold",
                        "Sample sunrise home with updated interior, outdoor space, and convenient local access."),
                listing("S13", "MLS_A", "304 Forest Drive", "Alexandria", "VA", "22112", "525000", 2, 1.0f, 1272, 38.7440f, -77.3440f, "2026-08-13", "active",
                        "Sample forest home with updated interior, outdoor space, and convenient local access."),
                listing("S14", "MLS_B", "321 Hilltop Road", "Arlington", "VA", "22113", "538750", 3, 1.5f, 1303, 38.7560f, -77.3310f, "2026-08-14", "pending",
                        "Sample hilltop home with updated interior, outdoor space, and convenient local access."),
                listing("S15", "MLS_C", "338 Lakeview Drive", "Herndon", "VA", "22114", "552500", 4, 2.0f, 1334, 38.7680f, -77.3180f, "2026-08-15", "sold",
                        "Sample lakeview home with updated interior, outdoor space, and convenient local access."),
                listing("S16", "MLS_D", "355 Cedar Road", "Leesburg", "VA", "22115", "566250", 5, 2.5f, 1365, 38.7800f, -77.3050f, "2026-08-16", "active",
                        "Sample cedar home with updated interior, outdoor space, and convenient local access."),
                listing("S17", "MLS_A", "372 Meadow Drive", "Woodbridge", "VA", "22116", "580000", 2, 1.0f, 1396, 38.7920f, -77.2920f, "2026-08-17", "pending",
                        "Sample meadow home with updated interior, outdoor space, and convenient local access."),
                listing("S18", "MLS_B", "389 Park Road", "Falls Church", "VA", "22117", "593750", 3, 1.5f, 1427, 38.8040f, -77.2920f, "2026-08-18", "sold",
                        "Sample park home with updated interior, outdoor space, and convenient local access."),
                listing("S19", "MLS_C", "406 Sunrise Drive", "Alexandria", "VA", "22118", "607500", 4, 2.0f, 1458, 38.8160f, -77.2920f, "2026-08-19", "active",
                        "Sample sunrise home with updated interior, outdoor space, and convenient local access."),
                listing("S20", "MLS_D", "423 Forest Road", "Arlington", "VA", "22119", "621250", 5, 2.5f, 1489, 38.8280f, -77.2920f, "2026-08-20", "pending",
                        "Sample forest home with updated interior, outdoor space, and convenient local access."),
                listing("S21", "MLS_A", "440 Hilltop Drive", "Herndon", "VA", "22120", "635000", 2, 1.0f, 1520, 38.6000f, -77.5000f, "2026-08-21", "sold",
                        "Sample hilltop home with updated interior, outdoor space, and convenient local access."),
                listing("S22", "MLS_B", "457 Lakeview Road", "Leesburg", "VA", "22121", "648750", 3, 1.5f, 1551, 38.6120f, -77.4870f, "2026-08-22", "active",
                        "Sample lakeview home with updated interior, outdoor space, and convenient local access."),
                listing("S23", "MLS_C", "474 Cedar Drive", "Woodbridge", "VA", "22122", "662500", 4, 2.0f, 1582, 38.6240f, -77.4740f, "2026-08-23", "pending",
                        "Sample cedar home with updated interior, outdoor space, and convenient local access."),
                listing("S24", "MLS_D", "491 Meadow Road", "Falls Church", "VA", "22123", "676250", 5, 2.5f, 1613, 38.6360f, -77.4610f, "2026-08-24", "sold",
                        "Sample meadow home with updated interior, outdoor space, and convenient local access."),
                listing("S25", "MLS_A", "508 Park Drive", "Alexandria", "VA", "22124", "690000", 2, 1.0f, 1644, 38.6480f, -77.4480f, "2026-08-25", "active", "Sample park home with updated interior, outdoor space, and convenient local access."),
                listing("S26", "MLS_B", "525 Sunrise Road", "Arlington", "VA", "22125", "703750", 3, 1.5f, 1675, 38.6600f, -77.4350f, "2026-08-26", "pending", "Sample sunrise home with updated interior, outdoor space, and convenient local access."),
                listing("S27", "MLS_C", "542 Forest Drive", "Herndon", "VA", "22126", "717500", 4, 2.0f, 1706, 38.6720f, -77.4220f, "2026-08-27", "sold", "Sample forest home with updated interior, outdoor space, and convenient local access."),
                listing("S28", "MLS_D", "559 Hilltop Road", "Leesburg", "VA", "22127", "731250", 5, 2.5f, 1737, 38.6840f, -77.4090f, "2026-08-28", "active", "Sample hilltop home with updated interior, outdoor space, and convenient local access."),
                listing("S29", "MLS_A", "576 Lakeview Drive", "Woodbridge", "VA", "22128", "745000", 2, 1.0f, 1768, 38.6960f, -77.3960f, "2026-08-29", "pending", "Sample lakeview home with updated interior, outdoor space, and convenient local access."),
                listing("S30", "MLS_B", "593 Cedar Road", "Falls Church", "VA", "22129", "758750", 3, 1.5f, 1799, 38.7080f, -77.3830f, "2026-08-30", "sold", "Sample cedar home with updated interior, outdoor space, and convenient local access."),
                listing("S31", "MLS_C", "610 Meadow Drive", "Alexandria", "VA", "22130", "772500", 4, 2.0f, 1830, 38.7200f, -77.3700f, "2026-08-31", "active", "Sample meadow home with updated interior, outdoor space, and convenient local access."),
                listing("S32", "MLS_D", "627 Park Road", "Arlington", "VA", "22131", "786250", 5, 2.5f, 1861, 38.7320f, -77.3570f, "2026-09-01", "pending", "Sample park home with updated interior, outdoor space, and convenient local access."),
                listing("S33", "MLS_A", "644 Sunrise Drive", "Herndon", "VA", "22132", "800000", 2, 1.0f, 1892, 38.7440f, -77.3440f, "2026-09-02", "sold", "Sample sunrise home with updated interior, outdoor space, and convenient local access."),
                listing("S34", "MLS_B", "661 Forest Road", "Leesburg", "VA", "22133", "813750", 3, 1.5f, 1923, 38.7560f, -77.3310f, "2026-09-03", "active", "Sample forest home with updated interior, outdoor space, and convenient local access."),
                listing("S35", "MLS_C", "678 Hilltop Drive", "Woodbridge", "VA", "22134", "827500", 4, 2.0f, 1954, 38.7680f, -77.3180f, "2026-09-04", "pending", "Sample hilltop home with updated interior, outdoor space, and convenient local access."),
                listing("S36", "MLS_D", "695 Lakeview Road", "Falls Church", "VA", "22135", "841250", 5, 2.5f, 1985, 38.7800f, -77.3050f, "2026-09-05", "sold", "Sample lakeview home with updated interior, outdoor space, and convenient local access."),
                listing("S37", "MLS_A", "712 Cedar Drive", "Alexandria", "VA", "22136", "855000", 2, 1.0f, 2016, 38.7920f, -77.2920f, "2026-09-06", "active", "Sample cedar home with updated interior, outdoor space, and convenient local access."),
                listing("S38", "MLS_B", "729 Meadow Road", "Arlington", "VA", "22137", "868750", 3, 1.5f, 2047, 38.8040f, -77.2920f, "2026-09-07", "pending", "Sample meadow home with updated interior, outdoor space, and convenient local access.")
        ));
    }

    /** Returns the immutable catalog snapshot. */
    @Override
    public List<MlsListing> findAll() {
        return listings;
    }

    /** Finds a listing by source and identifier, matching source case-insensitively. */
    @Override
    public Optional<MlsListing> findBySourceAndId(String source, String id) {
        return listings.stream()
                .filter(listing -> listing.source().equalsIgnoreCase(source)
                        && listing.id().equals(id))
                .findFirst();
    }

    /** Converts one compact seed row into the strongly typed listing model. */
    private static MlsListing listing(
            String id, String source, String address, String city, String state, String zip,
            String price, int bedrooms, float bathrooms, int sqft,
            float latitude, float longitude, String listedDate, String status, String description
    ) {
        return new MlsListing(id, source, address, city, state, zip,
                new BigDecimal(price), bedrooms, bathrooms, sqft, latitude, longitude,
                LocalDate.parse(listedDate), Status.fromValue(status), description);
    }
}
