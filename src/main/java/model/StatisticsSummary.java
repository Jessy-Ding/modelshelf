package model;

import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/** Immutable, ordered statistics for one set of catalog items. */
public final class StatisticsSummary {
    /** Each item belongs to exactly one group within each dimension. */
    public enum Dimension {
        TASK_TYPE, CATEGORY, ASSET_TYPE, RELEASE_YEAR, DIFFICULTY, MODALITY, LICENSE
    }

    /** Keep sample sizes alongside means so a single rating is visible as such. */
    public record Group(int count, int rated, long ratingSum) {
        public double average() {
            return rated == 0 ? 0 : (double) ratingSum / rated;
        }

        public Group plus(Group other) {
            return new Group(count + other.count, rated + other.rated, ratingSum + other.ratingSum);
        }
    }

    private final Map<Dimension, Map<String, Group>> groups = new EnumMap<>(Dimension.class);
    private final Map<String, Integer> statuses;
    private final Map<String, Map<String, Integer>> statusCountsByAssetType;
    private final Map<Integer, Integer> ratings;
    private final int total;
    private final int rated;
    private final double average;

    public StatisticsSummary(Map<Dimension, Map<String, Group>> groups,
                             Map<String, Integer> statuses,
                             Map<String, Map<String, Integer>> statusesByAsset,
                             Map<Integer, Integer> ratings, Group totals) {
        this(groups, statuses, statusesByAsset, ratings, totals.count(), totals.rated(), totals.average());
    }

    /** Retains the original summary API for callers with only aggregate counts. */
    public StatisticsSummary(Map<String, Integer> countsByAssetType,
                             Map<String, Integer> countsByCategory,
                             Map<String, Integer> countsByTaskType,
                             Map<String, Integer> countsByStatus,
                             double averageRating, int totalItemCount, int ratedItemCount) {
        this(Map.of(Dimension.ASSET_TYPE, countsOnly(countsByAssetType),
                        Dimension.CATEGORY, countsOnly(countsByCategory),
                        Dimension.TASK_TYPE, countsOnly(countsByTaskType)),
                countsByStatus, Map.of(), Map.of(), totalItemCount, ratedItemCount, averageRating);
    }

    private StatisticsSummary(Map<Dimension, Map<String, Group>> groups,
                              Map<String, Integer> statuses,
                              Map<String, Map<String, Integer>> statusesByAsset,
                              Map<Integer, Integer> ratings, int total, int rated, double average) {
        groups.forEach((dimension, values) -> {
            Comparator<Map.Entry<String, Group>> order = dimension == Dimension.RELEASE_YEAR
                    ? Comparator.comparingInt(e -> Integer.parseInt(e.getKey()))
                    : Map.Entry.<String, Group>comparingByValue(Comparator.comparingInt(Group::count).reversed())
                            .thenComparing(Map.Entry::getKey);
            Map<String, Group> sorted = new LinkedHashMap<>();
            values.entrySet().stream().sorted(order).forEach(e -> sorted.put(e.getKey(), e.getValue()));
            this.groups.put(dimension, Collections.unmodifiableMap(sorted));
        });
        Map<String, Integer> sortedStatuses = new LinkedHashMap<>();
        statuses.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
                .forEach(e -> sortedStatuses.put(e.getKey(), e.getValue()));
        this.statuses = Collections.unmodifiableMap(sortedStatuses);
        Map<String, Map<String, Integer>> crossTab = new TreeMap<>();
        statusesByAsset.forEach((key, value) -> crossTab.put(key, Map.copyOf(value)));
        this.statusCountsByAssetType = Collections.unmodifiableMap(crossTab);
        this.ratings = Collections.unmodifiableMap(new TreeMap<>(ratings));
        this.total = total;
        this.rated = rated;
        this.average = average;
    }

    private static Map<String, Group> countsOnly(Map<String, Integer> counts) {
        Map<String, Group> result = new LinkedHashMap<>();
        counts.forEach((key, count) -> result.put(key, new Group(count, 0, 0)));
        return result;
    }

    /** Release years are chronological. Other groups rank by count, then by key. */
    public Map<String, Group> getGroups(Dimension dimension) {
        return groups.getOrDefault(dimension, Map.of());
    }

    private Map<String, Integer> counts(Dimension dimension, int limit) {
        var result = new LinkedHashMap<String, Integer>();
        getGroups(dimension).entrySet().stream().limit(Math.max(limit, 0))
                .forEach(e -> result.put(e.getKey(), e.getValue().count()));
        return Collections.unmodifiableMap(result);
    }

    public Map<String, Integer> topCategories(int limit) { return counts(Dimension.CATEGORY, limit); }
    public Map<String, Integer> topTaskTypes(int limit) { return counts(Dimension.TASK_TYPE, limit); }
    public Map<String, Integer> topAssetTypes(int limit) { return counts(Dimension.ASSET_TYPE, limit); }
    public Map<String, Integer> getCountsByCategory() { return topCategories(Integer.MAX_VALUE); }
    public Map<String, Integer> getCountsByTaskType() { return topTaskTypes(Integer.MAX_VALUE); }
    public Map<String, Integer> getCountsByAssetType() { return topAssetTypes(Integer.MAX_VALUE); }
    public Map<String, Integer> getCountsByStatus() { return statuses; }
    public Map<Integer, Integer> getCountsByRating() { return ratings; }

    public Map<Integer, Integer> getCountsByReleaseYear() {
        Map<Integer, Integer> years = new LinkedHashMap<>();
        getGroups(Dimension.RELEASE_YEAR).forEach((year, group) -> years.put(Integer.valueOf(year), group.count()));
        return Collections.unmodifiableMap(years);
    }

    public Map<String, Map<String, Integer>> getStatusCountsByAssetType() { return statusCountsByAssetType; }
    public int getTotalItemCount() { return total; }
    public int getRatedItemCount() { return rated; }
    public double getAverageRating() { return average; }
    public int getTrackedItemCount() { return statuses.values().stream().mapToInt(Integer::intValue).sum(); }
    public boolean hasStatusData() { return !statuses.isEmpty(); }

    private static String first(Map<String, ?> entries) {
        return entries.keySet().stream().findFirst().orElse("NONE");
    }

    public String getTopAssetType() { return first(getGroups(Dimension.ASSET_TYPE)); }
    public String getTopCategory() { return first(getGroups(Dimension.CATEGORY)); }
    public String getTopTaskType() { return first(getGroups(Dimension.TASK_TYPE)); }
    public String getTopStatus() { return first(statuses); }
    public int getTopAssetTypeCount() { return topAssetTypes(1).getOrDefault(getTopAssetType(), 0); }
    public int getTopCategoryCount() { return topCategories(1).getOrDefault(getTopCategory(), 0); }
    public int getTopTaskTypeCount() { return topTaskTypes(1).getOrDefault(getTopTaskType(), 0); }
    public int getTopStatusCount() { return statuses.getOrDefault(getTopStatus(), 0); }
}
