package service;

import model.CatalogItem;
import model.ItemCategory;
import model.RecommendationSummary;
import model.RecommendationSummary.Pick;
import model.UserItemData;
import service.RecommendationProfile.Match;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Local content-based ranking of untracked catalog items. */
public class RecommendationService {
    private static final int LIMIT = 3;
    private static final Comparator<CatalogItem> RECENT_FIRST =
            Comparator.comparingInt(CatalogItem::getReleaseYear).reversed()
                    .thenComparing(CatalogItem::getName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(CatalogItem::getId);

    public RecommendationSummary generateRecommendations(List<CatalogItem> items,
                                                         Map<String, UserItemData> userData) {
        return generateRecommendations(items, userData, Set.of());
    }

    /** Active-list and comparison IDs affect eligibility only. Tracked IDs still inform scoring. */
    public RecommendationSummary generateRecommendations(List<CatalogItem> items,
                                                         Map<String, UserItemData> userData,
                                                         Set<String> excludedIds) {
        // Stable ID order keeps accumulation independent of imports and map iteration order.
        Map<String, CatalogItem> byId = new TreeMap<>();
        if (items != null) {
            for (CatalogItem item : items) {
                if (item != null) {
                    byId.putIfAbsent(item.getId(), item);
                }
            }
        }

        RecommendationProfile profile = new RecommendationProfile();
        List<CatalogItem> candidates = new ArrayList<>();
        int tracked = 0;
        int selected = 0;
        for (CatalogItem item : byId.values()) {
            UserItemData data = userData == null ? null : userData.get(item.getId());
            if (data != null && item.getId().equals(data.getItemId())) {
                tracked++;
                profile.observe(item, data);
            } else if (excludedIds.contains(item.getId())) {
                selected++;
            } else {
                candidates.add(item);
            }
        }

        List<Match> matches = new ArrayList<>();
        List<Match> exploratory = new ArrayList<>();
        int negative = 0;
        for (CatalogItem item : candidates) {
            Match match = profile.score(item);
            if (match.points() > 0) {
                matches.add(match);
            } else if (match.points() == 0) {
                exploratory.add(match);
            } else {
                negative++;
            }
        }

        matches.sort(Comparator.comparingDouble(Match::points).reversed()
                .thenComparing(Match::item, RECENT_FIRST));
        List<Pick> picks = new ArrayList<>();
        Set<ItemCategory> shown = EnumSet.noneOf(ItemCategory.class);
        for (Match match : matches) {
            picks.add(new Pick(match.item(), match.points(), match.explanation()));
            shown.add(match.item().getCategory());
            if (picks.size() == LIMIT) {
                break;
            }
        }

        // Fill remaining slots with neutral suggestions, preferring categories still unseen.
        while (picks.size() < LIMIT && !exploratory.isEmpty()) {
            Match next = exploratory.stream().min(Comparator
                    .comparing((Match match) -> shown.contains(match.item().getCategory()))
                    .thenComparing(match -> match.item().getDifficulty())
                    .thenComparing(Match::item, RECENT_FIRST)).orElseThrow();
            exploratory.remove(next);
            shown.add(next.item().getCategory());
            picks.add(new Pick(next.item(), 0, next.explanation()));
        }
        return new RecommendationSummary(picks, profile.preferredCategory(), profile.signalCount(),
                tracked, selected, negative);
    }
}
