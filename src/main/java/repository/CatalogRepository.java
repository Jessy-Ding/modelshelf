package repository;

import model.Catalog;

/**
 * Loads catalog reference data from a persistence source.
 */
public interface CatalogRepository {
    /**
     * Loads a catalog from the given location.
     *
     * @param path repository-specific location
     * @return loaded catalog
     */
    Catalog loadCatalog(String path);
}
