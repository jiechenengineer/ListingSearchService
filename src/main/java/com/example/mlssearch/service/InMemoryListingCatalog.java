package com.example.mlssearch.service;

import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.domain.Status;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Synthetic sample data. Replace this adapter with an MLS feed/database adapter. */
@Repository
public class InMemoryListingCatalog implements ListingCatalog {
    private final List<MlsListing> listings = buildListings();

    private static List<MlsListing> buildListings() {
        List<MlsListing> original = List.of(
            listing("1001", "MLS_A", "3128 SW Example Street", "Federal Way", "WA", "98023", "625000", 4, 2.5, 2240, 47.2912, -122.3612, "2026-11-29", "active",
                    "Updated craftsman home with remodeled kitchen, open living area, fenced yard, and two-car garage."),
            listing("1001", "MLS_B", "3128 Southwest Example Street", "Federal Way", "WA", "98023", "629000", 4, 2.5, 2240, 47.2912, -122.3612, "2026-11-27", "active",
                    "Bright craftsman with renovated kitchen, fenced backyard, and easy access to parks and commuter routes."),
            listing("1002", "MLS_A", "1817 N Junett Street", "Tacoma", "WA", "98406", "549000", 3, 2.0, 1760, 47.2581, -122.4868, "2026-12-02", "active","Charming North Tacoma home with hardwood floors, updated bathrooms, and a sunny deck."),
            listing("1003", "MLS_A", "7421 26th Avenue NW", "Seattle", "WA", "98117", "899000", 3, 2.5, 1980, 47.6821, -122.3895, "2026-11-24", "active","Move-in ready Ballard home with modern finishes, efficient layout, and a private garden."),
            listing("2001", "MLS_B", "904 S 3rd Street", "Renton", "WA", "98055", "485000", 3, 1.75, 1640, 47.4659, -122.2071, "2026-12-04", "active","Well-maintained home with a renovated kitchen, large deck, and convenient transit access."),
            listing("2002", "MLS_B", "1520 S 12th Street", "Tacoma", "WA", "98405", "415000", 2, 1.0, 1210, 47.2508, -122.4593, "2026-11-18", "active","Classic bungalow with original character, updated electrical, and a detached garage."),
            listing("1004", "MLS_A", "2806  SW 312th Place", "Federal Way", "WA", "98023", "715000", 5, 3.0, 2860, 47.3270, -122.3650, "2026-12-01", "active","Spacious five-bedroom home with bonus room, renovated kitchen, and covered outdoor patio."),
            listing("3001", "MLS_C", "410 Cedar Avenue", "Auburn", "WA", "98002", "399000", 3, 1.5, 1380, 47.3043, -122.2285, "2026-11-15", "active","Affordable rambler with a large lot, fresh paint, and room for gardening."),
            listing("3002", "MLS_C", "1208 Lake Washington Boulevard", "Renton", "WA", "98056", "1095000", 4, 3.5, 3120, 47.5001, -122.1902, "2026-12-05", "active","Lake-view property with open-concept living, chef kitchen, and spacious primary suite."),
            listing("1005", "MLS_A", "67 W Main Street", "Auburn", "WA", "98001", "565000", 4, 2.75, 2100, 47.3073, -122.2364, "2026-10-30", "sold","Updated two-story home close to downtown, schools, and neighborhood shopping."),
            listing("2003", "MLS_B", "2214 NE 12th Street", "Renton", "WA", "98056", "675000", 4, 2.5, 2350, 47.5057, -122.1787, "2026-11-09", "active","Quiet residential setting with a remodeled primary bath, fireplace, and fenced yard."),
            listing("4001", "MLS_D", "905 Market Street", "Kirkland", "WA", "98033", "1250000", 3, 2.5, 2050, 47.6769, -122.2060, "2026-12-03", "active","Contemporary home near waterfront parks with premium appliances and a rooftop deck."),
            listing("4002", "MLS_D", "7810 S 120th Street", "Seattle", "WA", "98178", "520000", 4, 2.0, 1875, 47.4960, -122.2390, "2026-11-21", "sold","Well-cared-for home with renovated kitchen, large backyard, and easy freeway access."),
            listing("4003", "MLS_D", "1515 S 3rd Avenue", "Sequim", "WA", "98382", "610000", 3, 2.0, 1920, 48.0780, -123.1010, "2026-11-12", "active","One-level home with mountain views, open floor plan, and a landscaped garden.")
        );
        List<MlsListing> requestedExamples = List.of(
            listing("A1", "MLS_A", "123 Main St, Apt 4B", "Springfield", "VA", "22150", "450000", 2, 1.5, 980, 38.7893, -77.1873, "2026-08-29", "active", "Bright top-floor condo near shops and transit. Pet friendly."),
            listing("B7", "MLS_B", "123 Main Street, Unit 4B", "Springfield", "VA", "22150", "452000", 2, 1.5, 980, 38.7893, -77.1873, "2026-08-27", "active", "Top floor condo, walk to shopping. Pets allowed."),
            listing("A2", "MLS_A", "456 Oak Ave", "Springfield", "VA", "22150", "525000", 3, 2.0, 1450, 38.7791, -77.1901, "2026-09-02", "active", "Updated kitchen, fenced yard, close to schools."),
            listing("B8", "MLS_B", "456 Oak Avenue", "Springfield", "VA", "22151", "527500", 3, 2.0, 1450, 38.7791, -77.1901, "2026-08-30", "sold", "Renovated kitchen, fenced backyard, near schools."),
            listing("A3", "MLS_A", "789 Pine Rd", "Fairfax", "VA", "22030", "399000", 2, 1.0, 850, 38.8462, -77.3064, "2026-09-01", "active", "Cozy starter home, no pets."),
            listing("B9", "MLS_B", "789 Pine Rd", "Fairfax", "VA", "22030", "399500", 2, 1.0, 850, 38.8462, -77.3064, "2026-08-25", "active", "Cozy starter home, pets not permitted."),
            listing("A4", "MLS_A", "22 Birch Ln", "Reston", "VA", "20190", "610000", 4, 3.0, 2100, 38.9586, -77.3570, "2026-09-03", "sold", "Spacious family home near Reston Town Center. Pets welcome."),
            listing("B10", "MLS_B", "100 Maple Dr", "Reston", "VA", "20190", "585000", 3, 2.5, 1900, 38.9601, -77.3499, "2026-08-20", "active", "Townhome with 2-car garage, community pool."),
            listing("A5", "MLS_A", "55 Elm Ct", "Vienna", "VA", "22180", "470000", 3, 2.0, 1300, 38.9012, -77.2653, "2026-09-04", "active", "Quiet cul-de-sac, walkable to Metro. No pets."),
            listing("B11", "MLS_B", "55 Elm Court", "Vienna", "VA", "22180", "465000", 3, 2.0, 1300, 38.9012, -77.2653, "2026-08-15", "sold", "Peaceful street, close to Metro. Pet restrictions apply."),
            listing("A6", "MLS_A", "300 Cedar Blvd", "Manassas", "VA", "20110", "415000", 3, 2.0, 1600, 38.7509, -77.4753, "2026-08-10", "active", "Split-level home, large driveway, pets allowed."),
            listing("A7", "MLS_A", "42 Willow Way", "Chantilly", "VA", "20151", "540000", 4, 2.5, 1950, 38.8909, -77.4316, "2026-07-28", "pending", "Corner lot, recently painted, no pets due to HOA.")
        );
        java.util.ArrayList<MlsListing> additional = new java.util.ArrayList<>(requestedExamples);
        String[] cities = {"Alexandria", "Arlington", "Herndon", "Leesburg", "Woodbridge", "Falls Church"};
        String[] streets = {"Lakeview", "Cedar", "Meadow", "Park", "Sunrise", "Forest", "Hilltop"};
        String[] statuses = {"active", "pending", "sold"};
        for (int i = 0; i < 38; i++) {
            String city = cities[i % cities.length];
            String street = streets[i % streets.length];
            int number = 100 + (i * 17);
            int price = 360000 + (i * 13750);
            int bedrooms = 2 + (i % 4);
            additional.add(listing("S" + (i + 1), "MLS_" + (char)('A' + (i % 4)),
                    number + " " + street + " " + (i % 2 == 0 ? "Drive" : "Road"), city, "VA",
                    String.format("22%03d", 100 + i), Integer.toString(price), bedrooms,
                    1.0 + (i % 4) * 0.5, 900 + i * 31, 38.6 + (i % 20) * 0.012,
                    -77.5 + (i % 16) * 0.013, LocalDate.of(2026, 8, 1).plusDays(i).toString(),
                    statuses[i % statuses.length], "Sample " + street.toLowerCase() + " home with updated interior, outdoor space, and convenient local access."));
        }
        return java.util.stream.Stream.concat(original.stream(), additional.stream()).toList();
    }

    @Override
    public List<MlsListing> findAll() {
        return listings;
    }

    @Override
    public Optional<MlsListing> findBySourceAndId(String source, String id) {
        return listings.stream()
                .filter(listing -> listing.source().equalsIgnoreCase(source)
                        && listing.id().equals(id))
                .findFirst();
    }

    private static MlsListing listing(
            String id, String source, String address, String city, String state, String zip,
            String price, int bedrooms, double bathrooms, int sqft,
            double latitude, double longitude, String listedDate, String status, String description
    ) {
        return new MlsListing(id, source, address, city, state, zip,
                new BigDecimal(price), bedrooms, bathrooms, sqft, latitude, longitude,
                LocalDate.parse(listedDate), Status.fromValue(status), description);
    }
}
