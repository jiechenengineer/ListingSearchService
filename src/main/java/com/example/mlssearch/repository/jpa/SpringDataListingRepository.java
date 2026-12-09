package com.example.mlssearch.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataListingRepository extends JpaRepository<ListingEntity, ListingEntityId> {
    Optional<ListingEntity> findBySourceIgnoreCaseAndId(String source, String id);
}
