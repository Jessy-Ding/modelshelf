package controllers;

import model.Catalog;
import model.ItemStatus;
import model.UserItemData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.RepositoryException;
import repository.json.JsonCatalogRepository;
import repository.json.JsonUserDataRepository;
import service.UserDataService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserDataPersistenceTest {
    private final Catalog seed = new JsonCatalogRepository().loadCatalog("classpath:seed/catalog.json");
    private final UserDataService service = new UserDataService(new JsonUserDataRepository());

    @Test
    void failedEditPreservesThePreviousSnapshot(@TempDir Path dir) throws Exception {
        var previous = new UserItemData("glue", "memo", ItemStatus.USEFUL, 5, Set.of("test"));
        var controller = new UserDataControllerImpl(service, seed, Map.of("glue", previous));
        Path file = Files.writeString(dir.resolve("not-a-directory"), "original");
        controller.setSavePath(file.resolve("data.json").toString());
        assertThrows(RepositoryException.class,
                () -> controller.saveItemData("glue", "changed", 1, "archived", Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> controller.saveItemData("glue", "changed", 9, "archived"));
        assertEquals("memo", controller.getUserDataByItemId().get("glue").getNotes());
        assertEquals(5, previous.getPersonalRating());
        assertEquals("original", Files.readString(file));
        var updated = service.updateNotes(Map.of("glue", previous), seed, "glue", "new");
        assertEquals("new", updated.get("glue").getNotes());
        assertEquals("memo", previous.getNotes());
    }

    @Test
    void missingItemsAreHiddenAndRestoredOnReimportAcrossRestarts(@TempDir Path dir) {
        String path = dir.resolve("user.json").toString();
        var controller = new UserDataControllerImpl(service, seed, Map.of());
        controller.setSavePath(path);
        controller.saveItemData("glue", "memo", 5, "useful", Set.of("  TEST "));
        Catalog reduced = new Catalog(List.of(seed.getById("gpt2")));
        controller.setCatalog(reduced);
        assertTrue(controller.getUserDataByItemId().isEmpty());
        controller.saveItemData("gpt2", "first", 4, "in_progress");
        var restarted = new UserDataControllerImpl(service, reduced, Map.of());
        restarted.setSavePath(path);
        restarted.loadAll(path);
        restarted.saveItemData("gpt2", "second", 3, "to_explore");
        assertEquals(Set.of("gpt2"), restarted.getUserDataByItemId().keySet());
        restarted.setCatalog(seed);
        UserItemData restored = restarted.getUserDataByItemId().get("glue");
        assertEquals("memo", restored.getNotes());
        assertEquals(Set.of("test"), restored.getUserTags());
        assertEquals(5, restored.getPersonalRating());
        assertThrows(IllegalArgumentException.class,
                () -> restarted.saveItemData("unknown", "missing", 0, "to_explore"));
    }
}
