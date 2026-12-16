package repository;

import model.SavedList;

import java.util.List;

/**
 * Loads and saves user-managed saved lists.
 */
public interface ListRepository {
    /**
     * Loads all saved lists from the given location.
     *
     * @param path repository-specific location
     * @return loaded saved lists
     */
    List<SavedList> loadLists(String path);

    /**
     * Persists saved lists to the given location.
     *
     * @param lists lists to save
     * @param path repository-specific location
     */
    void saveLists(List<SavedList> lists, String path);
}
