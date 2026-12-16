package model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** One ranked snapshot. Exclusion counts are mutually exclusive and refer to catalog items. */
public final class RecommendationSummary {
    /** Zero points denotes an exploratory suggestion. Positive points indicate a match. */
    public record Pick(CatalogItem item, double points, String reason) {
        public Pick {
            Objects.requireNonNull(item);
            Objects.requireNonNull(reason);
        }
    }

    private final List<Pick> picks;
    private final String preferredCategory;
    private final int signalCount;
    private final int excludedTrackedItemCount;
    private final int excludedSelectionCount;
    private final int negativeCount;

    public RecommendationSummary(List<Pick> picks, String preferredCategory, int signalCount,
                                 int excludedTrackedItemCount, int excludedSelectionCount, int negativeCount) {
        this.picks = List.copyOf(picks);
        this.preferredCategory = preferredCategory;
        this.signalCount = signalCount;
        this.excludedTrackedItemCount = excludedTrackedItemCount;
        this.excludedSelectionCount = excludedSelectionCount;
        this.negativeCount = negativeCount;
    }

    public List<Pick> getPicks() {
        return picks;
    }

    public List<String> getRecommendedItemIds() {
        return picks.stream().map(pick -> pick.item().getId()).toList();
    }

    public Map<String, String> getReasonsByItemId() {
        Map<String, String> reasons = new LinkedHashMap<>();
        picks.forEach(pick -> reasons.put(pick.item().getId(), pick.reason()));
        return Collections.unmodifiableMap(reasons);
    }

    /** Strongest category with net positive evidence, or null if none. */
    public String getPreferredCategory() {
        return preferredCategory;
    }

    /** Whether any suggestions used the exploration order or there was no preference data. */
    public boolean isFallbackUsed() {
        return signalCount == 0 || picks.stream().anyMatch(pick -> pick.points() == 0);
    }

    public int getSignalCount() {
        return signalCount;
    }

    public int getExcludedTrackedItemCount() {
        return excludedTrackedItemCount;
    }

    public int getExcludedSelectionCount() {
        return excludedSelectionCount;
    }

    public int getNegativeCount() {
        return negativeCount;
    }
}
