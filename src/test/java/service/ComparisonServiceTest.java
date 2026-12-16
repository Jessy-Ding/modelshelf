package service;

import model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TDD tests for ComparisonService and ComparisonSelection.
 */
class ComparisonServiceTest {

    private ComparisonService service;
    private Catalog catalog;
    private Map<String, UserItemData> userData;

    private CatalogItem gpt4;
    private CatalogItem bert;
    private CatalogItem resnet;
    private CatalogItem imagenet;

    /**
     * Initializes the shared fixtures used by the test cases in this class.
     */
    @BeforeEach
    void setUp() {
        service = new ComparisonService();
        userData = new HashMap<>();

        gpt4 = new CatalogItem.Builder()
                .id("gpt4")
                .name("GPT-4")
                .assetType(AssetType.MODEL)
                .category(ItemCategory.NLP)
                .taskType("TEXT_GENERATION")
                .modality("TEXT")
                .license("UNKNOWN")
                .difficulty(DifficultyLevel.ADVANCED)
                .releaseYear(2023)
                .organization("OpenAI")
                .description("Large language model")
                .tags(Set.of("llm", "transformer"))
                .build();

        bert = new CatalogItem.Builder()
                .id("bert")
                .name("BERT")
                .assetType(AssetType.MODEL)
                .category(ItemCategory.NLP)
                .taskType("TEXT_CLASSIFICATION")
                .modality("TEXT")
                .license("APACHE_2_0")
                .difficulty(DifficultyLevel.INTERMEDIATE)
                .releaseYear(2018)
                .organization("Google")
                .description("Bidirectional encoder")
                .tags(Set.of("transformer", "nlp"))
                .build();

        resnet = new CatalogItem.Builder()
                .id("resnet")
                .name("ResNet-50")
                .assetType(AssetType.MODEL)
                .category(ItemCategory.COMPUTER_VISION)
                .taskType("IMAGE_CLASSIFICATION")
                .modality("IMAGE")
                .license("MIT")
                .difficulty(DifficultyLevel.INTERMEDIATE)
                .releaseYear(2015)
                .organization("Microsoft")
                .description("Deep residual network")
                .tags(Set.of("cnn", "vision"))
                .build();

        imagenet = new CatalogItem.Builder()
                .id("imagenet")
                .name("ImageNet")
                .assetType(AssetType.DATASET)
                .category(ItemCategory.COMPUTER_VISION)
                .taskType("IMAGE_CLASSIFICATION")
                .modality("IMAGE")
                .license("RESEARCH_ONLY")
                .difficulty(DifficultyLevel.BEGINNER)
                .releaseYear(2009)
                .organization("Stanford")
                .description("Large-scale image dataset")
                .tags(Set.of("benchmark", "vision"))
                .build();

        catalog = new Catalog(List.of(gpt4, bert, resnet, imagenet));
    }

    // =============================================================
    // ComparisonSelection TESTS
    // =============================================================

    /**
     * Verifies that selection add and retrieve.
     */
    @Test
    void selectionAddAndRetrieve() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("gpt4");
        sel.addItem("bert");
        assertEquals(List.of("gpt4", "bert"), sel.getItemIds());
        assertEquals(2, sel.size());
    }

    /**
     * Verifies that selection ignores duplicates.
     */
    @Test
    void selectionIgnoresDuplicates() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("gpt4");
        sel.addItem("gpt4");
        assertEquals(1, sel.size());
    }

    /**
     * Verifies that selection max four items.
     */
    @Test
    void selectionMaxFourItems() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("gpt4");
        sel.addItem("bert");
        sel.addItem("resnet");
        sel.addItem("imagenet");
        assertTrue(sel.isFull());
        assertThrows(IllegalStateException.class, () -> sel.addItem("extra"));
    }

    /**
     * Verifies that selection remove item.
     */
    @Test
    void selectionRemoveItem() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("gpt4");
        sel.addItem("bert");
        sel.removeItem("gpt4");
        assertEquals(1, sel.size());
        assertFalse(sel.contains("gpt4"));
    }

    /**
     * Verifies that selection clear.
     */
    @Test
    void selectionClear() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("gpt4");
        sel.addItem("bert");
        sel.clear();
        assertTrue(sel.isEmpty());
    }

    /**
     * Verifies that selection rejects null or blank.
     */
    @Test
    void selectionRejectsNullOrBlank() {
        ComparisonSelection sel = new ComparisonSelection();
        assertThrows(IllegalArgumentException.class, () -> sel.addItem(null));
        assertThrows(IllegalArgumentException.class, () -> sel.addItem(""));
        assertThrows(IllegalArgumentException.class, () -> sel.addItem("   "));
    }

    // =============================================================
    // ComparisonService TESTS
    // =============================================================

    /**
     * Verifies that build comparison with two items.
     */
    @Test
    void buildComparisonWithTwoItems() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("gpt4");
        sel.addItem("bert");

        List<CatalogItem> result = service.buildComparison(sel, catalog, userData);
        assertEquals(2, result.size());
        assertEquals("gpt4", result.get(0).getId());
        assertEquals("bert", result.get(1).getId());
    }

    /**
     * Verifies that build comparison with four items.
     */
    @Test
    void buildComparisonWithFourItems() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("gpt4");
        sel.addItem("bert");
        sel.addItem("resnet");
        sel.addItem("imagenet");

        List<CatalogItem> result = service.buildComparison(sel, catalog, userData);
        assertEquals(4, result.size());
    }

    /**
     * Verifies that build comparison preserves order.
     */
    @Test
    void buildComparisonPreservesOrder() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("resnet");
        sel.addItem("gpt4");

        List<CatalogItem> result = service.buildComparison(sel, catalog, userData);
        assertEquals("resnet", result.get(0).getId());
        assertEquals("gpt4", result.get(1).getId());
    }

    /**
     * Verifies that build comparison skips missing items.
     */
    @Test
    void buildComparisonSkipsMissingItems() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("gpt4");
        sel.addItem("nonexistent");
        sel.addItem("bert");

        List<CatalogItem> result = service.buildComparison(sel, catalog, userData);
        assertEquals(2, result.size());
        assertEquals("gpt4", result.get(0).getId());
        assertEquals("bert", result.get(1).getId());
    }

    /**
     * Verifies that build comparison fails with fewer than two valid items.
     */
    @Test
    void buildComparisonFailsWithFewerThanTwoValidItems() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("nonexistent1");
        sel.addItem("nonexistent2");

        assertThrows(IllegalArgumentException.class,
                () -> service.buildComparison(sel, catalog, userData));
    }

    /**
     * Verifies that build comparison fails with only one valid item.
     */
    @Test
    void buildComparisonFailsWithOnlyOneValidItem() {
        ComparisonSelection sel = new ComparisonSelection();
        sel.addItem("gpt4");
        sel.addItem("nonexistent");

        assertThrows(IllegalArgumentException.class,
                () -> service.buildComparison(sel, catalog, userData));
    }

    /**
     * Verifies that build comparison fails with empty selection.
     */
    @Test
    void buildComparisonFailsWithEmptySelection() {
        ComparisonSelection sel = new ComparisonSelection();

        assertThrows(IllegalArgumentException.class,
                () -> service.buildComparison(sel, catalog, userData));
    }

    /**
     * Verifies that build comparison fails with null selection.
     */
    @Test
    void buildComparisonFailsWithNullSelection() {
        assertThrows(IllegalArgumentException.class,
                () -> service.buildComparison(null, catalog, userData));
    }
}
