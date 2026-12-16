package model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable catalog aggregate containing all shared catalog items.
 */
public class Catalog {

    private final List<CatalogItem> items;
    private final Map<String, CatalogItem> itemsById;

    /**
     * Creates a catalog from the provided items.
     *
     * @param items catalog items to index by ID
     */
    public Catalog(List<CatalogItem> items) {
        Objects.requireNonNull(items, "items must not be null");
        for (CatalogItem item : items) {
            if (item == null) {
                throw new IllegalArgumentException("catalog items must not contain null elements");
            }
        }
        this.items = List.copyOf(items);
        this.itemsById = new LinkedHashMap<>();
        for (CatalogItem item : this.items) {
            CatalogItem previous = this.itemsById.put(item.getId(), item);
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate catalog item id: " + item.getId());
            }
        }
    }

    /**
     * Returns all catalog items in insertion order.
     *
     * @return copy of all catalog items
     */
    public List<CatalogItem> getAllItems() {
        return new ArrayList<>(items);
    }

    /**
     * Resolves a catalog item by ID.
     *
     * @param itemId item identifier
     * @return matching catalog item
     */
    public CatalogItem getById(String itemId) {
        CatalogItem item = itemsById.get(itemId);
        if (item == null) {
            throw new IllegalArgumentException("Unknown catalog item id: " + itemId);
        }
        return item;
    }

    /**
     * Finds a catalog item by ID.
     *
     * @param itemId item identifier
     * @return optional containing the item when found
     */
    public Optional<CatalogItem> findById(String itemId) {
        return Optional.ofNullable(itemsById.get(itemId));
    }
}
