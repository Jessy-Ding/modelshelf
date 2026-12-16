package service;

import model.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Handles search, filter, and sort logic for catalog browsing.
 */
public class CatalogService {

    /**
     * Searches items by keyword (matching ID, name, description, task, organization and tags),
     * by taskType, and by tags. All conditions must match (AND logic).
     * Empty/null fields are ignored.
     */
    public List<CatalogItem> search(List<CatalogItem> items, SearchQuery query) {
        return search(items, query, null);
    }

    private List<CatalogItem> search(List<CatalogItem> items, SearchQuery query,
                                     Map<String, UserItemData> userData) {
        if (query == null || query.isEmpty()) {
            return new ArrayList<>(items);
        }

        return items.stream()
                .filter(item -> matchesKeyword(item, query.getKeyword(), userData))
                .filter(item -> matchesTaskType(item, query.getTaskType()))
                .filter(item -> matchesTags(item, query.getTags()))
                .collect(Collectors.toList());
    }

    /**
     * Filters items by category, modality, license, difficulty, status, and year range.
     * Null criteria fields mean "no filter on this dimension."
     * Status filtering requires userData lookup.
     */
    public List<CatalogItem> filter(List<CatalogItem> items, FilterCriteria criteria,
                                    Map<String, UserItemData> userData) {
        if (criteria == null || criteria.isEmpty()) {
            return new ArrayList<>(items);
        }

        return items.stream()
                .filter(item -> matchesCategory(item, criteria.getCategory()))
                .filter(item -> matchesModality(item, criteria.getModality()))
                .filter(item -> matchesLicense(item, criteria.getLicense()))
                .filter(item -> matchesDifficulty(item, criteria.getDifficulty()))
                .filter(item -> matchesYearRange(item, criteria.getMinYear(), criteria.getMaxYear()))
                .filter(item -> matchesStatus(item, criteria.getStatus(), userData))
                .collect(Collectors.toList());
    }

    /**
     * Sorts items by the given option. RATING_DESC requires userData lookup.
     * Returns a new list — does not mutate the original.
     */
    public List<CatalogItem> sort(List<CatalogItem> items, SortOption option,
                                  Map<String, UserItemData> userData) {
        List<CatalogItem> sorted = new ArrayList<>(items);

        switch (option) {
            case NAME_ASC:
                sorted.sort(Comparator.comparing(CatalogItem::getName, String.CASE_INSENSITIVE_ORDER));
                break;
            case YEAR_DESC:
                sorted.sort(Comparator.comparingInt(CatalogItem::getReleaseYear).reversed());
                break;
            case CATEGORY_ASC:
                sorted.sort(Comparator.comparing(item -> item.getCategory().name()));
                break;
            case RATING_DESC:
                sorted.sort(Comparator.comparingInt(
                        (CatalogItem item) -> getRating(item, userData)).reversed());
                break;
        }

        return sorted;
    }

    /**
     * Combines search, filter, and sort into a single pipeline.
     */
    public List<CatalogItem> applyView(List<CatalogItem> items, SearchQuery query,
                                       FilterCriteria criteria, SortOption option,
                                       Map<String, UserItemData> userData) {
        List<CatalogItem> result = search(items, query, userData);
        result = filter(result, criteria, userData);
        result = sort(result, option, userData);
        return result;
    }

    // ---------------------------------------------------------------
    // Search helpers
    // ---------------------------------------------------------------

    /** Match the vocabulary people see in the catalog, including space-separated tasks. */
    private boolean matchesKeyword(CatalogItem item, String keyword, Map<String, UserItemData> userData) {
        if (keyword == null || keyword.isEmpty()) {
            return true;
        }
        UserItemData data = userData == null ? null : userData.get(item.getId());
        return item.getId().toLowerCase(java.util.Locale.ROOT).contains(keyword)
                || item.getName().toLowerCase(java.util.Locale.ROOT).contains(keyword)
                || item.getDescription().toLowerCase(java.util.Locale.ROOT).contains(keyword)
                || item.getOrganization().toLowerCase(java.util.Locale.ROOT).contains(keyword)
                || item.getTaskType().toLowerCase(java.util.Locale.ROOT).replace('_', ' ').contains(keyword.replace('_', ' '))
                || item.getTags().stream().anyMatch(tag -> tag.contains(keyword))
                || (data != null && data.getUserTags().stream().anyMatch(tag -> tag.contains(keyword)));
    }

    /**
     * Evaluates the task-type equality constraint.
     *
     * @param item item being tested
     * @param taskType normalized task-type constraint
     * @return {@code true} when the item matches the requested task type
     */
    private boolean matchesTaskType(CatalogItem item, String taskType) {
        if (taskType == null || taskType.isEmpty()) {
            return true;
        }
        return item.getTaskType().equalsIgnoreCase(taskType);
    }

    /**
     * Evaluates whether the item shares at least one tag with the requested tag set.
     *
     * @param item item being tested
     * @param queryTags normalized query tags
     * @return {@code true} when at least one tag overlaps
     */
    private boolean matchesTags(CatalogItem item, Set<String> queryTags) {
        if (queryTags == null || queryTags.isEmpty()) {
            return true;
        }
        // At least one query tag must overlap with item tags
        Set<String> itemTags = item.getTags();
        for (String tag : queryTags) {
            if (itemTags.contains(tag.toLowerCase(java.util.Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------
    // Filter helpers
    // ---------------------------------------------------------------

    /** @return {@code true} when the item matches the requested category or no category is requested */
    private boolean matchesCategory(CatalogItem item, ItemCategory category) {
        return category == null || item.getCategory() == category;
    }

    /** @return {@code true} when the item matches the requested modality or no modality is requested */
    private boolean matchesModality(CatalogItem item, String modality) {
        if (modality == null) {
            return true;
        }
        return item.getModality().equalsIgnoreCase(modality);
    }

    /** @return {@code true} when the item matches the requested license or no license is requested */
    private boolean matchesLicense(CatalogItem item, String license) {
        if (license == null) {
            return true;
        }
        return item.getLicense().equalsIgnoreCase(license);
    }

    /** @return {@code true} when the item matches the requested difficulty or no difficulty is requested */
    private boolean matchesDifficulty(CatalogItem item, DifficultyLevel difficulty) {
        return difficulty == null || item.getDifficulty() == difficulty;
    }

    /**
     * Evaluates the inclusive release-year range constraint.
     *
     * @param item item being tested
     * @param minYear inclusive minimum year, if any
     * @param maxYear inclusive maximum year, if any
     * @return {@code true} when the item falls within the requested year bounds
     */
    private boolean matchesYearRange(CatalogItem item, Integer minYear, Integer maxYear) {
        int year = item.getReleaseYear();
        if (minYear != null && year < minYear) {
            return false;
        }
        if (maxYear != null && year > maxYear) {
            return false;
        }
        return true;
    }

    private boolean matchesStatus(CatalogItem item, ItemStatus status,
                                  Map<String, UserItemData> userData) {
        if (status == null) {
            return true;
        }
        if (userData == null) {
            return false;
        }
        UserItemData data = userData.get(item.getId());
        return data != null && data.getStatus() == status;
    }

    // ---------------------------------------------------------------
    // Sort helpers
    // ---------------------------------------------------------------

    /**
     * Resolves the user rating used for rating-based sorting.
     *
     * @param item catalog item being ranked
     * @param userData user data keyed by item ID
     * @return stored rating or {@code 0} when unavailable
     */
    private int getRating(CatalogItem item, Map<String, UserItemData> userData) {
        if (userData == null) {
            return 0;
        }
        UserItemData data = userData.get(item.getId());
        return (data == null) ? 0 : data.getPersonalRating();
    }
}
