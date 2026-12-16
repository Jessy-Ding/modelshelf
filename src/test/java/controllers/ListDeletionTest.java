package controllers;

import model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.csv.CsvListExportRepository;
import repository.json.JsonListRepository;
import service.ListService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ListDeletionTest {
    @TempDir Path directory;

    @Test
    void deletingMiddleSelectsNextAndDeletingLastSelectsPreviousWithoutChangingOtherData() {
        var controller = controller(list("first"), list("middle"), list("last"));
        controller.saveCurrentList();
        var shown = new AtomicReference<String>();
        controller.setListPresenter((name, entries) -> shown.set(name));
        controller.setActiveList("middle");
        controller.deleteActiveList();

        assertEquals("last", controller.getActiveList().getId());
        assertEquals("last", shown.get());
        assertEquals(List.of("first", "last"), ids(controller));
        assertTrue(controller.hasUnsavedChanges());
        assertEquals(List.of("first", "middle", "last"), ids(reload()));

        controller.saveCurrentList();
        assertFalse(controller.hasUnsavedChanges());
        var saved = reload();
        assertEquals(List.of("first", "last"), ids(saved));
        assertEquals("first memo", saved.getSavedLists().get(0).getEntries().get(0).getMemo());
        assertEquals("last memo", saved.getSavedLists().get(1).getEntries().get(0).getMemo());

        controller.deleteActiveList();
        assertEquals("first", controller.getActiveList().getId());
        assertEquals("first", shown.get());
        assertTrue(controller.hasUnsavedChanges());
        controller.saveCurrentList();
        assertEquals(List.of("first"), ids(reload()));
        assertPersonalData(controller);
    }

    @Test
    void deletingOnlyListCanBeSavedReloadedAndRecreated() {
        var controller = controller(list("Study"));
        controller.saveCurrentList();
        var shown = new AtomicReference<List<String>>();
        controller.setListPresenter((name, entries) -> shown.set(entries));
        assertEquals(1, shown.get().size());

        controller.deleteActiveList();
        assertNull(controller.getActiveList());
        assertTrue(controller.getSavedLists().isEmpty());
        assertTrue(shown.get().isEmpty());
        assertTrue(controller.hasUnsavedChanges());
        assertEquals(List.of("Study"), ids(reload()));
        assertPersonalData(controller);

        controller.saveCurrentList();
        assertFalse(controller.hasUnsavedChanges());
        assertTrue(Files.isRegularFile(directory.resolve("lists.json")));
        var reopened = reload();
        assertNull(reopened.getActiveList());
        assertTrue(reopened.getSavedLists().isEmpty());
        assertFalse(reopened.hasUnsavedChanges());
        assertThrows(IllegalStateException.class, reopened::deleteActiveList);
        assertFalse(reopened.hasUnsavedChanges());

        reopened.createNewList("Study");
        assertTrue(reopened.hasUnsavedChanges());
        assertTrue(reopened.getActiveList().getEntries().isEmpty());
        reopened.setSelectedItemId("bert");
        reopened.addSelectedItemToList();
        reopened.saveCurrentList();
        var replacement = reload().getActiveList();
        assertEquals("Study", replacement.getName());
        assertNotEquals("Study", replacement.getId());
        assertTrue(replacement.containsItem("bert"));
    }

    @Test
    void failedSaveAfterDeletingLastListKeepsPendingChangeForRetry() {
        var controller = controller(list("Study"));
        controller.saveCurrentList();
        controller.deleteActiveList();
        controller.setSavePath(null);
        assertThrows(IllegalStateException.class, controller::saveCurrentList);
        assertTrue(controller.hasUnsavedChanges());
        assertEquals(List.of("Study"), ids(reload()));
        controller.setSavePath(directory.resolve("lists.json").toString());
        controller.saveCurrentList();
        assertFalse(controller.hasUnsavedChanges());
        assertTrue(ids(reload()).isEmpty());
    }

    @Test
    void consecutiveDeletesUndoInReverseOrderWithOriginalMembershipAndPosition() {
        var controller = controller(list("first"), list("middle"), list("last"));
        controller.setActiveList("middle");
        controller.deleteActiveList();
        controller.deleteActiveList();
        assertEquals("last", controller.lastDeletedList().getId());
        controller.undoDeleteList();
        assertEquals(List.of("first", "last"), ids(controller));
        assertTrue(controller.hasUnsavedChanges());
        controller.undoDeleteList();
        assertEquals(List.of("first", "middle", "last"), ids(controller));
        assertEquals("middle", controller.getActiveList().getId());
        assertEquals("middle memo", controller.getActiveList().getEntries().get(0).getMemo());
        assertFalse(controller.hasUnsavedChanges());
        assertNull(controller.lastDeletedList());
    }

    @Test
    void undoPreservesNewListWithReusedNameAndOtherEdits() {
        var controller = controller(list("Reading"));
        controller.deleteActiveList();
        controller.createNewList("Reading");
        String newId = controller.getActiveList().getId();
        controller.undoDeleteList();
        assertEquals(List.of("Reading", newId), ids(controller));
        assertTrue(controller.getActiveList().containsItem("bert"));
        assertNotEquals("Reading", controller.getActiveList().getName());
        assertEquals("Reading", controller.getSavedLists().get(1).getName());
        assertTrue(controller.hasUnsavedChanges());
    }

    @Test
    void failedWriteKeepsUndoButLoadingOrSavingSuccessfullyClearsIt() {
        var controller = controller(list("Reading"));
        controller.saveCurrentList();
        controller.deleteActiveList();
        controller.setSavePath(directory.resolve("lists.json/blocked.json").toString());
        assertThrows(repository.RepositoryException.class, controller::saveCurrentList);
        assertNotNull(controller.lastDeletedList());
        controller.loadList(directory.resolve("lists.json").toString());
        assertNull(controller.lastDeletedList());
        controller.deleteActiveList();
        controller.setSavePath(directory.resolve("lists.json").toString());
        controller.saveCurrentList();
        assertNull(controller.lastDeletedList());
        assertThrows(IllegalStateException.class, controller::undoDeleteList);
    }

    private ListControllerImpl controller(SavedList... lists) {
        var item = new CatalogItem.Builder().id("bert").name("BERT").assetType(AssetType.MODEL)
                .category(ItemCategory.NLP).taskType("TEXT_CLASSIFICATION").modality("TEXT")
                .difficulty(DifficultyLevel.BEGINNER).license("OPEN").releaseYear(2018).build();
        var data = new UserItemData("bert", "Personal note", ItemStatus.USEFUL, 5, Set.of("important"));
        var controller = new ListControllerImpl(new ListService(new JsonListRepository(),
                new CsvListExportRepository()), new Catalog(List.of(item)), Map.of("bert", data), List.of(lists));
        controller.setSavePath(directory.resolve("lists.json").toString());
        return controller;
    }

    private ListControllerImpl reload() {
        var reopened = controller();
        reopened.loadList(directory.resolve("lists.json").toString());
        return reopened;
    }

    private static SavedList list(String id) {
        return new SavedList(id, id, List.of(new SavedListEntry("bert", id + " memo", 0)));
    }

    private static List<String> ids(ListControllerImpl controller) {
        return controller.getSavedLists().stream().map(SavedList::getId).toList();
    }

    private static void assertPersonalData(ListControllerImpl controller) {
        var data = controller.getUserDataByItemId().get("bert");
        assertNotNull(data);
        assertEquals("Personal note", data.getNotes());
        assertEquals(5, data.getPersonalRating());
        assertEquals(ItemStatus.USEFUL, data.getStatus());
        assertEquals(Set.of("important"), data.getUserTags());
    }
}
