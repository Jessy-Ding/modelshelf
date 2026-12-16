package service;
import model.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TDD tests for CatalogService search, filter, and sort behavior.
 * These tests are written before the implementation — they should fail first,
 * then pass once CatalogService methods are implemented.
 */
class CatalogServiceTest {

    private CatalogService service;
    private List<CatalogItem> items;
    private Map<String, UserItemData> userData;

    // Reusable test items
    private CatalogItem gpt4;
    private CatalogItem resnet;
    private CatalogItem imagenet;
    private CatalogItem bert;
    private CatalogItem diffusion;

    /**
     * Initializes the shared fixtures used by the test cases in this class.
     */
    @BeforeEach
    void setUp() {
        service = new CatalogService();
        userData = new HashMap<>();

        gpt4 = new CatalogItem.Builder()
                .id("gpt4")
                .name("GPT-4")
                .assetType(AssetType.MODEL)
                .category(ItemCategory.NLP)
                .taskType("text generation")
                .modality("text")
                .license("proprietary")
                .difficulty(DifficultyLevel.ADVANCED)
                .releaseYear(2023)
                .organization("OpenAI")
                .description("Large language model for text generation")
                .tags(Set.of("llm", "transformer", "language"))
                .build();

        resnet = new CatalogItem.Builder()
                .id("resnet")
                .name("ResNet-50")
                .assetType(AssetType.MODEL)
                .category(ItemCategory.COMPUTER_VISION)
                .taskType("image classification")
                .modality("image")
                .license("mit")
                .difficulty(DifficultyLevel.INTERMEDIATE)
                .releaseYear(2015)
                .organization("Microsoft")
                .description("Deep residual network for image recognition")
                .tags(Set.of("cnn", "classification", "vision"))
                .build();

        imagenet = new CatalogItem.Builder()
                .id("imagenet")
                .name("ImageNet")
                .assetType(AssetType.DATASET)
                .category(ItemCategory.COMPUTER_VISION)
                .taskType("image classification")
                .modality("image")
                .license("custom")
                .difficulty(DifficultyLevel.BEGINNER)
                .releaseYear(2009)
                .organization("Stanford")
                .description("Large-scale image dataset for visual recognition")
                .tags(Set.of("classification", "benchmark", "vision"))
                .build();

        bert = new CatalogItem.Builder()
                .id("bert")
                .name("BERT")
                .assetType(AssetType.MODEL)
                .category(ItemCategory.NLP)
                .taskType("text classification")
                .modality("text")
                .license("apache-2.0")
                .difficulty(DifficultyLevel.INTERMEDIATE)
                .releaseYear(2018)
                .organization("Google")
                .description("Bidirectional encoder for language understanding")
                .tags(Set.of("transformer", "language", "nlp"))
                .build();

        diffusion = new CatalogItem.Builder()
                .id("diffusion")
                .name("Stable Diffusion")
                .assetType(AssetType.MODEL)
                .category(ItemCategory.GENERATIVE)
                .taskType("image generation")
                .modality("image")
                .license("openrail")
                .difficulty(DifficultyLevel.INTERMEDIATE)
                .releaseYear(2022)
                .organization("Stability AI")
                .description("Latent diffusion model for image synthesis")
                .tags(Set.of("diffusion", "generative", "image"))
                .build();

        items = new ArrayList<>(List.of(gpt4, resnet, imagenet, bert, diffusion));
    }

    // =============================================================
    // SEARCH TESTS
    // =============================================================

    /**
     * Verifies that search by keyword matches name.
     */
    @Test
    void searchByKeywordMatchesName() {
        SearchQuery query = new SearchQuery("GPT");
        List<CatalogItem> result = service.search(items, query);
        assertEquals(1, result.size());
        assertEquals("gpt4", result.get(0).getId());
    }

    /**
     * Verifies that search by keyword is case insensitive.
     */
    @Test
    void searchByKeywordIsCaseInsensitive() {
        SearchQuery query = new SearchQuery("bert");
        List<CatalogItem> result = service.search(items, query);
        assertEquals(1, result.size());
        assertEquals("bert", result.get(0).getId());
    }

    /**
     * Verifies that search by keyword matches description.
     */
    @Test
    void searchByKeywordMatchesDescription() {
        SearchQuery query = new SearchQuery("residual");
        List<CatalogItem> result = service.search(items, query);
        assertEquals(1, result.size());
        assertEquals("resnet", result.get(0).getId());
    }

    /**
     * Verifies that search by keyword matches multiple items.
     */
    @Test
    void searchByKeywordMatchesMultipleItems() {
        SearchQuery query = new SearchQuery("image");
        List<CatalogItem> result = service.search(items, query);
        // resnet (description), imagenet (name+description), diffusion (description)
        assertTrue(result.size() >= 3);
    }

    @Test
    void searchByKeywordIncludesTagsOrganizationAndId() {
        assertEquals(List.of(gpt4, bert), service.search(items, new SearchQuery(" TRANSFORMER ")));
        assertEquals(List.of(resnet), service.search(items, new SearchQuery("microSOFT")));
        assertEquals(List.of(gpt4), service.search(items, new SearchQuery("gpt4")));
    }

    @Test
    void keywordSearchRecognizesUserTagsInTheCurrentSnapshot() {
        userData.put("bert", new UserItemData("bert", "", ItemStatus.USEFUL, 5, Set.of("read-later")));
        assertEquals(List.of(bert), service.applyView(items, new SearchQuery("Read-Later"),
                FilterCriteria.none(), SortOption.NAME_ASC, userData));
    }

    /**
     * Verifies that search by task type.
     */
    @Test
    void searchByTaskType() {
        SearchQuery query = new SearchQuery(null, "image classification", null);
        List<CatalogItem> result = service.search(items, query);
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(i -> i.getId().equals("resnet")));
        assertTrue(result.stream().anyMatch(i -> i.getId().equals("imagenet")));
    }

    /**
     * Verifies that search by tags.
     */
    @Test
    void searchByTags() {
        SearchQuery query = new SearchQuery(null, null, Set.of("transformer"));
        List<CatalogItem> result = service.search(items, query);
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(i -> i.getId().equals("gpt4")));
        assertTrue(result.stream().anyMatch(i -> i.getId().equals("bert")));
    }

    /**
     * Verifies that search with empty query returns all.
     */
    @Test
    void searchWithEmptyQueryReturnsAll() {
        SearchQuery query = new SearchQuery();
        List<CatalogItem> result = service.search(items, query);
        assertEquals(5, result.size());
    }

    /**
     * Verifies that search with no match returns empty.
     */
    @Test
    void searchWithNoMatchReturnsEmpty() {
        SearchQuery query = new SearchQuery("nonexistent");
        List<CatalogItem> result = service.search(items, query);
        assertTrue(result.isEmpty());
    }

    /**
     * Verifies that search on empty list returns empty.
     */
    @Test
    void searchOnEmptyListReturnsEmpty() {
        SearchQuery query = new SearchQuery("GPT");
        List<CatalogItem> result = service.search(new ArrayList<>(), query);
        assertTrue(result.isEmpty());
    }

    /**
     * Verifies that search combines keyword and tags.
     */
    @Test
    void searchCombinesKeywordAndTags() {
        // keyword "language" matches gpt4 and bert by tags/description,
        // tag "llm" narrows to gpt4 only
        SearchQuery query = new SearchQuery("language", null, Set.of("llm"));
        List<CatalogItem> result = service.search(items, query);
        assertEquals(1, result.size());
        assertEquals("gpt4", result.get(0).getId());
    }

    // =============================================================
    // FILTER TESTS
    // =============================================================

    /**
     * Verifies that filter by category nlp.
     */
    @Test
    void filterByCategoryNLP() {
        FilterCriteria criteria = new FilterCriteria.Builder()
                .category(ItemCategory.NLP)
                .build();
        List<CatalogItem> result = service.filter(items, criteria, userData);
        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(i -> i.getCategory() == ItemCategory.NLP));
    }

    /**
     * Verifies that filter by modality.
     */
    @Test
    void filterByModality() {
        FilterCriteria criteria = new FilterCriteria.Builder()
                .modality("image")
                .build();
        List<CatalogItem> result = service.filter(items, criteria, userData);
        assertEquals(3, result.size());
        assertTrue(result.stream().noneMatch(i -> i.getId().equals("gpt4")));
        assertTrue(result.stream().noneMatch(i -> i.getId().equals("bert")));
    }

    /**
     * Verifies that filter by license.
     */
    @Test
    void filterByLicense() {
        FilterCriteria criteria = new FilterCriteria.Builder()
                .license("mit")
                .build();
        List<CatalogItem> result = service.filter(items, criteria, userData);
        assertEquals(1, result.size());
        assertEquals("resnet", result.get(0).getId());
    }

    /**
     * Verifies that filter by difficulty.
     */
    @Test
    void filterByDifficulty() {
        FilterCriteria criteria = new FilterCriteria.Builder()
                .difficulty(DifficultyLevel.INTERMEDIATE)
                .build();
        List<CatalogItem> result = service.filter(items, criteria, userData);
        assertEquals(3, result.size());
    }

    /**
     * Verifies that filter by year range.
     */
    @Test
    void filterByYearRange() {
        FilterCriteria criteria = new FilterCriteria.Builder()
                .minYear(2018)
                .maxYear(2023)
                .build();
        List<CatalogItem> result = service.filter(items, criteria, userData);
        assertEquals(3, result.size()); // gpt4(2023), bert(2018), diffusion(2022)
    }

    /**
     * Verifies that filter by min year only.
     */
    @Test
    void filterByMinYearOnly() {
        FilterCriteria criteria = new FilterCriteria.Builder()
                .minYear(2020)
                .build();
        List<CatalogItem> result = service.filter(items, criteria, userData);
        assertEquals(2, result.size()); // gpt4(2023), diffusion(2022)
    }

    /**
     * Verifies that filter by status.
     */
    @Test
    void filterByStatus() {
        userData.put("gpt4", new UserItemData("gpt4", "", ItemStatus.USEFUL, 0, Set.of()));
        userData.put("bert", new UserItemData("bert", "", ItemStatus.USEFUL, 0, Set.of()));
        FilterCriteria criteria = new FilterCriteria.Builder()
                .status(ItemStatus.USEFUL)
                .build();
        List<CatalogItem> result = service.filter(items, criteria, userData);
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(i -> i.getId().equals("gpt4")));
        assertTrue(result.stream().anyMatch(i -> i.getId().equals("bert")));
    }

    /**
     * Verifies that filter multiple criteria combined.
     */
    @Test
    void filterMultipleCriteriaCombined() {
        FilterCriteria criteria = new FilterCriteria.Builder()
                .category(ItemCategory.COMPUTER_VISION)
                .modality("image")
                .build();
        List<CatalogItem> result = service.filter(items, criteria, userData);
        assertEquals(2, result.size()); // resnet + imagenet
    }

    /**
     * Verifies that filter none returns all.
     */
    @Test
    void filterNoneReturnsAll() {
        FilterCriteria criteria = FilterCriteria.none();
        List<CatalogItem> result = service.filter(items, criteria, userData);
        assertEquals(5, result.size());
    }

    /**
     * Verifies that filter no match returns empty.
     */
    @Test
    void filterNoMatchReturnsEmpty() {
        FilterCriteria criteria = new FilterCriteria.Builder()
                .category(ItemCategory.AUDIO)
                .build();
        List<CatalogItem> result = service.filter(items, criteria, userData);
        assertTrue(result.isEmpty());
    }

    /**
     * Verifies that filter invalid year range throws.
     */
    @Test
    void filterInvalidYearRangeThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                new FilterCriteria.Builder().minYear(2025).maxYear(2020).build()
        );
    }

    // =============================================================
    // SORT TESTS
    // =============================================================

    /**
     * Verifies that sort by name asc.
     */
    @Test
    void sortByNameAsc() {
        List<CatalogItem> result = service.sort(items, SortOption.NAME_ASC, userData);
        assertEquals("bert", result.get(0).getId());       // BERT
        assertEquals("gpt4", result.get(1).getId());       // GPT-4
        assertEquals("imagenet", result.get(2).getId());   // ImageNet
        assertEquals("resnet", result.get(3).getId());     // ResNet-50
        assertEquals("diffusion", result.get(4).getId());  // Stable Diffusion
    }

    /**
     * Verifies that sort by year desc.
     */
    @Test
    void sortByYearDesc() {
        List<CatalogItem> result = service.sort(items, SortOption.YEAR_DESC, userData);
        assertEquals(2023, result.get(0).getReleaseYear());
        assertEquals(2022, result.get(1).getReleaseYear());
        assertEquals(2018, result.get(2).getReleaseYear());
        assertEquals(2015, result.get(3).getReleaseYear());
        assertEquals(2009, result.get(4).getReleaseYear());
    }

    /**
     * Verifies that sort by category asc.
     */
    @Test
    void sortByCategoryAsc() {
        List<CatalogItem> result = service.sort(items, SortOption.CATEGORY_ASC, userData);
        // Category (A → Z) must sort by label, independent of enum declaration order.
        assertEquals(List.of(ItemCategory.COMPUTER_VISION, ItemCategory.COMPUTER_VISION,
                ItemCategory.GENERATIVE, ItemCategory.NLP, ItemCategory.NLP),
                result.stream().map(CatalogItem::getCategory).toList());
    }

    /**
     * Verifies that sort by rating desc.
     */
    @Test
    void sortByRatingDesc() {
        userData.put("gpt4", new UserItemData("gpt4", "", null, 5, Set.of()));
        userData.put("bert", new UserItemData("bert", "", null, 3, Set.of()));
        userData.put("resnet", new UserItemData("resnet", "", null, 4, Set.of()));
        // imagenet and diffusion have no rating (default 0)
        List<CatalogItem> result = service.sort(items, SortOption.RATING_DESC, userData);
        assertEquals("gpt4", result.get(0).getId());    // rating 5
        assertEquals("resnet", result.get(1).getId());  // rating 4
        assertEquals("bert", result.get(2).getId());    // rating 3
    }

    /**
     * Verifies that sort does not mutate original list.
     */
    @Test
    void sortDoesNotMutateOriginalList() {
        List<CatalogItem> original = new ArrayList<>(items);
        service.sort(items, SortOption.NAME_ASC, userData);
        assertEquals(original, items);
    }

    /**
     * Verifies that sort empty list returns empty.
     */
    @Test
    void sortEmptyListReturnsEmpty() {
        List<CatalogItem> result = service.sort(new ArrayList<>(), SortOption.NAME_ASC, userData);
        assertTrue(result.isEmpty());
    }

    // =============================================================
    // applyView (combined search + filter + sort) TESTS
    // =============================================================

    /**
     * Verifies that apply view combines all steps.
     */
    @Test
    void applyViewCombinesAllSteps() {
        SearchQuery query = new SearchQuery("", "image classification", null);
        FilterCriteria criteria = new FilterCriteria.Builder()
                .modality("image")
                .build();
        List<CatalogItem> result = service.applyView(
                items, query, criteria, SortOption.YEAR_DESC, userData);
        assertEquals(2, result.size());
        // resnet(2015) and imagenet(2009), sorted year desc
        assertEquals("resnet", result.get(0).getId());
        assertEquals("imagenet", result.get(1).getId());
    }

    /**
     * Verifies that apply view with all empty returns all sorted.
     */
    @Test
    void applyViewWithAllEmptyReturnsAllSorted() {
        SearchQuery query = new SearchQuery();
        FilterCriteria criteria = FilterCriteria.none();
        List<CatalogItem> result = service.applyView(
                items, query, criteria, SortOption.NAME_ASC, userData);
        assertEquals(5, result.size());
        assertEquals("bert", result.get(0).getId());
    }
}
