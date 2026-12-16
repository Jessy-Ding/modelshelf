package service;

import model.Catalog;
import model.CatalogItem;
import model.ItemStatus;
import model.UserItemData;
import repository.UserDataRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

    /**
     * Coordinates updates to per-item user data.
     */
public class UserDataService {

    private final UserDataRepository repository;

    /**
     * Creates a user-data service.
     *
     * @param repository persistence repository
     */
    public UserDataService(UserDataRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
    }

    /**
     * Loads all user data and filters out references missing from the catalog.
     *
     * @param path load location
     * @param catalog catalog used to validate item IDs
     * @return filtered user data plus warnings
     */
    public LoadReport<Map<String, UserItemData>> loadAll(String path, Catalog catalog) {
        Map<String, UserItemData> loaded = new HashMap<>(repository.loadUserData(path));
        if (catalog == null) {
            return new LoadReport<>(loaded, java.util.List.of());
        }
        Set<String> knownIds = new HashSet<>();
        for (CatalogItem item : catalog.getAllItems()) {
            knownIds.add(item.getId());
        }
        Map<String, UserItemData> filtered = new HashMap<>();
        java.util.List<LoadWarning> warnings = new ArrayList<>();
        for (Map.Entry<String, UserItemData> entry : loaded.entrySet()) {
            if (knownIds.contains(entry.getKey())) {
                filtered.put(entry.getKey(), entry.getValue());
            } else {
                warnings.add(LoadWarning.missingUserDataReference(entry.getKey()));
            }
        }
        return new LoadReport<>(filtered, warnings);
    }

    /**
     * Saves user data after validating item IDs against the catalog.
     *
     * @param userDataByItemId user data keyed by item ID
     * @param catalog catalog used to validate item IDs
     * @param path save location
     */
    public void saveAll(Map<String, UserItemData> userDataByItemId, Catalog catalog, String path) {
        repository.saveUserData(validateKnownItems(userDataByItemId, catalog), path);
    }

    /**
     * Updates notes for a single item and returns a copied map.
     *
     * @param current current user data map
     * @param catalog catalog used to validate the item ID
     * @param itemId target item ID
     * @param notes updated notes
     * @return updated user data map
     */
    public Map<String, UserItemData> updateNotes(Map<String, UserItemData> current, Catalog catalog, String itemId, String notes) {
        return mutate(current, catalog, itemId, data -> data.updateNotes(notes));
    }

    /**
     * Updates status for a single item and returns a copied map.
     *
     * @param current current user data map
     * @param catalog catalog used to validate the item ID
     * @param itemId target item ID
     * @param status updated status
     * @return updated user data map
     */
    public Map<String, UserItemData> updateStatus(Map<String, UserItemData> current, Catalog catalog, String itemId, ItemStatus status) {
        return mutate(current, catalog, itemId, data -> data.updateStatus(status));
    }

    /**
     * Updates rating for a single item and returns a copied map.
     *
     * @param current current user data map
     * @param catalog catalog used to validate the item ID
     * @param itemId target item ID
     * @param rating updated rating
     * @return updated user data map
     */
    public Map<String, UserItemData> updateRating(Map<String, UserItemData> current, Catalog catalog, String itemId, int rating) {
        return mutate(current, catalog, itemId, data -> data.updateRating(rating));
    }

    /**
     * Replaces tags for a single item and returns a copied map.
     *
     * @param current current user data map
     * @param catalog catalog used to validate the item ID
     * @param itemId target item ID
     * @param tags updated tags
     * @return updated user data map
     */
    public Map<String, UserItemData> replaceTags(Map<String, UserItemData> current, Catalog catalog, String itemId, Set<String> tags) {
        return mutate(current, catalog, itemId, data -> data.replaceUserTags(tags));
    }

    /**
     * Applies a single mutation to one item's user-data record, creating a default record
     * first when the item does not yet have stored user data.
     *
     * @param current current user-data map
     * @param catalog catalog used to validate item IDs
     * @param itemId item ID being mutated
     * @param update mutation callback applied to the resolved record
     * @return copied map containing the updated record
     */
    private Map<String, UserItemData> mutate(Map<String, UserItemData> current, Catalog catalog,
                                             String itemId, Consumer<UserItemData> update) {
        validateKnownItemId(catalog, itemId);
        Map<String, UserItemData> copy = new HashMap<>(current == null ? Map.of() : current);
        UserItemData previous = copy.get(itemId);
        UserItemData data = previous == null
                ? new UserItemData(itemId, "", ItemStatus.TO_EXPLORE, 0, Set.of())
                : new UserItemData(itemId, previous.getNotes(), previous.getStatus(),
                        previous.getPersonalRating(), previous.getUserTags());
        update.accept(data);
        copy.put(itemId, data);
        return copy;
    }

    /**
     * Validates every stored item ID before persistence so stale references are rejected early.
     *
     * @param userDataByItemId candidate user-data map
     * @param catalog catalog used to validate item IDs
     * @return copied map once validation succeeds
     */
    private Map<String, UserItemData> validateKnownItems(Map<String, UserItemData> userDataByItemId, Catalog catalog) {
        Map<String, UserItemData> safeData = new HashMap<>(userDataByItemId == null ? Map.of() : userDataByItemId);
        if (catalog == null) {
            return safeData;
        }
        for (String itemId : safeData.keySet()) {
            validateKnownItemId(catalog, itemId);
        }
        return safeData;
    }

    /**
     * Ensures that a referenced item ID exists in the current catalog snapshot.
     *
     * @param catalog catalog used for validation
     * @param itemId item ID to validate
     */
    private void validateKnownItemId(Catalog catalog, String itemId) {
        if (catalog == null) {
            return;
        }
        if (catalog.findById(itemId).isEmpty()) {
            throw new IllegalArgumentException("Unknown catalog item id: " + itemId);
        }
    }
}
