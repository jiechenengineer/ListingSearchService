# Appendix A — PostgreSQL Database Schema and Sample Data

This appendix documents the PostgreSQL database setup, table schema, validation constraints, timestamp management, sample data, and indexes used by the MLS Listing Search application.

## A.1 Database Initialization

```sql
CREATE DATABASE listing_search;
```

Connect to the newly created database using `psql`:

```sql
\c listing_search
```

Set the default table access method:

```sql
SET default_table_access_method = heap;
```

## A.2 Listings Table Definition

```sql
CREATE TABLE public.listings (
    id VARCHAR(255) NOT NULL,
    source VARCHAR(50) NOT NULL,

    address VARCHAR(255),
    city VARCHAR(100),
    state VARCHAR(50),
    zip VARCHAR(20),

    price NUMERIC(12, 2) NOT NULL,
    bedrooms INTEGER,
    bathrooms REAL,
    sqft INTEGER,

    latitude REAL,
    longitude REAL,

    listed_date DATE,
    status VARCHAR(20) NOT NULL,
    description TEXT,

    created_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    description_search TSVECTOR
        GENERATED ALWAYS AS (
            to_tsvector(
                'english'::regconfig,
                COALESCE(description, '')
            )
        ) STORED,

    CONSTRAINT listings_pkey
        PRIMARY KEY (id),

    CONSTRAINT chk_listings_price
        CHECK (price >= 0),

    CONSTRAINT chk_listings_bedrooms
        CHECK (bedrooms IS NULL OR bedrooms >= 0),

    CONSTRAINT chk_listings_bathrooms
        CHECK (bathrooms IS NULL OR bathrooms >= 0),

    CONSTRAINT chk_listings_sqft
        CHECK (sqft IS NULL OR sqft >= 0),

    CONSTRAINT chk_listings_status
        CHECK (status IN ('active', 'pending', 'sold')),

    CONSTRAINT chk_listings_latitude
        CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),

    CONSTRAINT chk_listings_longitude
        CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180)
);

ALTER TABLE public.listings OWNER TO j;
```

## A.3 Automatic Update Timestamp

Create a trigger function to automatically update `updated_at` whenever a listing is modified.

                                               ```sql
                                               CREATE OR REPLACE FUNCTION update_updated_at()
                                               RETURNS TRIGGER AS $$
                                               BEGIN
                                                   NEW.updated_at = CURRENT_TIMESTAMP;
                                                   RETURN NEW;
                                               END;
                                               $$ LANGUAGE plpgsql;

                                               CREATE TRIGGER trg_listings_updated_at
                                               BEFORE UPDATE ON public.listings
                                               FOR EACH ROW
                                               EXECUTE FUNCTION update_updated_at();
                                               ```

                                               ## A.4 Sample Data Import

                                               Import the 64 sample listing records using PostgreSQL's `COPY` command.

The following column list intentionally excludes `description_search`, because PostgreSQL automatically generates that column.

```sql
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('1001', 'MLS_A', '3128 SW Example Street', 'Federal Way', 'WA', '98023', 625000.00, 4, 2.5, 2240, 47.2912, -122.3612, '2026-11-29', 'sold', 'Updated craftsman home with remodeled kitchen, open living area, fenced yard, and two-car garage.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('1001B', 'MLS_B', '3128 Southwest Example Street', 'Federal Way', 'WA', '98023', 629000.00, 4, 2.5, 2240, 47.2912, -122.3612, '2026-11-27', 'active', 'Bright craftsman with renovated kitchen, fenced backyard, and easy access to parks and commuter routes.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('1002', 'MLS_A', '1817 N Junett Street', 'Tacoma', 'WA', '98406', 549000.00, 3, 2, 1760, 47.2581, -122.4868, '2026-12-02', 'active', 'Charming North Tacoma home with hardwood floors, updated bathrooms, and a sunny deck.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('1003', 'MLS_A', '7421 26th Avenue NW', 'Seattle', 'WA', '98117', 899000.00, 3, 2.5, 1980, 47.6821, -122.3895, '2026-11-24', 'active', 'Move-in ready Ballard home with modern finishes, efficient layout, and a private garden.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('2001', 'MLS_B', '904 S 3rd Street', 'Renton', 'WA', '98055', 485000.00, 3, 1.75, 1640, 47.4659, -122.2071, '2026-12-04', 'active', 'Well-maintained home with a renovated kitchen, large deck, and convenient transit access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('2002', 'MLS_B', '1520 S 12th Street', 'Tacoma', 'WA', '98405', 415000.00, 2, 1, 1210, 47.2508, -122.4593, '2026-11-18', 'active', 'Classic bungalow with original character, updated electrical, and a detached garage.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('1004', 'MLS_A', '2806 SW 312th Place', 'Federal Way', 'WA', '98023', 715000.00, 5, 3, 2860, 47.327, -122.365, '2026-12-01', 'active', 'Spacious five-bedroom home with bonus room, renovated kitchen, and covered outdoor patio.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('3001', 'MLS_C', '410 Cedar Avenue', 'Auburn', 'WA', '98002', 399000.00, 3, 1.5, 1380, 47.3043, -122.2285, '2026-11-15', 'active', 'Affordable rambler with a large lot, fresh paint, and room for gardening.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('3002', 'MLS_C', '1208 Lake Washington Boulevard', 'Renton', 'WA', '98056', 1095000.00, 4, 3.5, 3120, 47.5001, -122.1902, '2026-12-05', 'active', 'Lake-view property with open-concept living, chef kitchen, and spacious primary suite.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('1005', 'MLS_A', '67 W Main Street', 'Auburn', 'WA', '98001', 565000.00, 4, 2.75, 2100, 47.3073, -122.2364, '2026-10-30', 'sold', 'Updated two-story home close to downtown, schools, and neighborhood shopping.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('2003', 'MLS_B', '2214 NE 12th Street', 'Renton', 'WA', '98056', 675000.00, 4, 2.5, 2350, 47.5057, -122.1787, '2026-11-09', 'active', 'Quiet residential setting with a remodeled primary bath, fireplace, and fenced yard.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('4001', 'MLS_D', '905 Market Street', 'Kirkland', 'WA', '98033', 1250000.00, 3, 2.5, 2050, 47.6769, -122.206, '2026-12-03', 'active', 'Contemporary home near waterfront parks with premium appliances and a rooftop deck.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('4002', 'MLS_D', '7810 S 120th Street', 'Seattle', 'WA', '98178', 520000.00, 4, 2, 1875, 47.496, -122.239, '2026-11-21', 'sold', 'Well-cared-for home with renovated kitchen, large backyard, and easy freeway access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('4003', 'MLS_D', '1515 S 3rd Avenue', 'Sequim', 'WA', '98382', 610000.00, 3, 2, 1920, 48.078, -123.101, '2026-11-12', 'active', 'One-level home with mountain views, open floor plan, and a landscaped garden.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('A1', 'MLS_A', '123 Main St, Apt 4B', 'Springfield', 'VA', '22150', 450000.00, 2, 1.5, 980, 38.7893, -77.1873, '2026-08-29', 'active', 'Bright top-floor condo near shops and transit. Pet friendly.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('B7', 'MLS_B', '123 Main Street, Unit 4B', 'Springfield', 'VA', '22150', 452000.00, 2, 1.5, 980, 38.7893, -77.1873, '2026-08-27', 'active', 'Top floor condo, walk to shopping. Pets allowed.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('A2', 'MLS_A', '456 Oak Ave', 'Springfield', 'VA', '22150', 525000.00, 3, 2, 1450, 38.7791, -77.1901, '2026-09-02', 'active', 'Updated kitchen, fenced yard, close to schools.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('B8', 'MLS_B', '456 Oak Avenue', 'Springfield', 'VA', '22151', 527500.00, 3, 2, 1450, 38.7791, -77.1901, '2026-08-30', 'sold', 'Renovated kitchen, fenced backyard, near schools.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('A3', 'MLS_A', '789 Pine Rd', 'Fairfax', 'VA', '22030', 399000.00, 2, 1, 850, 38.8462, -77.3064, '2026-09-01', 'active', 'Cozy starter home, no pets.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('B9', 'MLS_B', '789 Pine Rd', 'Fairfax', 'VA', '22030', 399500.00, 2, 1, 850, 38.8462, -77.3064, '2026-08-25', 'active', 'Cozy starter home, pets not permitted.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('A4', 'MLS_A', '22 Birch Ln', 'Reston', 'VA', '20190', 610000.00, 4, 3, 2100, 38.9586, -77.357, '2026-09-03', 'sold', 'Spacious family home near Reston Town Center. Pets welcome.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('B10', 'MLS_B', '100 Maple Dr', 'Reston', 'VA', '20190', 585000.00, 3, 2.5, 1900, 38.9601, -77.3499, '2026-08-20', 'active', 'Townhome with 2-car garage, community pool.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('A5', 'MLS_A', '55 Elm Ct', 'Vienna', 'VA', '22180', 470000.00, 3, 2, 1300, 38.9012, -77.2653, '2026-09-04', 'active', 'Quiet cul-de-sac, walkable to Metro. No pets.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('B11', 'MLS_B', '55 Elm Court', 'Vienna', 'VA', '22180', 465000.00, 3, 2, 1300, 38.9012, -77.2653, '2026-08-15', 'sold', 'Peaceful street, close to Metro. Pet restrictions apply.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('A6', 'MLS_A', '300 Cedar Blvd', 'Manassas', 'VA', '20110', 415000.00, 3, 2, 1600, 38.7509, -77.4753, '2026-08-10', 'active', 'Split-level home, large driveway, pets allowed.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('A7', 'MLS_A', '42 Willow Way', 'Chantilly', 'VA', '20151', 540000.00, 4, 2.5, 1950, 38.8909, -77.4316, '2026-07-28', 'pending', 'Corner lot, recently painted, no pets due to HOA.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S1', 'MLS_A', '100 Lakeview Drive', 'Alexandria', 'VA', '22100', 360000.00, 2, 1, 900, 38.6, -77.5, '2026-08-01', 'active', 'Sample lakeview home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S2', 'MLS_B', '117 Cedar Road', 'Arlington', 'VA', '22101', 373750.00, 3, 1.5, 931, 38.612, -77.487, '2026-08-02', 'pending', 'Sample cedar home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S3', 'MLS_C', '134 Meadow Drive', 'Herndon', 'VA', '22102', 387500.00, 4, 2, 962, 38.624, -77.474, '2026-08-03', 'sold', 'Sample meadow home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S4', 'MLS_D', '151 Park Road', 'Leesburg', 'VA', '22103', 401250.00, 5, 2.5, 993, 38.636, -77.461, '2026-08-04', 'active', 'Sample park home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S5', 'MLS_A', '168 Sunrise Drive', 'Woodbridge', 'VA', '22104', 415000.00, 2, 1, 1024, 38.648, -77.448, '2026-08-05', 'pending', 'Sample sunrise home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S6', 'MLS_B', '185 Forest Road', 'Falls Church', 'VA', '22105', 428750.00, 3, 1.5, 1055, 38.66, -77.435, '2026-08-06', 'sold', 'Sample forest home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S7', 'MLS_C', '202 Hilltop Drive', 'Alexandria', 'VA', '22106', 442500.00, 4, 2, 1086, 38.672, -77.422, '2026-08-07', 'active', 'Sample hilltop home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S8', 'MLS_D', '219 Lakeview Road', 'Arlington', 'VA', '22107', 456250.00, 5, 2.5, 1117, 38.684, -77.409, '2026-08-08', 'pending', 'Sample lakeview home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S9', 'MLS_A', '236 Cedar Drive', 'Herndon', 'VA', '22108', 470000.00, 2, 1, 1148, 38.696, -77.396, '2026-08-09', 'sold', 'Sample cedar home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S10', 'MLS_B', '253 Meadow Road', 'Leesburg', 'VA', '22109', 483750.00, 3, 1.5, 1179, 38.708, -77.383, '2026-08-10', 'active', 'Sample meadow home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S11', 'MLS_C', '270 Park Drive', 'Woodbridge', 'VA', '22110', 497500.00, 4, 2, 1210, 38.72, -77.37, '2026-08-11', 'pending', 'Sample park home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S12', 'MLS_D', '287 Sunrise Road', 'Falls Church', 'VA', '22111', 511250.00, 5, 2.5, 1241, 38.732, -77.357, '2026-08-12', 'sold', 'Sample sunrise home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S13', 'MLS_A', '304 Forest Drive', 'Alexandria', 'VA', '22112', 525000.00, 2, 1, 1272, 38.744, -77.344, '2026-08-13', 'active', 'Sample forest home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S14', 'MLS_B', '321 Hilltop Road', 'Arlington', 'VA', '22113', 538750.00, 3, 1.5, 1303, 38.756, -77.331, '2026-08-14', 'pending', 'Sample hilltop home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S15', 'MLS_C', '338 Lakeview Drive', 'Herndon', 'VA', '22114', 552500.00, 4, 2, 1334, 38.768, -77.318, '2026-08-15', 'sold', 'Sample lakeview home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S16', 'MLS_D', '355 Cedar Road', 'Leesburg', 'VA', '22115', 566250.00, 5, 2.5, 1365, 38.78, -77.305, '2026-08-16', 'active', 'Sample cedar home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S17', 'MLS_A', '372 Meadow Drive', 'Woodbridge', 'VA', '22116', 580000.00, 2, 1, 1396, 38.792, -77.292, '2026-08-17', 'pending', 'Sample meadow home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S18', 'MLS_B', '389 Park Road', 'Falls Church', 'VA', '22117', 593750.00, 3, 1.5, 1427, 38.804, -77.292, '2026-08-18', 'sold', 'Sample park home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S19', 'MLS_C', '406 Sunrise Drive', 'Alexandria', 'VA', '22118', 607500.00, 4, 2, 1458, 38.816, -77.292, '2026-08-19', 'active', 'Sample sunrise home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S20', 'MLS_D', '423 Forest Road', 'Arlington', 'VA', '22119', 621250.00, 5, 2.5, 1489, 38.828, -77.292, '2026-08-20', 'pending', 'Sample forest home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S21', 'MLS_A', '440 Hilltop Drive', 'Herndon', 'VA', '22120', 635000.00, 2, 1, 1520, 38.6, -77.5, '2026-08-21', 'sold', 'Sample hilltop home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S22', 'MLS_B', '457 Lakeview Road', 'Leesburg', 'VA', '22121', 648750.00, 3, 1.5, 1551, 38.612, -77.487, '2026-08-22', 'active', 'Sample lakeview home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S23', 'MLS_C', '474 Cedar Drive', 'Woodbridge', 'VA', '22122', 662500.00, 4, 2, 1582, 38.624, -77.474, '2026-08-23', 'pending', 'Sample cedar home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S24', 'MLS_D', '491 Meadow Road', 'Falls Church', 'VA', '22123', 676250.00, 5, 2.5, 1613, 38.636, -77.461, '2026-08-24', 'sold', 'Sample meadow home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S25', 'MLS_A', '508 Park Drive', 'Alexandria', 'VA', '22124', 690000.00, 2, 1, 1644, 38.648, -77.448, '2026-08-25', 'active', 'Sample park home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S26', 'MLS_B', '525 Sunrise Road', 'Arlington', 'VA', '22125', 703750.00, 3, 1.5, 1675, 38.66, -77.435, '2026-08-26', 'pending', 'Sample sunrise home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S27', 'MLS_C', '542 Forest Drive', 'Herndon', 'VA', '22126', 717500.00, 4, 2, 1706, 38.672, -77.422, '2026-08-27', 'sold', 'Sample forest home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S28', 'MLS_D', '559 Hilltop Road', 'Leesburg', 'VA', '22127', 731250.00, 5, 2.5, 1737, 38.684, -77.409, '2026-08-28', 'active', 'Sample hilltop home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S29', 'MLS_A', '576 Lakeview Drive', 'Woodbridge', 'VA', '22128', 745000.00, 2, 1, 1768, 38.696, -77.396, '2026-08-29', 'pending', 'Sample lakeview home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S30', 'MLS_B', '593 Cedar Road', 'Falls Church', 'VA', '22129', 758750.00, 3, 1.5, 1799, 38.708, -77.383, '2026-08-30', 'sold', 'Sample cedar home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S31', 'MLS_C', '610 Meadow Drive', 'Alexandria', 'VA', '22130', 772500.00, 4, 2, 1830, 38.72, -77.37, '2026-08-31', 'active', 'Sample meadow home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S32', 'MLS_D', '627 Park Road', 'Arlington', 'VA', '22131', 786250.00, 5, 2.5, 1861, 38.732, -77.357, '2026-09-01', 'pending', 'Sample park home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S33', 'MLS_A', '644 Sunrise Drive', 'Herndon', 'VA', '22132', 800000.00, 2, 1, 1892, 38.744, -77.344, '2026-09-02', 'sold', 'Sample sunrise home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S34', 'MLS_B', '661 Forest Road', 'Leesburg', 'VA', '22133', 813750.00, 3, 1.5, 1923, 38.756, -77.331, '2026-09-03', 'active', 'Sample forest home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S35', 'MLS_C', '678 Hilltop Drive', 'Woodbridge', 'VA', '22134', 827500.00, 4, 2, 1954, 38.768, -77.318, '2026-09-04', 'pending', 'Sample hilltop home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S36', 'MLS_D', '695 Lakeview Road', 'Falls Church', 'VA', '22135', 841250.00, 5, 2.5, 1985, 38.78, -77.305, '2026-09-05', 'sold', 'Sample lakeview home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S37', 'MLS_A', '712 Cedar Drive', 'Alexandria', 'VA', '22136', 855000.00, 2, 1, 2016, 38.792, -77.292, '2026-09-06', 'active', 'Sample cedar home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
INSERT INTO public.listings (id, source, address, city, state, zip, price, bedrooms, bathrooms, sqft, latitude, longitude, listed_date, status, description, created_at, updated_at) VALUES ('S38', 'MLS_B', '729 Meadow Road', 'Arlington', 'VA', '22137', 868750.00, 3, 1.5, 2047, 38.804, -77.292, '2026-09-07', 'pending', 'Sample meadow home with updated interior, outdoor space, and convenient local access.', '2026-12-09 14:25:38.329006-08', '2026-12-09 14:25:38.329006-08');
```

**Sample data:** Insert the complete 64-row dataset here, retaining the original tab-separated values.

Terminate the data block with:

```text
\.
```

## A.5 Database Indexes

Create indexes to support common listing search and filtering operations.

```sql
-- Filter listings by minimum bedroom count.
CREATE INDEX idx_listings_bedrooms
    ON public.listings USING BTREE (bedrooms);

-- Filter listings by city and status.
CREATE INDEX idx_listings_city_status
    ON public.listings USING BTREE (city, status);

-- Support full-text description searches.
CREATE INDEX idx_listings_description_search
    ON public.listings USING GIN (description_search);

-- Support sorting and filtering by listing date.
CREATE INDEX idx_listings_listed_date
    ON public.listings USING BTREE (listed_date);

-- Filter listings by price range.
CREATE INDEX idx_listings_price
    ON public.listings USING BTREE (price);
```

## A.6 Database Verification

Verify the database connection:

```sql
SELECT current_database();
```

Verify the number of imported records:

```sql
SELECT COUNT(*) AS total_listings
FROM public.listings;
```

Verify the table structure:

```sql
SELECT column_name, data_type, is_nullable
FROM information_schema.columns
WHERE table_schema = 'public'
  AND table_name = 'listings'
ORDER BY ordinal_position;
```

Verify the indexes:

```sql
SELECT indexname, indexdef
FROM pg_indexes
WHERE schemaname = 'public'
  AND tablename = 'listings'
ORDER BY indexname;
```
