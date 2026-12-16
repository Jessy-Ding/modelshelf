package service;

import model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Service for preparing side-by-side comparison data.
 * Resolves item IDs from the catalog and validates minimum selection requirements.
 *
 * Comparison rules
 * - Comparison selection is separate from the active saved list
 * - At least 2 items are required for a useful comparison
 * - Up to 4 items supported
 * - Items compared across: name, assetType, category, taskType, modality,
 *   license, organization, releaseYear, difficulty, sizeLabel, personalRating,
 *   status, tags, impactNote, and notes
 */
public class ComparisonService {

    /**
     * Builds a list of CatalogItems for comparison from the current selection.
     * Only items still present in the catalog are included.
     *
     * @param selection the current comparison selection
     * @param catalog   the full catalog to look up items
     * @param userData  user-specific data for each item
     * @return list of CatalogItems in the same order as the selection
     * @throws IllegalArgumentException if fewer than 2 valid items are resolved
     */
    public List<CatalogItem> buildComparison(ComparisonSelection selection,
                                             Catalog catalog,
                                             Map<String, UserItemData> userData) {
        if (selection == null || selection.isEmpty()) {
            throw new IllegalArgumentException("Open an item and choose Add To Compare. Select 2–4 items.");
        }

        List<CatalogItem> result = new ArrayList<>();
        for (String itemId : selection.getItemIds()) {
            catalog.findById(itemId).ifPresent(result::add);
        }

        if (result.size() < 2) {
            throw new IllegalArgumentException(
                    "Select at least two items to compare. Currently selected: " + result.size());
        }

        return result;
    }
}
