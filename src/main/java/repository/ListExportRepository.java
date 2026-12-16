package repository;

import model.Catalog;
import model.SavedList;
import model.UserItemData;

import java.util.Map;

/**
 * Exports saved lists into external shareable formats.
 */
public interface ListExportRepository {
    /**
     * Exports a saved list.
     *
     * @param list list to export
     * @param catalog catalog used to resolve item metadata
     * @param userDataByItemId user data to enrich export rows
     * @param path export destination
     */
    void exportList(SavedList list, Catalog catalog, Map<String, UserItemData> userDataByItemId, String path);
}
