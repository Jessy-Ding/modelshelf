package views.swing;

import controllers.ListControllerImpl;
import model.Catalog;
import model.SavedList;
import model.SavedListEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.csv.CsvListExportRepository;
import repository.json.JsonListRepository;
import service.ListService;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ListPanelTest {
    @Test
    void freshStartDisablesInapplicableActionsAndEnablesSaveOnCreation() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var controller = controller(List.of());
            var panel = new ListPanel(controller);
            controller.setListPresenter(panel::displayList);
            assertFalse(button(panel, "Save all lists").isEnabled());
            assertFalse(button(panel, "Remove selected").isEnabled());
            assertFalse(button(panel, "Export CSV").isEnabled());
            controller.createNewList("Study");
            assertTrue(button(panel, "Save all lists").isEnabled());
            assertTrue(controller.hasUnsavedChanges());
        });
    }

    @Test
    void switchReorderOpenAndRemoveUseActualIdsEvenWithSeparatorInId(@TempDir Path dir) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SavedList first = new SavedList("First");
            SavedList second = new SavedList("Second");
            second.addEntry(new SavedListEntry("custom - id", "memo", 0));
            second.addEntry(new SavedListEntry("b", "", 1));
            var controller = controller(List.of(first, second));
            var panel = new ListPanel(controller);
            var opened = new AtomicReference<String>();
            panel.setOpenItemListener(opened::set);
            controller.setListPresenter(panel::displayList);
            var choices = (JComboBox<?>) components(panel).filter(JComboBox.class::isInstance).findFirst().orElseThrow();
            var rows = (JList<?>) components(panel).filter(JList.class::isInstance).findFirst().orElseThrow();
            choices.setSelectedIndex(1);
            assertSame(second, controller.getActiveList());
            rows.setSelectedIndex(0);
            button(panel, "Move down").doClick(0);
            assertEquals("memo", second.getEntries().get(1).getMemo());
            button(panel, "Open item").doClick(0);
            assertEquals("custom - id", opened.get());
            button(panel, "Remove selected").doClick(0);
            assertEquals(List.of(new SavedListEntry("b", "", 0)), second.getEntries());
            assertTrue(controller.hasUnsavedChanges());
            String path = dir.resolve("lists.json").toString();
            controller.setSavePath(path);
            controller.saveCurrentList();
            assertFalse(controller.hasUnsavedChanges());
            controller.loadList(path);
            choices.setSelectedIndex(1);
            assertEquals(second.getEntries(), controller.getActiveList().getEntries());
        });
    }

    @Test
    void cancelDeleteUndoAndSaveEmptyCollectionAreDistinctActions(@TempDir Path dir) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SavedList study = new SavedList("Study");
            study.addEntry(new SavedListEntry("sample", "keep me", 0));
            var controller = controller(List.of(study));
            String path = dir.resolve("lists.json").toString();
            controller.setSavePath(path);
            controller.saveCurrentList();
            var confirmed = new java.util.concurrent.atomic.AtomicBoolean(false);
            var panel = new ListPanel(controller) {
                @Override boolean confirmDelete(SavedList list) {
                    assertSame(study, list);
                    return confirmed.get();
                }
            };
            controller.setListPresenter(panel::displayList);
            panel.setStatisticsListener(id -> {});
            JButton delete = button(panel, "Delete list");
            JButton undo = button(panel, "Undo delete");
            JButton save = button(panel, "Save all lists");

            assertTrue(delete.isEnabled());
            assertFalse(button(panel, "Remove selected").isEnabled());
            delete.doClick(0);
            assertSame(study, controller.getActiveList());
            assertFalse(controller.hasUnsavedChanges());
            assertFalse(undo.isVisible());

            confirmed.set(true);
            delete.doClick(0);
            assertNull(controller.getActiveList());
            assertFalse(delete.isEnabled());
            assertFalse(button(panel, "View statistics").isEnabled());
            assertFalse(button(panel, "Export CSV").isEnabled());
            assertTrue(save.isEnabled());
            assertTrue(undo.isVisible());
            assertEquals(1, new JsonListRepository().loadLists(path).size());
            undo.doClick(0);
            assertSame(study, controller.getActiveList());
            assertFalse(controller.hasUnsavedChanges());
            assertTrue(button(panel, "View statistics").isEnabled());
            assertFalse(undo.isVisible());

            delete.doClick(0);
            save.doClick(0);
            assertTrue(new JsonListRepository().loadLists(path).isEmpty());
            assertFalse(undo.isVisible());
            assertFalse(save.isEnabled());
            assertTrue(button(panel, "New list").isEnabled());
        });
    }

    @Test
    void importedListsWithMatchingNamesCanBeDeletedAndRestoredIndependently() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var first = new SavedList("Reading");
            var second = new SavedList("Reading");
            var controller = controller(List.of(first, second));
            var panel = new ListPanel(controller) {
                @Override boolean confirmDelete(SavedList list) {
                    assertSame(second, list);
                    return true;
                }
            };
            controller.setListPresenter(panel::displayList);
            var chooser = (JComboBox<?>) components(panel).filter(JComboBox.class::isInstance).findFirst().orElseThrow();
            chooser.setSelectedIndex(1);
            button(panel, "Delete list").doClick(0);
            assertEquals(List.of(first), controller.getSavedLists());
            button(panel, "Undo delete").doClick(0);
            assertEquals(List.of(first, second), controller.getSavedLists());
            assertEquals("Reading", second.getName());
            assertSame(second, chooser.getSelectedItem());
            assertFalse(controller.hasUnsavedChanges());
        });
    }

    private static ListControllerImpl controller(List<SavedList> lists) {
        return new ListControllerImpl(new ListService(new JsonListRepository(), new CsvListExportRepository()),
                new Catalog(List.of()), Map.of(), lists);
    }

    private static JButton button(Container root, String text) {
        return components(root).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(b -> text.equals(b.getText())).findFirst().orElseThrow();
    }

    private static Stream<Component> components(Component root) {
        return Stream.concat(Stream.of(root), root instanceof Container c
                ? Arrays.stream(c.getComponents()).flatMap(ListPanelTest::components) : Stream.empty());
    }
}
