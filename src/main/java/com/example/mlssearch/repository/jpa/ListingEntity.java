package com.example.mlssearch.repository.jpa;

import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.domain.Status;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/** JPA mapping for the existing PostgreSQL listings table. */
@Entity
@Table(name = "listings")
@IdClass(ListingEntityId.class)
public class ListingEntity {
    @Id
    @Column(name = "source", nullable = false)
    private String source;

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "address")
    private String address;
    @Column(name = "city")
    private String city;
    @Column(name = "state")
    private String state;
    @Column(name = "zip")
    private String zip;
    @Column(name = "price")
    private BigDecimal price;
    @Column(name = "bedrooms")
    private Integer bedrooms;
    @Column(name = "bathrooms")
    private Float bathrooms;
    @Column(name = "sqft")
    private Integer sqft;
    @Column(name = "latitude")
    private Float latitude;
    @Column(name = "longitude")
    private Float longitude;
    @Column(name = "listed_date")
    private LocalDate listedDate;
    @Column(name = "status")
    private String status;
    @Column(name = "description")
    private String description;

    protected ListingEntity() {
    }

    public MlsListing toListing() {
        return new MlsListing(id, source, address, city, state, zip, price,
                bedrooms, bathrooms, sqft, latitude, longitude, listedDate,
                status == null ? null : Status.fromValue(status), description);
    }
}
