package com.example.mlssearch.service;

import com.example.mlssearch.api.ListingSearchResult;
import com.example.mlssearch.api.PageResponse;
import com.example.mlssearch.domain.MlsListing;
import com.example.mlssearch.repository.ListingCatalog;
import com.example.mlssearch.repository.PagedListingCatalog;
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
 * Applies validated filters, relevance ranking, and pagination
 * to MLS listing searches.
 */
@Service
public class ListingSearchService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_CITY_LENGTH = 100;
    private static final int MAX_KEYWORD_LENGTH = 200;
    private static final int MAX_BEDROOMS = 100;

    private static final BigDecimal MAX_PRICE_VALUE =
            new BigDecimal("999999999999999");

    private static final double RECENCY_DECAY_DAYS = 90.0;
    private static final double BUDGET_WEIGHT = 0.65;
    private static final double RECENCY_WEIGHT = 0.35;

    private final ListingCatalog catalog;
    private final Clock clock;

    /**
     * Immutable container for validated and normalized search parameters.
     */
    private record SearchCriteria(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer minBedrooms,
            String city,
            String keyword,
            BigDecimal targetBudget,
            int page,
            int pageSize
    ) {}

    /**
     * Creates the search service with its catalog adapter and time source.
     *
     * @param catalog listing catalog
     * @param clock   time source used for deterministic date calculations
     */
    @Autowired
    public ListingSearchService(ListingCatalog catalog, Clock clock) {
        this.catalog = Objects.requireNonNull(catalog);
        this.clock = Objects.requireNonNull(clock);
    }

    /**
     * Searches property listings, calculates their relevance scores,
     * sorts them, and returns the requested page of ranked results.
     *
     * <p>Search filters:
     * <ul>
     *     <li>Minimum and maximum prices are inclusive.</li>
     *     <li>Minimum bedrooms is inclusive.</li>
     *     <li>City matching is case-insensitive and exact.</li>
     *     <li>Keyword matching is case-insensitive and searches descriptions only.</li>
     *     <li>Null or blank city and keyword values disable their respective filters.</li>
     * </ul>
     *
     * <p>Results are ranked using the following criteria:
     * <ol>
     *     <li>Relevance score: descending.</li>
     *     <li>Listing date: newest first.</li>
     *     <li>Listing source: ascending.</li>
     *     <li>Listing ID: ascending.</li>
     * </ol>
     *
     * <p>All matching listings are ranked before pagination is applied.
     * Pagination is zero-based: page 0 is the first page.
     *
     * @param minPrice     minimum listing price, inclusive; null means no minimum
     * @param maxPrice     maximum listing price, inclusive; null means no maximum
     * @param minBedrooms  minimum number of bedrooms; null means no minimum
     * @param city         city filter; null or blank means no city filter
     * @param keyword      description keyword; null or blank means no keyword filter
     * @param targetBudget target budget for relevance scoring; null disables budget scoring
     * @param page         zero-based page index
     * @param pageSize     maximum number of results per page
     * @return paginated and ranked listing results with pagination metadata
     * @throws InvalidSearchException if any search parameter is invalid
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
        // Step 1: Validate and normalize all request inputs.
        // No catalog access or listing scoring occurs before this step succeeds.
        final SearchCriteria criteria = validateAndNormalize(
                minPrice,
                maxPrice,
                minBedrooms,
                city,
                keyword,
                targetBudget,
                page,
                pageSize
        );

        // Step 2: Use a consistent reference date for all listing scores.
        final LocalDate today = LocalDate.now(clock);

        // Step 3: Define deterministic ranking order.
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

        if (catalog instanceof PagedListingCatalog pagedCatalog) {
            PagedListingCatalog.CatalogPage catalogPage = pagedCatalog.findPage(
                    criteria.minPrice(), criteria.maxPrice(), criteria.minBedrooms(),
                    criteria.city(), criteria.keyword(), criteria.targetBudget(), today,
                    criteria.page(), criteria.pageSize());
            if (catalogPage == null || catalogPage.listings() == null
                    || catalogPage.listings().stream().anyMatch(Objects::isNull)) {
                throw new CatalogDataException("Listing catalog returned invalid data.");
            }
            List<ListingSearchResult> pageResults = catalogPage.listings().stream()
                    .map(listing -> score(listing, criteria.targetBudget(), today))
                    .toList();
            long totalElements = catalogPage.totalElements();
            int totalPages = totalElements == 0 ? 0
                    : Math.toIntExact(1 + (totalElements - 1) / criteria.pageSize());
            long offset = (long) criteria.page() * criteria.pageSize();
            return new PageResponse<>(pageResults, criteria.page(), criteria.pageSize(),
                    totalElements, totalPages, offset > 0 && totalElements > 0,
                    offset + pageResults.size() < totalElements);
        }

        // Step 4: Filter listings, calculate relevance scores,
        // and globally sort all matching results before pagination.
        List<MlsListing> listings = catalog.findAll();
        if (listings == null || listings.stream().anyMatch(Objects::isNull)) {
            throw new CatalogDataException(
                    "Listing catalog returned invalid data."
            );
        }
        List<ListingSearchResult> ranked = listings.stream()
                // Price filters: both boundaries are inclusive.
                .filter(listing ->
                        criteria.minPrice() == null || listing.price().compareTo(criteria.minPrice()) >= 0
                )
                .filter(listing ->
                        criteria.maxPrice() == null || listing.price().compareTo(criteria.maxPrice()) <= 0
                )
                // Bedroom filter: include listings with at least the requested count.
                .filter(listing ->
                        criteria.minBedrooms() == null || listing.bedrooms() >= criteria.minBedrooms()
                )
                // City filter: case-insensitive exact match.
                .filter(listing ->
                        criteria.city() == null
                                || (listing.city() != null && listing.city().equalsIgnoreCase(criteria.city()))
                )
                // Keyword filter: case-insensitive description matching.
                .filter(listing ->
                        criteria.keyword() == null
                                || (listing.description() != null
                                && listing.description()
                                .toLowerCase(Locale.ROOT)
                                .contains(criteria.keyword()))
                )
                // Calculate relevance scores using validated criteria.
                .map(listing -> score(listing, criteria.targetBudget(), today)
                )
                // Rank all matching listings before pagination.
                .sorted(rankingOrder)
                .toList();

        // Step 5: Calculate pagination metadata.
        long totalElements = ranked.size();

        // Total pages is zero when there are no matching listings.
        int totalPages = totalElements == 0
                ? 0
                : Math.toIntExact(1 + (totalElements - 1) / criteria.pageSize());

        // Calculate the zero-based starting position.
        // Use long to avoid integer overflow.
        long offset = (long) criteria.page() * criteria.pageSize();

        // Restrict the returned results to the requested page.
        int fromIndex = (int) Math.min(offset, totalElements);
        int toIndex = (int) Math.min(
                offset + criteria.pageSize(),
                totalElements
        );

        // Return an independent, immutable copy of the requested page.
        List<ListingSearchResult> currentPage = List.copyOf(
                ranked.subList(fromIndex, toIndex)
        );

        boolean hasPrevious = offset > 0 && totalElements > 0;
        boolean hasNext = toIndex < totalElements;

        // Step 6: Return results and pagination metadata.
        return new PageResponse<>(
                currentPage,
                criteria.page(),
                criteria.pageSize(),
                totalElements,
                totalPages,
                hasPrevious,
                hasNext
        );
    }

    /**
     * Validates all request inputs and normalizes text filters.
     *
     * <p>This method must complete successfully before accessing the catalog
     * or scoring individual listings.
     *
     * @return immutable search criteria containing validated parameters
     * @throws InvalidSearchException if any search parameter is invalid
     */
    private SearchCriteria validateAndNormalize(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer minBedrooms,
            String city,
            String keyword,
            BigDecimal targetBudget,
            Integer page,
            Integer pageSize
    ) {
        // IMPORTANT: Validate original inputs before normalization.
        validate(
                minPrice,
                maxPrice,
                minBedrooms,
                city,
                keyword,
                targetBudget,
                page,
                pageSize
        );

        // Normalize only after validation succeeds.
        final String normalizedCity = normalize(city);

        final String normalizedKeyword = normalize(keyword) == null
                ? null
                : normalize(keyword).toLowerCase(Locale.ROOT);

        return new SearchCriteria(
                minPrice,
                maxPrice,
                minBedrooms,
                normalizedCity,
                normalizedKeyword,
                targetBudget,
                page,
                pageSize
        );
    }

    /**
     * Calculates a listing's relevance score based on budget fit and recency.
     *
     * <p>Budget fit uses a symmetric linear penalty:
     * <pre>
     * relativeDeviation = abs(listingPrice - targetBudget) / targetBudget
     * budgetFitScore = max(0, 100 * (1 - relativeDeviation))
     * </pre>
     *
     * <p>Recency uses exponential decay:
     * <pre>
     * ageDays = max(0, daysBetween(listedDate, today))
     * recencyScore = 100 * exp(-ageDays / RECENCY_DECAY_DAYS)
     * </pre>
     *
     * <p>When a target budget is available, the final score is:
     * <pre>
     * relevanceScore = BUDGET_WEIGHT * budgetFitScore + RECENCY_WEIGHT * recencyScore
     * </pre>
     *
     * <p>When no target budget is provided, the recency score alone determines the final relevance score.
     *
     * <p>This method assumes request parameters have already been validated.
     * A missing listing date receives a recency score of zero.
     *
     * @param listing      MLS listing to score
     * @param targetBudget previously validated target budget; null disables budget scoring
     * @param today        reference date used to calculate listing age
     * @return listing result containing relevance, budget fit, and recency scores
     */
    private ListingSearchResult score(
            MlsListing listing,
            BigDecimal targetBudget,
            LocalDate today
    ) {
        // Calculate recency score.
        LocalDate listedDate = listing.listedDate();
        double recencyScore;
        if (listedDate == null) {
            recencyScore = 0.0;
        } else {
            long ageDays = Math.max(0, ChronoUnit.DAYS.between(listedDate, today));
            recencyScore = 100.0 * Math.exp(-ageDays / RECENCY_DECAY_DAYS);
        }

        Double budgetFitScore = null;
        double relevanceScore = recencyScore;
        // Calculate budget fit only when a target budget is provided.
        if (targetBudget != null) {
            double relativeDeviation = listing.price()
                    .subtract(targetBudget)
                    .abs()
                    .doubleValue()
                    / targetBudget.doubleValue();
            // Keep the unrounded score for the final weighted calculation.
            double rawBudgetFitScore = 100.0
                    * Math.max(0.0, 1.0 - relativeDeviation);
            budgetFitScore = round2(rawBudgetFitScore);
            // Combine budget fit and recency scores.
            relevanceScore = BUDGET_WEIGHT * rawBudgetFitScore + RECENCY_WEIGHT * recencyScore;
        }
        return new ListingSearchResult(
                listing,
                round2(relevanceScore),
                budgetFitScore,
                round2(recencyScore)
        );
    }

    /**
     * Validates user-provided search parameters.
     *
     * @throws InvalidSearchException if any parameter violates its constraints
     */
    private void validate(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Integer minBedrooms,
            String city,
            String keyword,
            BigDecimal targetBudget,
            Integer page,
            Integer pageSize
    ) {
        // Minimum price must be non-negative.
        if (minPrice != null && minPrice.signum() < 0) {
            throw new InvalidSearchException(
                    "minPrice must be zero or greater."
            );
        }

        // Maximum price must be non-negative.
        if (maxPrice != null && maxPrice.signum() < 0) {
            throw new InvalidSearchException(
                    "maxPrice must be zero or greater."
            );
        }

        // Minimum price cannot exceed maximum price.
        if (minPrice != null
                && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0) {
            throw new InvalidSearchException(
                    "minPrice must be less than or equal to maxPrice."
            );
        }

        // Prevent unreasonably large price values.
        if (minPrice != null
                && minPrice.compareTo(MAX_PRICE_VALUE) > 0) {
            throw new InvalidSearchException("minPrice is too large.");
        }

        if (maxPrice != null
                && maxPrice.compareTo(MAX_PRICE_VALUE) > 0) {
            throw new InvalidSearchException("maxPrice is too large.");
        }

        // Minimum bedroom count must be within the supported range.
        if (minBedrooms != null
                && (minBedrooms < 0 || minBedrooms > MAX_BEDROOMS)) {
            throw new InvalidSearchException(
                    "minBedrooms must be between 0 and "
                            + MAX_BEDROOMS + "."
            );
        }

        // Validate city length only when a non-blank city is provided.
        if (city != null
                && !city.isBlank()
                && city.trim().length() > MAX_CITY_LENGTH) {
            throw new InvalidSearchException(
                    "city must be " + MAX_CITY_LENGTH
                            + " characters or fewer."
            );
        }

        // Validate keyword length only when a non-blank keyword is provided.
        if (keyword != null
                && !keyword.isBlank()
                && keyword.trim().length() > MAX_KEYWORD_LENGTH) {
            throw new InvalidSearchException(
                    "keyword must be " + MAX_KEYWORD_LENGTH
                            + " characters or fewer."
            );
        }

        // Target budget must be positive and within the supported range.
        if (targetBudget != null) {
            if (targetBudget.signum() <= 0) {
                throw new InvalidSearchException(
                        "targetBudget must be greater than zero."
                );
            }

            if (targetBudget.compareTo(MAX_PRICE_VALUE) > 0) {
                throw new InvalidSearchException(
                        "targetBudget is too large."
                );
            }
        }

        // Page index must be non-negative and zero-based.
        if (page == null || page < 0) {
            throw new InvalidSearchException(
                    "page must be zero or greater (zero-based)."
            );
        }

        // Page size must be between 1 and MAX_PAGE_SIZE.
        if (pageSize == null
                || pageSize < 1
                || pageSize > MAX_PAGE_SIZE) {
            throw new InvalidSearchException(
                    "pageSize must be between 1 and "
                            + MAX_PAGE_SIZE + "."
            );
        }

        // Prevent integer overflow when calculating page offsets.
        if ((long) page * pageSize > Integer.MAX_VALUE) {
            throw new InvalidSearchException(
                    "Requested page is too large."
            );
        }
    }

    /**
     * Trims a text filter and maps null or blank values to no filter.
     *
     * @param value user-provided text
     * @return normalized text or null when the input is blank
     */
    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    /**
     * Rounds a score to two decimal places for API responses.
     *
     * @param value unrounded score
     * @return score rounded to two decimal places
     */
    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
