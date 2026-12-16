package controllers;

import model.CatalogItem;
import model.ComparisonSelection;
import model.RecommendationSummary;
import model.SavedList;
import model.UserItemData;
import service.RecommendationService;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Reads the active list and comparison selection at refresh time. */
public class RecommendationControllerImpl implements RecommendationController {
    private final RecommendationService recommendationService;
    private List<CatalogItem> allItems;
    private Map<String, UserItemData> userData;
    private Consumer<RecommendationSummary> recommendationPresenter = ignored -> { };
    private Supplier<SavedList> activeList = () -> null;
    private Supplier<ComparisonSelection> comparison = () -> null;

    public RecommendationControllerImpl(RecommendationService recommendationService,
                                        List<CatalogItem> allItems,
                                        Map<String, UserItemData> userData) {
        this.recommendationService = Objects.requireNonNull(recommendationService);
        setCatalogItems(allItems);
        setUserData(userData);
    }

    public void setContext(Supplier<SavedList> activeList, Supplier<ComparisonSelection> comparison) {
        this.activeList = Objects.requireNonNull(activeList);
        this.comparison = Objects.requireNonNull(comparison);
    }

    @Override
    public void refreshRecommendations() {
        recommendationPresenter.accept(getCurrentRecommendations());
    }

    public void setRecommendationPresenter(Consumer<RecommendationSummary> presenter) {
        recommendationPresenter = presenter == null ? ignored -> { } : presenter;
    }

    public void setUserData(Map<String, UserItemData> userData) {
        this.userData = userData == null ? Map.of() : Map.copyOf(userData);
    }

    public void setCatalogItems(List<CatalogItem> allItems) {
        this.allItems = allItems == null ? List.of() : List.copyOf(allItems);
    }

    public RecommendationSummary getCurrentRecommendations() {
        Set<String> excluded = new HashSet<>();
        SavedList list = activeList.get();
        if (list != null) {
            list.getEntries().forEach(entry -> excluded.add(entry.getItemId()));
        }
        ComparisonSelection selection = comparison.get();
        if (selection != null) {
            excluded.addAll(selection.getItemIds());
        }
        return recommendationService.generateRecommendations(allItems, userData, excluded);
    }
}
