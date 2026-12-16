package model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests Catalog behavior.
 */
class CatalogTest {

    /**
     * Verifies that duplicate ids are rejected.
     */
    @Test
    void duplicateIdsAreRejected() {
        CatalogItem first = item("bert");
        CatalogItem second = item("bert");

        assertThrows(IllegalArgumentException.class, () -> new Catalog(List.of(first, second)));
    }

    /**
     * Verifies that find by id returns existing item.
     */
    @Test
    void findByIdReturnsExistingItem() {
        Catalog catalog = new Catalog(List.of(item("bert")));

        assertTrue(catalog.findById("bert").isPresent());
        assertEquals("bert", catalog.getById("bert").getId());
    }

    /**
     * Verifies that unknown id throws on get by id.
     */
    @Test
    void unknownIdThrowsOnGetById() {
        Catalog catalog = new Catalog(List.of(item("bert")));

        assertThrows(IllegalArgumentException.class, () -> catalog.getById("missing"));
    }

    /**
     * Verifies that null catalog elements are rejected clearly.
     */
    @Test
    void nullCatalogElementsAreRejectedClearly() {
        assertThrows(IllegalArgumentException.class, () -> new Catalog(java.util.Arrays.asList(item("bert"), null)));
    }

    /**
     * Creates a catalog-item fixture for the current test scenario.
     * @param id input used by this helper method
     * @return value produced by this helper method
     */
    private CatalogItem item(String id) {
        return new CatalogItem.Builder()
                .id(id)
                .name(id.toUpperCase())
                .assetType(AssetType.MODEL)
                .category(ItemCategory.NLP)
                .taskType("TEXT_CLASSIFICATION")
                .modality("TEXT")
                .license("MIT")
                .difficulty(DifficultyLevel.INTERMEDIATE)
                .releaseYear(2020)
                .tags(Set.of("nlp"))
                .build();
    }
}
