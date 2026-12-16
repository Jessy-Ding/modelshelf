package service;

import model.CatalogItem;
import model.StatisticsSummary;
import model.StatisticsSummary.Dimension;
import model.StatisticsSummary.Group;
import model.UserItemData;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Builds all dashboard views in a single pass over the requested catalog scope. */
public class StatisticsService {

    public StatisticsSummary buildSummary(List<CatalogItem> items, Map<String, UserItemData> userData) {
        Map<Dimension, Map<String, Group>> groups = new EnumMap<>(Dimension.class);
        for (Dimension dimension : Dimension.values()) {
            groups.put(dimension, new HashMap<>());
        }
        Map<Integer, Integer> ratings = new HashMap<>();
        Map<String, Integer> statuses = new HashMap<>();
        Map<String, Map<String, Integer>> statusesByAsset = new HashMap<>();
        Group totals = new Group(0, 0, 0);

        // A saved row might belong to a removed import or be outside the current filter.
        for (CatalogItem item : items) {
            UserItemData data = userData.get(item.getId());
            int rating = data == null ? 0 : data.getPersonalRating();
            if (data != null) {
                String status = data.getStatus().name();
                statuses.merge(status, 1, Integer::sum);
                statusesByAsset.computeIfAbsent(item.getAssetType().name(), key -> new HashMap<>())
                        .merge(status, 1, Integer::sum);
                if (rating > 0) {
                    ratings.merge(rating, 1, Integer::sum);
                }
            }
            Group sample = new Group(1, rating > 0 ? 1 : 0, rating);
            totals = totals.plus(sample);
            groups.get(Dimension.CATEGORY).merge(item.getCategory().name(), sample, Group::plus);
            groups.get(Dimension.ASSET_TYPE).merge(item.getAssetType().name(), sample, Group::plus);
            groups.get(Dimension.TASK_TYPE).merge(item.getTaskType(), sample, Group::plus);
            groups.get(Dimension.RELEASE_YEAR).merge(Integer.toString(item.getReleaseYear()), sample, Group::plus);
            groups.get(Dimension.MODALITY).merge(item.getModality(), sample, Group::plus);
            groups.get(Dimension.DIFFICULTY).merge(item.getDifficulty().name(), sample, Group::plus);
            groups.get(Dimension.LICENSE).merge(item.getLicense(), sample, Group::plus);
        }
        return new StatisticsSummary(groups, statuses, statusesByAsset, ratings, totals);
    }
}
