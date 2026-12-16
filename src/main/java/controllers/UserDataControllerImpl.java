package controllers;

import model.Catalog;
import model.ItemStatus;
import model.UserItemData;
import service.UserDataService;

import java.util.HashMap;
import java.util.Locale;
import java.util.Set;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Controller for editing and persisting per-item user data.
 */
public class UserDataControllerImpl implements UserDataController {

    private final UserDataService userDataService;
    private Catalog catalog;
    private Map<String, UserItemData> userDataByItemId;
    private String savePath;
    private Consumer<UserItemData> editPresenter;

    /**
     * Creates a user-data controller with no initial state.
     *
     * @param userDataService service used to mutate and persist user data
     */
    public UserDataControllerImpl(UserDataService userDataService) {
        this(userDataService, null, Map.of());
    }

    /**
     * Creates a user-data controller with explicit initial state.
     *
     * @param userDataService service used to mutate and persist user data
     * @param catalog catalog used to validate item IDs
     * @param userDataByItemId initial user data keyed by item ID
     */
    public UserDataControllerImpl(UserDataService userDataService,
                                  Catalog catalog,
                                  Map<String, UserItemData> userDataByItemId) {
        this.userDataService = Objects.requireNonNull(userDataService, "userDataService must not be null");
        this.catalog = catalog;
        this.userDataByItemId = userDataByItemId == null ? Map.of() : Map.copyOf(userDataByItemId);
        this.editPresenter = ignored -> { };
    }

    /**
     * Saves edited user data for a single item.
     *
     * @param itemId item ID being edited
     * @param notes updated notes
     * @param rating updated rating
     * @param status updated status name
     */
    @Override
    public void saveItemData(String itemId, String notes, int rating, String status) {
        UserItemData previous = userDataByItemId.get(itemId);
        saveItemData(itemId, notes, rating, status, previous == null ? Set.of() : previous.getUserTags());
    }

    @Override
    public void saveItemData(String itemId, String notes, int rating, String status, Set<String> tags) {
        ItemStatus parsedStatus = ItemStatus.valueOf(status == null ? "" : status.trim().toUpperCase(Locale.ROOT));
        if (catalog != null) {
            catalog.getById(itemId);
        }
        // Publish a new object only after all validation and the disk write succeed.
        Map<String, UserItemData> updated = new HashMap<>(userDataByItemId);
        updated.put(itemId, new UserItemData(itemId, notes, parsedStatus, rating, tags));
        if (savePath != null && !savePath.isBlank()) {
            // Preserve notes for temporarily unavailable imports across saves and restarts.
            userDataService.saveAll(updated, null, savePath);
        }
        userDataByItemId = Map.copyOf(updated);
    }

    /**
     * Loads user data for a single item and sends it to the edit presenter.
     *
     * @param itemId item ID to load
     */
    @Override
    public void loadItemDataForEdit(String itemId) {
        UserItemData data = userDataByItemId.getOrDefault(
                itemId,
                new UserItemData(itemId, "", ItemStatus.TO_EXPLORE, 0, Set.of()));
        editPresenter.accept(data);
    }

    /**
     * Loads all persisted user data.
     *
     * @param path source file path
     */
    public void loadAll(String path) {
        userDataByItemId = Map.copyOf(userDataService.loadAll(path, null).getData());
    }

    /** @param catalog catalog used to validate item IDs */
    public void setCatalog(Catalog catalog) {
        this.catalog = catalog;
    }

    /** @param savePath filesystem path used for persistence */
    public void setSavePath(String savePath) {
        this.savePath = savePath;
    }

    /** @param userDataByItemId user data keyed by item ID */
    public void setUserDataByItemId(Map<String, UserItemData> userDataByItemId) {
        this.userDataByItemId = userDataByItemId == null ? Map.of() : Map.copyOf(userDataByItemId);
    }

    /** @return current user data keyed by item ID */
    public Map<String, UserItemData> getUserDataByItemId() {
        if (catalog == null) {
            return userDataByItemId;
        }
        Map<String, UserItemData> visible = new HashMap<>(userDataByItemId);
        visible.keySet().removeIf(id -> catalog.findById(id).isEmpty());
        return Map.copyOf(visible);
    }

    /**
     * Sets the presenter used to prefill the edit dialog.
     *
     * @param editPresenter presenter callback
     */
    public void setEditPresenter(Consumer<UserItemData> editPresenter) {
        this.editPresenter = editPresenter == null ? ignored -> { } : editPresenter;
    }
}
