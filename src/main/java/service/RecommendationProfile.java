package service;

import model.CatalogItem;
import model.ItemCategory;
import model.UserItemData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Accumulates a signed profile once so a candidate can be scored without rescanning
 * every tracked item. The formula and a worked example are in docs/recommendations.md.
 */
final class RecommendationProfile {
    private final Map<ItemCategory, Double> categories = new EnumMap<>(ItemCategory.class);
    private final Map<String, Double> tasks = new HashMap<>();
    private final Map<String, Double> modalities = new HashMap<>();
    private final Map<String, Double> catalogTags = new HashMap<>();
    private final Map<String, Double> personalTags = new HashMap<>();
    private int signalCount;

    int signalCount() {
        return signalCount;
    }

    void observe(CatalogItem item, UserItemData data) {
        double weight = signal(data);
        if (weight == 0) {
            return;
        }
        signalCount++;
        categories.merge(item.getCategory(), weight, Double::sum);
        tasks.merge(item.getTaskType().toUpperCase(Locale.ROOT), weight, Double::sum);
        modalities.merge(item.getModality().toUpperCase(Locale.ROOT), weight, Double::sum);
        Set<String> personal = data.getUserTags();
        addTags(catalogTags, item.getTags(), weight * (personal.isEmpty() ? 35 : 20));
        addTags(personalTags, personal, weight * 15);
    }

    /** An explicit rating takes precedence over the weaker workflow signals. */
    private static double signal(UserItemData data) {
        if (data.getPersonalRating() != 0) {
            return (data.getPersonalRating() - 3) / 2.0;
        }
        return switch (data.getStatus()) {
            case USEFUL -> 0.5;
            case IN_PROGRESS -> 0.25;
            case TO_EXPLORE -> data.getUserTags().isEmpty() ? 0 : 0.25;
            case ARCHIVED -> 0;
        };
    }

    /** Store the tracked side of the binary tag cosine, including its point budget. */
    private static void addTags(Map<String, Double> profile, Set<String> tags, double weight) {
        if (!tags.isEmpty()) {
            double perTag = weight / Math.sqrt(tags.size());
            tags.forEach(tag -> profile.merge(tag, perTag, Double::sum));
        }
    }

    String preferredCategory() {
        return categories.keySet().stream()
                .filter(category -> categories.get(category) > 0)
                .sorted(Comparator.<ItemCategory>comparingDouble(categories::get).reversed()
                        .thenComparing(ItemCategory::name))
                .map(ItemCategory::name).findFirst().orElse(null);
    }

    Match score(CatalogItem item) {
        if (signalCount == 0) {
            return new Match(item, 0, 0, 0, 0, 0);
        }
        List<String> tags = item.getTags().stream().sorted().toList();
        return new Match(item,
                30 * categories.getOrDefault(item.getCategory(), 0.0) / signalCount,
                25 * tasks.getOrDefault(item.getTaskType().toUpperCase(Locale.ROOT), 0.0) / signalCount,
                10 * modalities.getOrDefault(item.getModality().toUpperCase(Locale.ROOT), 0.0) / signalCount,
                tagPoints(tags, catalogTags), tagPoints(tags, personalTags));
    }

    private double tagPoints(List<String> tags, Map<String, Double> profile) {
        if (tags.isEmpty() || profile.isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (String tag : tags) {
            sum += profile.getOrDefault(tag, 0.0);
        }
        return sum / Math.sqrt(tags.size()) / signalCount;
    }

    /** Keep the individual terms to explain the same calculation that determined ranking. */
    record Match(CatalogItem item, double category, double task, double modality,
                 double catalogTags, double personalTags) {
        double points() {
            // Treat floating-point noise from cancelling cosine terms as a tie.
            return Math.rint((category + task + modality + catalogTags + personalTags) * 1e6) / 1e6;
        }

        String explanation() {
            if (points() == 0) {
                String level = item.getDifficulty().name().toLowerCase(Locale.ROOT);
                return "Explore " + item.getCategory().name().replace('_', ' ')
                        + "   ·   " + level + " " + item.getAssetType().name().toLowerCase(Locale.ROOT)
                        + "   ·   " + item.getReleaseYear();
            }
            List<String> factors = new ArrayList<>();
            addFactor(factors, "Category", category);
            addFactor(factors, "Task", task);
            addFactor(factors, "Modality", modality);
            addFactor(factors, "Tags", catalogTags);
            addFactor(factors, "Your tags", personalTags);
            return String.join("   ·   ", factors);
        }

        private static void addFactor(List<String> factors, String name, double value) {
            if (Math.abs(value) >= 0.0000005) {
                String points = Math.abs(value) < 0.05
                        ? (value < 0 ? "−<0.1" : "+<0.1")
                        : String.format(Locale.ROOT, "%+.1f", value);
                factors.add(name + " " + points);
            }
        }
    }
}
