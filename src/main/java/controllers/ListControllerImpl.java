package controllers;

import model.Catalog;
import model.SavedList;
import model.UserItemData;
import service.ListService;
import service.LoadReport;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Stateful list workflow controller used by the Swing layer.
 */
public class ListControllerImpl implements ListController {

    private final ListService listService;
    private Catalog catalog;
    private Map<String, UserItemData> userDataByItemId;
    private List<SavedList> savedLists;
    private SavedList activeList;
    private boolean dirty;
    private String selectedItemId;
    private String savePath;
    private String exportPath;
    private BiConsumer<String, List<String>> listPresenter;

    /**
     * Creates a list controller with no initial state.
     *
     * @param listService list workflow service
     */
    public ListControllerImpl(ListService listService) {
        this(listService, null, Map.of(), List.of());
    }

    /**
     * Creates a list controller with explicit initial state.
     *
     * @param listService list workflow service
     * @param catalog catalog used to resolve item names
     * @param userDataByItemId user data keyed by item ID
     * @param savedLists initial saved lists
     */
    public ListControllerImpl(ListService listService,
                              Catalog catalog,
                              Map<String, UserItemData> userDataByItemId,
                              List<SavedList> savedLists) {
        this.listService = Objects.requireNonNull(listService, "listService must not be null");
        this.catalog = catalog;
        this.userDataByItemId = userDataByItemId == null ? Map.of() : Map.copyOf(userDataByItemId);
        this.savedLists = savedLists == null ? List.of() : List.copyOf(savedLists);
        this.activeList = this.savedLists.isEmpty() ? null : this.savedLists.get(0);
        this.exportPath = null;
        this.listPresenter = (ignoredName, ignoredItems) -> { };
    }

    /**
     * Creates and activates a new saved list.
     *
     * @param listName new list name
     */
    @Override
    public void createNewList(String listName) {
        SavedList newList = listService.createList(listName, savedLists);
        activeList = newList;
        savedLists = appendOrReplace(savedLists, newList);
        dirty = true;
        refreshView();
    }

    /** Adds the currently selected item to the active list. */
    @Override
    public void addSelectedItemToList() {
        SavedList list = requireActiveList();
        if (selectedItemId == null || selectedItemId.isBlank()) {
            throw new IllegalStateException("No item is currently selected");
        }
        if (list.containsItem(selectedItemId)) {
            throw new IllegalArgumentException("Already in " + list.getName() + ".");
        }
        listService.addItem(list, catalog, selectedItemId);
        dirty = true;
        refreshView();
    }

    /**
     * Removes an item from the active list.
     *
     * @param itemId item ID to remove
     */
    @Override
    public void removeSelectedItemFromList(String itemId) {
        SavedList list = requireActiveList();
        listService.removeItem(list, itemId);
        dirty = true;
        refreshView();
    }

    /** Saves the current set of lists to the configured path. */
    @Override
    public void saveCurrentList() {
        SavedList list = requireActiveList();
        if (savePath == null || savePath.isBlank()) {
            throw new IllegalStateException("savePath must be configured before saving");
        }
        savedLists = appendOrReplace(savedLists, list);
        listService.saveLists(savedLists, savePath);
        dirty = false;
        refreshView();
    }

    /**
     * Loads lists from persistence and activates the first list if present.
     *
     * @param filePath source file path
     */
    @Override
    public void loadList(String filePath) {
        LoadReport<List<SavedList>> report = catalog == null
                ? new LoadReport<>(listService.loadLists(filePath), List.of())
                : listService.loadLists(filePath, catalog);
        savedLists = List.copyOf(report.getData());
        dirty = false;
        activeList = savedLists.isEmpty() ? null : savedLists.get(0);
        refreshView();
    }

    /** Exports the active list to CSV at the configured export path. */
    @Override
    public void exportCurrentListToCsv() {
        SavedList list = requireActiveList();
        if (exportPath == null || exportPath.isBlank()) {
            throw new IllegalStateException("exportPath must be configured before exporting");
        }
        listService.exportListToCsv(list, catalog, userDataByItemId, exportPath);
    }

    /** @param catalog catalog used to resolve item labels */
    public void setCatalog(Catalog catalog) {
        this.catalog = catalog;
        refreshView();
    }

    @Override
    public boolean hasUnsavedChanges() {
        return dirty;
    }

    @Override
    public void moveEntry(String itemId, int position) {
        requireActiveList().moveEntry(itemId, position);
        dirty = true;
        refreshView();
    }

    @Override
    public void exportToCsv(String path) {
        listService.exportListToCsv(requireActiveList(), catalog, userDataByItemId, path);
    }

    /** @param userDataByItemId user data keyed by item ID */
    public void setUserDataByItemId(Map<String, UserItemData> userDataByItemId) {
        this.userDataByItemId = userDataByItemId == null ? Map.of() : Map.copyOf(userDataByItemId);
    }

    /** @param selectedItemId currently selected catalog item ID */
    public void setSelectedItemId(String selectedItemId) {
        this.selectedItemId = selectedItemId;
    }

    /** @param savePath filesystem path used for persistence */
    public void setSavePath(String savePath) {
        this.savePath = savePath;
    }

    /** @param exportPath filesystem path used for CSV export */
    public void setExportPath(String exportPath) {
        this.exportPath = exportPath;
    }

    /**
     * Sets the presenter used for the active list view.
     *
     * @param listPresenter presenter callback
     */
    public void setListPresenter(BiConsumer<String, List<String>> listPresenter) {
        this.listPresenter = listPresenter == null ? (ignoredName, ignoredItems) -> { } : listPresenter;
        refreshView();
    }

    /** @return saved lists tracked by this controller */
    public List<SavedList> getSavedLists() {
        return List.copyOf(savedLists);
    }

    /** @return active list or {@code null} */
    public SavedList getActiveList() {
        return activeList;
    }

    /** @return user data keyed by item ID */
    public Map<String, UserItemData> getUserDataByItemId() {
        return Map.copyOf(userDataByItemId);
    }

    /**
     * Activates the list with the given ID.
     *
     * @param listId list ID to activate
     */
    public void setActiveList(String listId) {
        this.activeList = savedLists.stream()
                .filter(list -> list.getId().equals(listId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown list id: " + listId));
        refreshView();
    }

    /**
     * Renders the active list through the configured presenter, or an empty state when
     * no list is currently active.
     */
    private void refreshView() {
        if (activeList == null) {
            listPresenter.accept("None", List.of());
            return;
        }
        List<String> entries = activeList.getEntries().stream()
                .map(entry -> entry.getItemId() + " - " + catalogLabel(entry.getItemId()))
                .toList();
        listPresenter.accept(activeList.getName(), entries);
    }

    /**
     * Resolves the display label for a catalog item referenced by a saved-list entry.
     *
     * @param itemId catalog item ID
     * @return item name when available, otherwise the raw item ID
     */
    private String catalogLabel(String itemId) {
        if (catalog == null) {
            return itemId;
        }
        return catalog.findById(itemId)
                .map(model.CatalogItem::getName)
                .orElse("(missing from catalog)");
    }

    /**
     * Returns the active list or throws when list operations are attempted without one.
     *
     * @return active list
     */
    private SavedList requireActiveList() {
        if (activeList == null) {
            throw new IllegalStateException("No active list is selected");
        }
        return activeList;
    }

    /**
     * Replaces the matching list in the tracked collection or appends it when it is new.
     *
     * @param existingLists current saved lists
     * @param updatedList list instance to insert
     * @return updated immutable list snapshot
     */
    private List<SavedList> appendOrReplace(List<SavedList> existingLists, SavedList updatedList) {
        java.util.ArrayList<SavedList> updated = new java.util.ArrayList<>();
        boolean replaced = false;
        for (SavedList existing : existingLists) {
            if (existing.getId().equals(updatedList.getId())) {
                updated.add(updatedList);
                replaced = true;
            } else {
                updated.add(existing);
            }
        }
        if (!replaced) {
            updated.add(updatedList);
        }
        return List.copyOf(updated);
    }
}
