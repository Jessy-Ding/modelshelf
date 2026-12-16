package service;

import model.Catalog;
import model.CatalogItem;
import model.SavedList;
import model.SavedListEntry;
import model.UserItemData;
import repository.ListExportRepository;
import repository.ListRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Handles list workflow while delegating persistence to the repository.
 */
public class ListService {

    private final ListRepository listRepository;
    private final ListExportRepository listExportRepository;

    /**
     * Creates a list service.
     *
     * @param listRepository repository for saved lists
     * @param listExportRepository repository for exported list files
     */
    public ListService(ListRepository listRepository, ListExportRepository listExportRepository) {
        this.listRepository = Objects.requireNonNull(listRepository, "listRepository must not be null");
        this.listExportRepository = Objects.requireNonNull(listExportRepository, "listExportRepository must not be null");
    }

    /**
     * Creates a new saved list.
     *
     * @param name list name
     * @return created saved list
     */
    public SavedList createList(String name) {
        return new SavedList(name);
    }

    /**
     * Creates a new saved list after checking for duplicate names.
     *
     * @param name list name
     * @param existingLists lists to validate against
     * @return created saved list
     */
    public SavedList createList(String name, List<SavedList> existingLists) {
        String normalizedName = name == null ? "" : name.trim();
        boolean duplicate = existingLists != null && existingLists.stream()
                .anyMatch(existing -> existing.getName().equalsIgnoreCase(normalizedName));
        if (duplicate) {
            throw new IllegalArgumentException("List name must be unique: " + normalizedName);
        }
        return new SavedList(normalizedName);
    }

    /**
     * Adds a catalog item to the given saved list.
     *
     * @param list target list
     * @param catalog catalog used to validate the item ID
     * @param itemId item ID to add
     */
    public void addItem(SavedList list, Catalog catalog, String itemId) {
        validateKnownItemId(catalog, itemId);
        list.addEntry(new SavedListEntry(itemId, "", list.getEntries().size()));
    }

    /**
     * Removes a catalog item from the given saved list.
     *
     * @param list target list
     * @param itemId item ID to remove
     */
    public void removeItem(SavedList list, String itemId) {
        list.removeEntry(itemId);
    }

    /**
     * Loads saved lists from persistence.
     *
     * @param path load location
     * @return loaded saved lists
     */
    public List<SavedList> loadLists(String path) {
        return listRepository.loadLists(path);
    }

    /**
     * Loads saved lists and reports references that no longer exist in the catalog.
     *
     * @param path load location
     * @param catalog catalog used to validate saved entries
     * @return loaded lists plus warnings
     */
    public LoadReport<List<SavedList>> loadLists(String path, Catalog catalog) {
        List<SavedList> lists = listRepository.loadLists(path);
        List<LoadWarning> warnings = new ArrayList<>();
        if (catalog == null) {
            return new LoadReport<>(lists, warnings);
        }
        Set<String> knownIds = new HashSet<>();
        for (CatalogItem item : catalog.getAllItems()) {
            knownIds.add(item.getId());
        }
        for (SavedList list : lists) {
            for (SavedListEntry entry : list.getEntries()) {
                if (!knownIds.contains(entry.getItemId())) {
                    warnings.add(LoadWarning.missingListReference(list.getName(), entry.getItemId()));
                }
            }
        }
        return new LoadReport<>(lists, warnings);
    }

    /**
     * Saves the provided lists.
     *
     * @param lists lists to persist
     * @param path save location
     */
    public void saveLists(List<SavedList> lists, String path) {
        listRepository.saveLists(lists, path);
    }

    /**
     * Exports a saved list to CSV.
     *
     * @param list list to export
     * @param catalog catalog used to resolve metadata
     * @param userDataByItemId user data to include
     * @param path export destination
     */
    public void exportListToCsv(SavedList list, Catalog catalog, Map<String, UserItemData> userDataByItemId, String path) {
        listExportRepository.exportList(list, catalog, userDataByItemId, path);
    }

    /**
     * Builds display labels for the entries of a saved list.
     *
     * @param list list to describe
     * @param catalog catalog used to resolve item names
     * @return ordered entry descriptions
     */
    public List<String> describeEntries(SavedList list, Catalog catalog) {
        List<String> descriptions = new ArrayList<>();
        for (SavedListEntry entry : list.getEntries()) {
            String itemName = catalog.findById(entry.getItemId())
                    .map(item -> item.getName())
                    .orElse(entry.getItemId() + " (missing from catalog)");
            descriptions.add((entry.getRank() + 1) + ". " + itemName);
        }
        return descriptions;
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
