package service;

import model.AssetType;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import model.ItemStatus;
import model.RecommendationSummary;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import repository.json.JsonCatalogRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationServiceTest {
    private final RecommendationService service = new RecommendationService();

    @Test
    void emptyCatalogOrAllTrackedReturnsNoPicks() {
        assertTrue(service.generateRecommendations(List.of(), Map.of()).getPicks().isEmpty());
        assertTrue(service.generateRecommendations(null, null).getPicks().isEmpty());
        var result = service.generateRecommendations(List.of(text("one")), Map.of("one", rated("one", 5)));
        assertEquals(1, result.getExcludedTrackedItemCount());
        assertTrue(result.getPicks().isEmpty());
    }

    @Test
    void coldStartCoversNewCategoriesAndBreaksTiesDeterministically() {
        var items = new ArrayList<>(List.of(
                base("advanced").difficulty(DifficultyLevel.ADVANCED).releaseYear(2025).build(),
                base("old").releaseYear(2012).build(),
                base("b").name("same").build(), base("a").name("same").build(),
                base("audio").category(ItemCategory.AUDIO).releaseYear(2011).build(),
                base("vision").category(ItemCategory.COMPUTER_VISION)
                        .difficulty(DifficultyLevel.INTERMEDIATE).build()));
        var cold = service.generateRecommendations(items, null);
        assertTrue(cold.isFallbackUsed());
        assertNull(cold.getPreferredCategory());
        assertEquals(List.of("a", "audio", "vision"), cold.getRecommendedItemIds());
        assertEquals(cold.getRecommendedItemIds(), List.copyOf(cold.getReasonsByItemId().keySet()));
        for (var pick : cold.getPicks()) {
            assertEquals(0, pick.points());
            assertTrue(pick.reason().contains(pick.item().getCategory().name().replace('_', ' ')));
        }
        Collections.reverse(items);
        assertEquals(cold.getPicks(), service.generateRecommendations(items, Map.of()).getPicks());
    }

    @Test
    void bundledBertExampleMatchesTheWorkedCalculation() {
        var catalog = new JsonCatalogRepository().loadCatalog("classpath:seed/catalog.json");
        String bert = "bert-base-uncased";
        var recommendations = service.generateRecommendations(catalog.getAllItems(), Map.of(bert, rated(bert, 5)));
        assertEquals("NLP", recommendations.getPreferredCategory());
        assertEquals(3, recommendations.getPicks().size());
        assertFalse(recommendations.isFallbackUsed());
        var first = recommendations.getPicks().get(0);
        assertEquals("roberta-base", first.item().getId());
        assertEquals(30 + 25 + 10 + 35 * 3.0 / 4, first.points(), 1e-6);
        assertTrue(first.reason().contains("Tags +26.3"));
    }

    @Test
    void changingAnExplicitRatingFromPositiveToNegativeChangesTheOrder() {
        var text = text("a");
        var image = image("b");
        var items = List.of(text, image, text("text"), image("image"));
        var before = service.generateRecommendations(items, Map.of("a", rated("a", 5), "b", rated("b", 4)));
        assertEquals(List.of("text", "image"), before.getRecommendedItemIds());
        assertEquals(50, before.getPicks().get(0).points());
        assertEquals(25, before.getPicks().get(1).points());

        var after = service.generateRecommendations(items, Map.of("a", rated("a", 1), "b", rated("b", 4)));
        assertEquals(List.of("image"), after.getRecommendedItemIds());
        assertEquals(1, after.getNegativeCount());
        assertEquals("COMPUTER_VISION", after.getPreferredCategory());
    }

    @Test
    void negativeEvidenceCanReduceAMatchAndIsExplained() {
        CatalogItem cross = base("hybrid").category(ItemCategory.COMPUTER_VISION).build();
        var items = List.of(text("a"), image("b"), cross);
        var result = service.generateRecommendations(items, Map.of("a", rated("a", 5), "b", rated("b", 2)));
        var first = result.getPicks().get(0);
        assertEquals((25 + 10 + 35 - 15) / 2.0, first.points());
        assertTrue(first.reason().contains("Category -7.5"));
    }

    @Test
    void personalAndCatalogTagsShareTheTagBudgetAndIgnoreCaseAndExtraSpaces() {
        var items = List.of(text("a"), base("catalog").tags(Set.of("NLP")).build(),
                base("custom").tags(Set.of("PyThOn")).build(),
                base("none").tags(Set.of()).build());
        var data = new UserItemData("a", "", ItemStatus.TO_EXPLORE, 5, Set.of(" python "));
        var result = service.generateRecommendations(items, Map.of("a", data));
        assertEquals(List.of("catalog", "custom", "none"), result.getRecommendedItemIds());
        assertEquals(List.of(85.0, 80.0, 65.0), result.getPicks().stream()
                .map(RecommendationSummary.Pick::points).toList());
        assertTrue(result.getReasonsByItemId().get("custom").contains("Your tags +15.0"));
    }

    @Test
    void statusIsWeakerThanExplicitRatingsAndUnratedDoesNotMeanDisliked() {
        assertEquals(50, pointsFor(ItemStatus.USEFUL, 0));
        assertEquals(25, pointsFor(ItemStatus.IN_PROGRESS, 0));
        assertEquals(0, pointsFor(ItemStatus.TO_EXPLORE, 0));
        assertEquals(0, pointsFor(ItemStatus.ARCHIVED, 0));
        assertEquals(0, pointsFor(ItemStatus.USEFUL, 3));
        assertEquals(100, pointsFor(ItemStatus.ARCHIVED, 5));
        var data = new UserItemData("a", "", ItemStatus.TO_EXPLORE, 0, Set.of("nlp"));
        var result = service.generateRecommendations(List.of(text("a"), text("b")), Map.of("a", data));
        assertEquals(25, result.getPicks().get(0).points());
    }

    @Test
    void ignoresStaleRecordsAndDoesNotCountTrackedAndSelectedItemsTwice() {
        var items = List.of(text("tracked"), text("selected"), text("new"), text("new"));
        var data = Map.of("missing", rated("missing", 1), "tracked", rated("tracked", 5));
        var result = service.generateRecommendations(items, data, Set.of("tracked", "selected", "ghost"));
        assertEquals(List.of("new"), result.getRecommendedItemIds());
        assertEquals(1, result.getExcludedTrackedItemCount());
        assertEquals(1, result.getExcludedSelectionCount());
        assertEquals(1, result.getSignalCount());
        assertEquals(100, result.getPicks().get(0).points());
        assertThrows(UnsupportedOperationException.class, () -> result.getPicks().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.getReasonsByItemId().clear());
    }

    @Test
    void cancellingVotesDoNotPromoteOrBlockAnUnratedCandidate() {
        var items = List.of(text("liked"), text("disliked"), text("new"));
        var result = service.generateRecommendations(items,
                Map.of("liked", rated("liked", 5), "disliked", rated("disliked", 1)));
        assertTrue(result.isFallbackUsed());
        assertNull(result.getPreferredCategory());
        assertEquals(0, result.getPicks().get(0).points());
        assertEquals(0, result.getNegativeCount());
    }

    private double pointsFor(ItemStatus status, int rating) {
        var data = new UserItemData("tracked", "notes", status, rating, Set.of());
        var summary = service.generateRecommendations(List.of(text("tracked"), text("new")),
                Map.of("tracked", data));
        return summary.getPicks().get(0).points();
    }

    private static UserItemData rated(String id, int rating) {
        return new UserItemData(id, "", ItemStatus.TO_EXPLORE, rating, Set.of());
    }

    private static CatalogItem text(String id) {
        return base(id).build();
    }

    private static CatalogItem image(String id) {
        return base(id).category(ItemCategory.COMPUTER_VISION).taskType("IMAGE_CLASSIFICATION")
                .modality("IMAGE").tags(Set.of("vision")).build();
    }

    private static CatalogItem.Builder base(String id) {
        return new CatalogItem.Builder().id(id).name(id).assetType(AssetType.MODEL)
                .category(ItemCategory.NLP).taskType("TEXT_CLASSIFICATION").modality("TEXT")
                .license("OPEN").releaseYear(2020).difficulty(DifficultyLevel.BEGINNER)
                .tags(Set.of("nlp"));
    }
}
