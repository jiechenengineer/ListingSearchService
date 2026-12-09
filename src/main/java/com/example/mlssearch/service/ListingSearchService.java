package com.example.mlssearch.service;

import com.example.mlssearch.api.ListingSearchResult;
import com.example.mlssearch.api.PageResponse;
import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.repository.ListingCatalog;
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

/**
 * Applies validated filters, relevance ranking, and in-memory pagination to listing searches.
 */
@Service
public class ListingSearchService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_CITY_LENGTH = 100;
    private static final int MAX_KEYWORD_LENGTH = 200;
    private static final int MAX_BEDROOMS = 100;
    private static final BigDecimal MAX_PRICE_VALUE = new BigDecimal("999999999999999");
    private static final double RECENCY_DECAY_DAYS = 90.0;
    private static final double BUDGET_WEIGHT = 0.65;
    private static final double RECENCY_WEIGHT = 0.35;

    private final ListingCatalog catalog;
    private final Clock clock;

    // Spring injects both dependencies. Clock is provided by TimeConfiguration.

    /**
     * Creates the search service with its catalog adapter and deterministic time source.
     */
    @Autowired
    public ListingSearchService(ListingCatalog catalog, Clock clock) {
        this.catalog = Objects.requireNonNull(catalog);
        this.clock = Objects.requireNonNull(clock);
    }

    /**
     * Searches property listings, calculates their relevance scores, sorts them,
     * and returns the requested page of ranked results.
     *
     * <p>Search filters:
     * <ul>
     *     <li>Minimum and maximum price are inclusive.</li>
     *     <li>Minimum bedrooms is inclusive.</li>
     *     <li>City matching is case-insensitive and exact.</li>
     *     <li>Keyword matching is case-insensitive and searches descriptions only.</li>
     * </ul>
     *
     * <p>Results are ranked using the following criteria, in order:
     * <ol>
     *     <li>Relevance score: descending.</li>
     *     <li>Listing date: newest first.</li>
     *     <li>Listing source: ascending.</li>
     *     <li>Listing ID: ascending.</li>
     * </ol>
     *
     * <p>All matching listings are ranked before pagination is applied.
     * This ensures that each page reflects the global ranking rather than
     * ranking only the listings within that page.
     *
     * <p>Pagination is zero-based: page 0 is the first page.
     *
     * @param minPrice     minimum listing price, inclusive; null means no minimum
     * @param maxPrice     maximum listing price, inclusive; null means no maximum
     * @param minBedrooms  minimum number of bedrooms; null means no minimum
     * @param city         city filter; null or blank means no city filter
     * @param keyword      description keyword; null or blank means no keyword filter
     * @param targetBudget target budget used when calculating relevance scores;
     *                     null means no budget preference
     * @param page         zero-based page index
     * @param pageSize     maximum number of results per page
     * @return paginated listing results, including pagination metadata
     */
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
        // Validate all search criteria and pagination parameters.
        validate(
                minPrice, maxPrice, minBedrooms, city, keyword,
                targetBudget, page, pageSize
        );

        // Normalize user-provided text filters.
        // normalize() should trim whitespace and return null for blank input.
        final String normalizedCity = normalize(city);

        final String normalizedKeyword = normalize(keyword) == null
                ? null
                : normalize(keyword).toLowerCase(Locale.ROOT);

        // Use a consistent date for all relevance calculations in this search.
        final LocalDate today = LocalDate.now(clock);

        // Define a deterministic ranking order.
        // Null dates and tie-breaker fields are placed last.
        final Comparator<ListingSearchResult> rankingOrder =
                Comparator.comparingDouble(
                                ListingSearchResult::relevanceScore
                        )
                        .reversed()
                        .thenComparing(
                                result -> result.listing().listedDate(),
                                Comparator.nullsLast(Comparator.reverseOrder())
                        )
                        .thenComparing(
                                result -> result.listing().source(),
                                Comparator.nullsLast(Comparator.naturalOrder())
                        )
                        .thenComparing(
                                result -> result.listing().id(),
                                Comparator.nullsLast(Comparator.naturalOrder())
                        );

        // Apply filters, calculate relevance scores, and globally rank results.
        List<ListingSearchResult> ranked = catalog.findAll().stream()
                // Price filters: both boundaries are inclusive.
                .filter(listing ->
                        minPrice == null
                                || listing.price().compareTo(minPrice) >= 0
                )
                .filter(listing ->
                        maxPrice == null
                                || listing.price().compareTo(maxPrice) <= 0
                )

                // Bedroom filter: include listings with at least the requested count.
                .filter(listing ->
                        minBedrooms == null
                                || listing.bedrooms() >= minBedrooms
                )

                // City filter: case-insensitive exact match.
                .filter(listing ->
                        normalizedCity == null
                                || (listing.city() != null
                                && listing.city().equalsIgnoreCase(normalizedCity))
                )

                // Keyword filter: deliberately searches the description only.
                .filter(listing ->
                        normalizedKeyword == null
                                || (listing.description() != null
                                && listing.description()
                                .toLowerCase(Locale.ROOT)
                                .contains(normalizedKeyword))
                )

                // Calculate relevance scores using the same reference date.
                .map(listing -> score(listing, targetBudget, today))

                // Sort all matching results before applying pagination.
                .sorted(rankingOrder)
                .toList();

        // Calculate pagination metadata.
        long totalElements = ranked.size();

        // Calculate the total number of pages (zero when there are no results).
        int totalPages = totalElements == 0
                ? 0
                : Math.toIntExact(1 + (totalElements - 1) / pageSize);

        // Calculate the starting position using zero-based pagination.
        // Use long to avoid integer overflow when multiplying page and pageSize.
        long offset = (long) page * pageSize;

        // Restrict the returned results to the requested page.
        // Both indexes are safe to cast because they cannot exceed List.size().
        int fromIndex = (int) Math.min(offset, totalElements);
        int toIndex = (int) Math.min(offset + pageSize, totalElements);

        // Return an independent, immutable copy of the requested page.
        List<ListingSearchResult> currentPage = List.copyOf(
                ranked.subList(fromIndex, toIndex)
        );

        // Determine whether additional pages are available.
        boolean hasPrevious = offset > 0 && totalElements > 0;
        boolean hasNext = toIndex < totalElements;

        // Return results together with pagination metadata.
        return new PageResponse<>(
                currentPage,
                page,
                pageSize,
                totalElements,
                totalPages,
                hasPrevious,
                hasNext
        );
    }

    /**
     * Calculates the relevance score of an MLS listing based on its price
     * proximity to the user's target budget and the recency of the listing.
     *
     * <h3>Scoring strategy</h3>
     * The algorithm combines two independent scoring dimensions:
     * <ol>
     *   <li>
     *     <b>Budget Fit Score (0-100):</b>
     *     Measures how close the listing price is to the user's target budget.
     *     A listing priced exactly at the target budget receives 100 points.
     *     The score decreases linearly as the relative price deviation increases,
     *     reaching 0 when the deviation is 100% or greater.
     *     <pre>
     *     relativeDeviation = abs(listingPrice - targetBudget) / targetBudget
     *     budgetFitScore = max(0, 100 * (1 - relativeDeviation))
     *     </pre>
     *     The absolute difference treats listings above and below the target
     *     budget symmetrically. For example, with a $1,000,000 target budget,
     *     both a $900,000 listing and a $1,100,000 listing receive 90 points.
     *   </li>
     *
     *   <li>
     *     <b>Recency Score (0-100):</b>
     *     Measures how recently the property was listed. Newer listings receive
     *     higher scores, while older listings gradually lose relevance.
     *     Exponential decay is used to model this behavior:
     *     <pre>
     *     ageDays = max(0, daysBetween(listedDate, today))
     *     recencyScore = 100 * exp(-ageDays / RECENCY_DECAY_DAYS)
     *     </pre>
     *     RECENCY_DECAY_DAYS controls how quickly the score decreases.
     *     It is the number of days required for the recency score to fall
     *     to approximately 36.8% of its initial value.
     * <p>
     *     For example, with RECENCY_DECAY_DAYS = 90:
     *     <ul>
     *       <li>0 days old: 100.00</li>
     *       <li>7 days old: 92.52</li>
     *       <li>30 days old: 71.65</li>
     *       <li>90 days old: 36.79</li>
     *     </ul>
     *     Math.max(0, ageDays) prevents future-dated listings from receiving
     *     a recency score greater than 100.
     *   </li>
     * </ol>
     *
     * <h3>Final relevance score</h3>
     * When a target budget is provided, the two scores are combined using a weighted average:
     *
     * <pre>
     * relevanceScore = BUDGET_WEIGHT * budgetFitScore + RECENCY_WEIGHT * recencyScore
     * </pre>
     * <p>
     * The current configuration uses:
     * <ul>
     *   <li>BUDGET_WEIGHT = 0.65 (65%): Prioritizes price suitability.</li>
     *   <li>RECENCY_WEIGHT = 0.35 (35%): Rewards recently listed properties.</li>
     * </ul>
     * <p>
     * Both weights should sum to 1.0 to keep the final score within 0-100.
     * <p>
     * Example:
     * <pre>
     * Target budget: $1,000,000
     * Listing price: $950,000
     * Listing age:   7 days
     * Decay period:  90 days
     *
     * Budget fit score: 100 * (1 - abs(950000 - 1000000) / 1000000) = 95.00
     *
     * Recency score: 100 * exp(-7 / 90) = 92.52
     *
     * Final relevance score: 0.65 * 95.00 + 0.35 * 92.52 = 94.13
     * </pre>
     * <p>
     * When targetBudget is null, budget scoring is skipped and the recency
     * score alone determines the relevance score. In this case,
     * budgetFitScore is returned as null.
     *
     * <h3>Design considerations</h3>
     * <ul>
     *   <li>
     *     Budget fit is symmetric: listings above and below the target budget
     *     receive the same score for the same percentage deviation.
     *   </li>
     *   <li>
     *     Target budget is a pricing preference, not a hard maximum price.
     *     Hard price limits should be enforced by search filters separately.
     *   </li>
     *   <li>
     *     Scoring is deterministic for the same listing, target budget, and date.
     *   </li>
     *   <li>
     *     Scores are rounded to two decimal places for consistent API responses.
     *   </li>
     *   <li>
     *     Filtering and scoring should happen before pagination so that
     *     each page contains listings in globally correct relevance order.
     *   </li>
     * </ul>
     *
     * <h3>Input assumptions</h3>
     * <ul>
     *   <li>listing, listing.price(), and listing.listedDate() must not be null.</li>
     *   <li>targetBudget, when provided, must be greater than zero.</li>
     *   <li>RECENCY_DECAY_DAYS must be greater than zero.</li>
     *   <li>BUDGET_WEIGHT and RECENCY_WEIGHT must be non-negative and sum to 1.0.</li>
     * </ul>
     *
     * @param listing      MLS listing to evaluate
     * @param targetBudget user's preferred purchase budget; null disables
     *                     budget-based scoring
     * @param today        reference date used to calculate listing age
     * @return ListingSearchResult containing the original listing, final
     * relevance score, optional budget fit score, and recency score
     * @throws IllegalArgumentException if the target budget is zero or negative,
     *                                  or if the scoring configuration is invalid
     */
    private ListingSearchResult score(MlsListing listing, BigDecimal targetBudget, LocalDate today) {
        long ageDays = Math.max(0, ChronoUnit.DAYS.between(listing.listedDate(), today));
        double recencyScore = 100.0 * Math.exp(-ageDays / RECENCY_DECAY_DAYS);
        Double budgetFitScore = null;
        double relevanceScore = recencyScore;

        if (targetBudget != null) {
            if (targetBudget.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("targetBudget must be greater than zero");
            }
            double relativeDeviation = listing.price().subtract(targetBudget).abs().doubleValue()
                    / targetBudget.doubleValue();
            budgetFitScore = round2(100.0 * Math.max(0.0, 1.0 - relativeDeviation));
            relevanceScore = BUDGET_WEIGHT * budgetFitScore + RECENCY_WEIGHT * recencyScore;
        }

        return new ListingSearchResult(listing, round2(relevanceScore), budgetFitScore,
                round2(recencyScore));
    }

    /**
     * Rejects unsupported filter values before any catalog work is performed.
     */
    private void validate(
            BigDecimal minPrice, BigDecimal maxPrice, Integer minBedrooms,
            String city, String keyword, BigDecimal targetBudget, Integer page, Integer pageSize
    ) {
        // Price range
        if (minPrice != null && minPrice.signum() < 0) {
            throw new InvalidSearchException(
                    "minPrice must be zero or greater.");
        }

        if (maxPrice != null && maxPrice.signum() < 0) {
            throw new InvalidSearchException(
                    "maxPrice must be zero or greater.");
        }

        if (minPrice != null && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0) {
            throw new InvalidSearchException(
                    "minPrice must be less than or equal to maxPrice.");
        }

        // Prevent unreasonably large price values
        if (minPrice != null && minPrice.compareTo(MAX_PRICE_VALUE) > 0) {
            throw new InvalidSearchException("minPrice is too large.");
        }

        if (maxPrice != null && maxPrice.compareTo(MAX_PRICE_VALUE) > 0) {
            throw new InvalidSearchException("maxPrice is too large.");
        }

        // Bedrooms
        if (minBedrooms != null
                && (minBedrooms < 0 || minBedrooms > MAX_BEDROOMS)) {
            throw new InvalidSearchException(
                    "minBedrooms must be between 0 and " + MAX_BEDROOMS + ".");
        }

        // City
        if (city != null) {
            city = city.trim();

            if (city.isEmpty()) {
                throw new InvalidSearchException(
                        "city must not be blank.");
            }

            if (city.length() > MAX_CITY_LENGTH) {
                throw new InvalidSearchException(
                        "city must be " + MAX_CITY_LENGTH + " characters or fewer.");
            }
        }

        // Keyword
        if (keyword != null) {
            keyword = keyword.trim();

            if (keyword.isEmpty()) {
                throw new InvalidSearchException(
                        "keyword must not be blank.");
            }

            if (keyword.length() > MAX_KEYWORD_LENGTH) {
                throw new InvalidSearchException(
                        "keyword must be " + MAX_KEYWORD_LENGTH + " characters or fewer.");
            }
        }

        // Target budget
        if (targetBudget != null) {
            if (targetBudget.signum() <= 0) {
                throw new InvalidSearchException(
                        "targetBudget must be greater than zero.");
            }

            if (targetBudget.compareTo(MAX_PRICE_VALUE) > 0) {
                throw new InvalidSearchException(
                        "targetBudget is too large.");
            }
        }

        // Pagination
        if (page == null || page < 0) {
            throw new InvalidSearchException(
                    "page must be zero or greater (zero-based).");
        }

        if (pageSize == null
                || pageSize < 1
                || pageSize > MAX_PAGE_SIZE) {
            throw new InvalidSearchException(
                    "pageSize must be between 1 and " + MAX_PAGE_SIZE + ".");
        }

        // Prevent integer overflow when calculating page offset
        if ((long) page * pageSize > Integer.MAX_VALUE) {
            throw new InvalidSearchException(
                    "Requested page is too large.");
        }
    }

    /**
     * Trims a text filter and maps null or whitespace-only values to no filter.
     */
    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /**
     * Rounds a score to two decimal places for a stable API display.
     */
    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
