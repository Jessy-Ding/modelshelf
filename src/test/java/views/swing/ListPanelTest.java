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
