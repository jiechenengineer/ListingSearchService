package com.example.mlssearch.repository.jpa;

import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.repository.PagedListingCatalog;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * PostgreSQL-backed catalog adapter. Search filters, relevance ordering, and
 * page slicing run in native SQL; the service adds score details to page rows.
 */
@Repository
public class PostgresListingCatalog implements PagedListingCatalog {
    private final SpringDataListingRepository listings;
    private final EntityManager entityManager;

    public PostgresListingCatalog(SpringDataListingRepository listings, EntityManager entityManager) {
        this.listings = listings;
        this.entityManager = entityManager;
    }

    @Override
    public List<MlsListing> findAll() {
        return listings.findAll().stream().map(ListingEntity::toListing).toList();
    }

    @Override
    public Optional<MlsListing> findBySourceAndId(String source, String id) {
        return listings.findBySourceIgnoreCaseAndId(source, id).map(ListingEntity::toListing);
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public CatalogPage findPage(BigDecimal minPrice, BigDecimal maxPrice, Integer minBedrooms,
                                String city, String keyword, BigDecimal targetBudget,
                                LocalDate today, int page, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        Map<String, Object> parameters = new HashMap<>();
        addCondition(where, parameters, minPrice, " AND price >= :minPrice", "minPrice");
        addCondition(where, parameters, maxPrice, " AND price <= :maxPrice", "maxPrice");
        addCondition(where, parameters, minBedrooms, " AND bedrooms >= :minBedrooms", "minBedrooms");
        addCondition(where, parameters, city, " AND LOWER(city) = :city", "city");
        addCondition(where, parameters, keyword, " AND LOWER(description) LIKE :keyword", "keyword");
        if (city != null) parameters.put("city", city.toLowerCase(java.util.Locale.ROOT));
        if (keyword != null) parameters.put("keyword", "%" + keyword.toLowerCase(java.util.Locale.ROOT) + "%");

        String recency = "CASE WHEN listed_date IS NULL THEN 0.0 ELSE "
                + "100.0 * EXP(-CAST(GREATEST(0, CAST(:today AS date) - listed_date) "
                + "AS double precision) / 90.0) END";
        String relevance = recency;
        if (targetBudget != null) {
            String budgetFit = "(100.0 * GREATEST(0.0, 1.0 - "
                    + "ABS(CAST(price AS double precision) - :targetBudget) / :targetBudget))";
            relevance = "(0.65 * " + budgetFit + " + 0.35 * " + recency + ")";
        }

        String orderBy = " ORDER BY ROUND((" + relevance + ")::numeric, 2) DESC, "
                + "listed_date DESC NULLS LAST, source ASC, id ASC";
        Query dataQuery = entityManager.createNativeQuery(
                "SELECT * FROM listings" + where + orderBy + " LIMIT :limit OFFSET :offset",
                ListingEntity.class);
        Query countQuery = entityManager.createNativeQuery("SELECT COUNT(*) FROM listings" + where);
        bind(dataQuery, parameters);
        bind(countQuery, parameters);
        dataQuery.setParameter("today", today);
        if (targetBudget != null) dataQuery.setParameter("targetBudget", targetBudget.doubleValue());
        dataQuery.setParameter("limit", pageSize);
        dataQuery.setParameter("offset", (long) page * pageSize);

        List<MlsListing> result = ((List<ListingEntity>) dataQuery.getResultList())
                .stream().map(ListingEntity::toListing).toList();
        long total = ((Number) countQuery.getSingleResult()).longValue();
        return new CatalogPage(result, total);
    }

    private static void addCondition(StringBuilder where, Map<String, Object> parameters,
                                     Object value, String condition, String parameter) {
        if (value != null) {
            where.append(condition);
            parameters.put(parameter, value);
        }
    }

    private static void bind(Query query, Map<String, Object> parameters) {
        parameters.forEach(query::setParameter);
    }
}
