package repository;

import model.UserItemData;

import java.util.Map;

/**
 * Loads and saves per-item user data.
 */
public interface UserDataRepository {
    /**
     * Loads user data from the given location.
     *
     * @param path repository-specific location
     * @return user data keyed by catalog item ID
     */
    Map<String, UserItemData> loadUserData(String path);

    /**
     * Persists user data to the given location.
     *
     * @param userDataByItemId user data keyed by catalog item ID
     * @param path repository-specific location
     */
    void saveUserData(Map<String, UserItemData> userDataByItemId, String path);
}
