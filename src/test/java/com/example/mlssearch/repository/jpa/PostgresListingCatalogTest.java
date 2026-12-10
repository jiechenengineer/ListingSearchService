package com.example.mlssearch.repository.jpa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for native SQL filtering, ranking, counting, and pagination. */
class PostgresListingCatalogTest {
    private EntityManager entityManager;
    private Query dataQuery;
    private Query countQuery;
    private PostgresListingCatalog catalog;

    @BeforeEach
    void setUp() {
        entityManager = mock(EntityManager.class);
        dataQuery = mock(Query.class);
        countQuery = mock(Query.class);
        catalog = new PostgresListingCatalog(mock(SpringDataListingRepository.class), entityManager);

        when(entityManager.createNativeQuery(anyString(), eq(ListingEntity.class))).thenReturn(dataQuery);
        when(entityManager.createNativeQuery(anyString())).thenReturn(countQuery);
        when(dataQuery.getResultList()).thenReturn(List.of());
        when(countQuery.getSingleResult()).thenReturn(23L);
    }

    @Test
    void appliesAllFiltersRanksAndPagesInNativeSqlAndCountsMatches() {
        LocalDate today = LocalDate.of(2026, 12, 8);
        PostgresListingCatalog.CatalogPage result = catalog.findPage(
                new BigDecimal("300000"), new BigDecimal("800000"), 3,
                "Seattle", "deck", new BigDecimal("450000"), today, 2, 10);

        assertTrue(result.listings().isEmpty());
        assertEquals(23, result.totalElements());
        var sql = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.Mockito.verify(entityManager).createNativeQuery(sql.capture(), eq(ListingEntity.class));
        String dataSql = sql.getValue();
        assertTrue(dataSql.contains("price >= :minPrice"));
        assertTrue(dataSql.contains("price <= :maxPrice"));
        assertTrue(dataSql.contains("bedrooms >= :minBedrooms"));
        assertTrue(dataSql.contains("LOWER(city) = :city"));
        assertTrue(dataSql.contains("LOWER(description) LIKE :keyword"));
        assertTrue(dataSql.contains("ABS(CAST(price AS double precision) - :targetBudget)"));
        assertTrue(dataSql.contains("0.65 *"));
        assertTrue(dataSql.contains("0.35 *"));
        assertTrue(dataSql.contains("/ 90.0"));
        assertTrue(dataSql.contains("listed_date DESC NULLS LAST, source ASC, id ASC"));
        assertTrue(dataSql.endsWith("LIMIT :limit OFFSET :offset"));

        var countSql = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.Mockito.verify(entityManager).createNativeQuery(countSql.capture());
        assertTrue(countSql.getValue().startsWith("SELECT COUNT(*) FROM listings WHERE 1 = 1"));
        assertTrue(countSql.getValue().contains("LOWER(description) LIKE :keyword"));

        verify(dataQuery).setParameter("minPrice", new BigDecimal("300000"));
        verify(dataQuery).setParameter("maxPrice", new BigDecimal("800000"));
        verify(dataQuery).setParameter("minBedrooms", 3);
        verify(dataQuery).setParameter("city", "seattle");
        verify(dataQuery).setParameter("keyword", "%deck%");
        verify(dataQuery).setParameter("today", today);
        verify(dataQuery).setParameter("targetBudget", 450000.0);
        verify(dataQuery).setParameter("limit", 10);
        verify(dataQuery).setParameter("offset", 20L);
        verify(countQuery).setParameter("minPrice", new BigDecimal("300000"));
        verify(countQuery).setParameter("city", "seattle");
    }

    @Test
    void omitsInactiveFiltersAndBudgetScoringWhenNoCriteriaAreProvided() {
        catalog.findPage(null, null, null, null, null, null,
                LocalDate.of(2026, 12, 8), 0, 5);

        var sql = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.Mockito.verify(entityManager).createNativeQuery(sql.capture(), eq(ListingEntity.class));
        String dataSql = sql.getValue();
        assertTrue(dataSql.contains("ORDER BY ROUND((CASE WHEN listed_date IS NULL"));
        assertTrue(!dataSql.contains("targetBudget"));
        assertTrue(!dataSql.contains("price >="));
        assertTrue(dataSql.endsWith("LIMIT :limit OFFSET :offset"));
        verify(dataQuery).setParameter("limit", 5);
        verify(dataQuery).setParameter("offset", 0L);
    }
}
