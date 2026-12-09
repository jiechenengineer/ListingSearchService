package com.example.mlssearch.service;

import com.example.mlssearch.api.InvalidSearchException;
import com.example.mlssearch.api.ListingSearchResult;
import com.example.mlssearch.api.PageResponse;
import com.example.mlssearch.domain.MlsListing;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class ListingSearchService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final double RECENCY_DECAY_DAYS = 90.0;
    private static final double BUDGET_WEIGHT = 0.65;
    private static final double RECENCY_WEIGHT = 0.35;

    private final ListingCatalog catalog;
    private final Clock clock;

    // Spring injects both dependencies. Clock is provided by TimeConfiguration.
    @Autowired
    public ListingSearchService(ListingCatalog catalog, Clock clock) {
        this.catalog = Objects.requireNonNull(catalog);
        this.clock = Objects.requireNonNull(clock);
    }

    public PageResponse<ListingSearchResult> search(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer minBedrooms,
            String city,
            String keyword,
            BigDecimal targetBudget,
            Integer page,
            Integer pageSize
    ) {
        validate(minPrice, maxPrice, minBedrooms, city, keyword, targetBudget, page, pageSize);

        String normalizedCity = normalize(city);
        String normalizedKeyword = normalize(keyword);
        LocalDate today = LocalDate.now(clock);

        List<ListingSearchResult> ranked = catalog.findAll().stream()
                .filter(listing -> minPrice == null || listing.price().compareTo(minPrice) >= 0)
                .filter(listing -> maxPrice == null || listing.price().compareTo(maxPrice) <= 0)
                .filter(listing -> minBedrooms == null || listing.bedrooms() >= minBedrooms)
                .filter(listing -> normalizedCity == null
                        || listing.city().toLowerCase(Locale.ROOT).equals(normalizedCity.toLowerCase(Locale.ROOT)))
                // The keyword is deliberately matched against description only.
                .filter(listing -> normalizedKeyword == null
                        || listing.description().toLowerCase(Locale.ROOT)
                        .contains(normalizedKeyword.toLowerCase(Locale.ROOT)))
                .map(listing -> score(listing, targetBudget, today))
                .sorted(Comparator.comparingDouble(ListingSearchResult::relevanceScore).reversed()
                        .thenComparing(result -> result.listing().listedDate(), Comparator.reverseOrder())
                        .thenComparing(result -> result.listing().source())
                        .thenComparing(result -> result.listing().id()))
                .toList();

        long totalElements = ranked.size();
        long offset = (long) page * pageSize;
        int fromIndex = (int) Math.min(offset, totalElements);
        int toIndex = (int) Math.min(offset + pageSize, totalElements);
        List<ListingSearchResult> currentPage = ranked.subList(fromIndex, toIndex);
        int totalPages = totalElements == 0 ? 0 : (int) ((totalElements + pageSize - 1) / pageSize);

        return new PageResponse<>(currentPage, page, pageSize, totalElements, totalPages,
                page > 0 && totalPages > 0, (long) page + 1 < totalPages);
    }

    private ListingSearchResult score(MlsListing listing, BigDecimal targetBudget, LocalDate today) {
        long ageDays = Math.max(0, ChronoUnit.DAYS.between(listing.listedDate(), today));
        double recencyScore = 100.0 * Math.exp(-ageDays / RECENCY_DECAY_DAYS);
        Double budgetFitScore = null;
        double relevanceScore = recencyScore;

        if (targetBudget != null) {
            double relativeDeviation = listing.price().subtract(targetBudget).abs().doubleValue()
                    / targetBudget.doubleValue();
            budgetFitScore = round2(100.0 * Math.max(0.0, 1.0 - relativeDeviation));
            relevanceScore = BUDGET_WEIGHT * budgetFitScore + RECENCY_WEIGHT * recencyScore;
        }

        return new ListingSearchResult(listing, round2(relevanceScore), budgetFitScore,
                round2(recencyScore));
    }

    private void validate(
            BigDecimal minPrice, BigDecimal maxPrice, Integer minBedrooms,
            String city, String keyword, BigDecimal targetBudget, Integer page, Integer pageSize
    ) {
        if (minPrice != null && minPrice.signum() < 0) {
            throw new InvalidSearchException("minPrice must be zero or greater.");
        }
        if (maxPrice != null && maxPrice.signum() < 0) {
            throw new InvalidSearchException("maxPrice must be zero or greater.");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new InvalidSearchException("minPrice must be less than or equal to maxPrice.");
        }
        if (minBedrooms != null && minBedrooms < 0) {
            throw new InvalidSearchException("minBedrooms must be zero or greater.");
        }
        if (city != null && city.length() > 100) {
            throw new InvalidSearchException("city must be 100 characters or fewer.");
        }
        if (targetBudget != null && targetBudget.signum() <= 0) {
            throw new InvalidSearchException("targetBudget must be greater than zero.");
        }
        if (keyword != null && keyword.length() > 200) {
            throw new InvalidSearchException("keyword must be 200 characters or fewer.");
        }
        if (page == null || page < 0) {
            throw new InvalidSearchException("page must be zero or greater (zero-based). ");
        }
        if (pageSize == null || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new InvalidSearchException("pageSize must be between 1 and " + MAX_PAGE_SIZE + ".");
        }
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
