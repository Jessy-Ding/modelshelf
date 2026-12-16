package repository.json;

import app.AppPaths;
import model.Catalog;
import model.CatalogFieldRules;
import model.CatalogItem;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests Catalog Resource Contract behavior.
 */
class CatalogResourceContractTest {

    private final JsonCatalogRepository repository = new JsonCatalogRepository();

    /**
     * Verifies that bundled catalog follows the documented field rules.
     */
    @Test
    void seededCatalogMatchesFieldRules() {
        Catalog catalog = repository.loadCatalog(AppPaths.catalogLocation());
        Set<String> ids = new HashSet<>();
        assertFalse(catalog.getAllItems().isEmpty());
        for (CatalogItem item : catalog.getAllItems()) {
            assertTrue(ids.add(item.getId()), "Duplicate id: " + item.getId());
            assertFalse(item.getName().isBlank());
            assertFalse(item.getTaskType().isBlank());
            assertTrue(CatalogFieldRules.isAllowedModality(item.getModality()), "Unexpected modality: " + item.getModality());
            assertTrue(CatalogFieldRules.isAllowedLicense(item.getLicense()), "Unexpected license: " + item.getLicense());
            assertTrue(CatalogFieldRules.isAllowedTaskType(item.getTaskType()), "Unexpected taskType: " + item.getTaskType());
            assertTrue(item.getTags().stream().allMatch(tag -> tag.equals(tag.trim().toLowerCase())),
                    "Tags must be normalized lower-case for item: " + item.getId());
        }
    }
}
