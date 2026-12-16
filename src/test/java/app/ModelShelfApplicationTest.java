package app;

import model.Catalog;
import model.SavedList;
import model.ItemStatus;
import controllers.UserDataControllerImpl;
import repository.json.JsonCatalogRepository;
import repository.json.JsonUserDataRepository;
import service.UserDataService;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.json.JsonListRepository;
import views.swing.*;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** Exercise the actual application wiring on the EDT without displaying a window or touching personal data. */
class ModelShelfApplicationTest {
    @TempDir Path data;

    @Test
    void navigateSelectCompareSaveAndOpenRecommendation() throws Exception {
        withApp(app -> {
            var frame = app.window();
            var catalog = first(frame, CatalogPanel.class);
            assertTrue(catalog.isVisible());
            assertFalse(button(frame, "Detail").isEnabled());
            assertFalse(button(frame, "Remove Imported").isEnabled());
            assertFalse(button(frame, "Add To List").isEnabled());

            openRow(catalog, 0);
            assertTrue(first(frame, ItemDetailPanel.class).isVisible());
            click(frame, "Add To Compare");
            assertFalse(button(frame, "In comparison").isEnabled());
            click(frame, "Catalog");
            click(frame, "Detail");
            assertTrue(first(frame, ItemDetailPanel.class).isVisible());
            click(frame, "Catalog");
            openRow(catalog, 1);
            click(frame, "Add To Compare");
            click(frame, "Compare (2)");
            assertEquals(3, first(first(frame, ComparisonPanel.class), JTable.class).getColumnCount());

            click(frame, "Add To List");
            assertTrue(first(frame, ListPanel.class).isVisible());
            click(frame, "Save all lists");
            assertEquals(1, new JsonListRepository().loadLists(AppPaths.listsPath()).get(0).getEntries().size());
            click(frame, "Recommend");
            assertTrue(first(frame, RecommendationPanel.class).isVisible());
            click(frame, "View details");
            assertTrue(first(frame, ItemDetailPanel.class).isVisible());
            click(frame, "Statistics");
            var statistics = first(frame, StatisticsPanel.class);
            assertTrue(statistics.isVisible());
            assertEquals(3, first(statistics, JTabbedPane.class).getTabCount());
            click(frame, "Catalog");
            first(catalog, JTextField.class).setText("no-such-name-123");
            click(frame, "Search");
            click(frame, "Statistics");
            var scope = all(statistics).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                    .filter(combo -> "Full catalog".equals(combo.getItemAt(0))).findFirst().orElseThrow();
            scope.setSelectedIndex(1);
            assertFalse(first(statistics, JTabbedPane.class).isVisible());
            scope.setSelectedIndex(0);
            assertTrue(first(statistics, JTabbedPane.class).isVisible());
        });
    }

    @Test
    void statisticsAppliesPendingCatalogControlsAndKeepsScopeWhenReturning() throws Exception {
        withApp(app -> {
            var frame = app.window();
            var catalog = first(frame, CatalogPanel.class);
            var statistics = first(frame, StatisticsPanel.class);
            var search = first(catalog, JTextField.class);
            search.setText("BERT"); // No separate Search or Apply click.
            frame.showStatisticsView();
            var scope = all(statistics).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                    .filter(combo -> "Full catalog".equals(combo.getItemAt(0))).findFirst().orElseThrow();
            var breakdown = first(statistics, JTable.class);
            assertEquals(31, itemCount(breakdown));
            scope.setSelectedIndex(1);
            assertEquals(2, itemCount(breakdown));
            click(frame, "Edit filters");
            assertTrue(catalog.isVisible());
            search.setText("");
            var category = all(catalog).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                    .filter(combo -> combo.getItemCount() > 1 && "NLP".equals(combo.getItemAt(1)))
                    .findFirst().orElseThrow();
            category.setSelectedItem("AUDIO");
            click(frame, "Statistics");
            assertEquals(1, scope.getSelectedIndex());
            assertEquals(2, itemCount(breakdown));
            assertEquals("Speech recognition", breakdown.getValueAt(0, 0));
            scope.setSelectedIndex(0);
            assertEquals(31, itemCount(breakdown));
        });
    }

    private static int itemCount(JTable table) {
        int total = 0;
        for (int row = 0; row < table.getRowCount(); row++) {
            total += (int) table.getValueAt(row, 1);
        }
        return total;
    }

    @Test
    void listStatisticsShowUnsavedEditsWithoutChangingTheActiveList() throws Exception {
        withApp(app -> {
            var frame = app.window();
            var catalog = first(frame, CatalogPanel.class);
            var lists = first(frame, ListPanel.class);
            var statistics = first(frame, StatisticsPanel.class);
            var scope = all(statistics).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                    .filter(box -> "Full catalog".equals(box.getItemAt(0))).findFirst().orElseThrow();
            var table = first(statistics, JTable.class);
            openRow(catalog, 0);
            click(frame, "Add To List");
            click(lists, "View statistics");
            assertTrue(statistics.isVisible());
            assertEquals(4, scope.getSelectedIndex());
            assertEquals(1, itemCount(table));

            scope.setSelectedIndex(5);
            assertEquals(0, itemCount(table));
            click(frame, "Lists");
            assertEquals("Reading", ((SavedList) first(lists, JComboBox.class).getSelectedItem()).getName());
            click(frame, "Catalog");
            openRow(catalog, 1);
            click(frame, "Add To List");
            click(lists, "View statistics");
            assertEquals(4, scope.getSelectedIndex());
            assertEquals(2, itemCount(table));

            click(frame, "Lists");
            assertEquals("Reading", ((SavedList) first(lists, JComboBox.class).getSelectedItem()).getName());
            first(lists, JList.class).setSelectedIndex(1);
            click(lists, "Remove selected");
            click(frame, "Statistics");
            assertEquals(4, scope.getSelectedIndex());
            assertEquals(1, itemCount(table));
            assertTrue(new JsonListRepository().loadLists(AppPaths.listsPath()).get(0).getEntries().isEmpty());
        });
    }

    @Test
    void replacingImportsClearsActionTargetsAndPrunesComparison() throws Exception {
        withApp(app -> {
            var frame = app.window();
            Path examples = Path.of("src/main/resources/examples");
            Catalog csv = app.readCatalog(examples.resolve("catalog.import-demo.csv"));
            Catalog json = app.readCatalog(examples.resolve("catalog.import-demo.json"));
            assertEquals(2, ModelShelfApplication.merge(csv, json).getAllItems().size());
            app.applyImports(csv);
            var catalog = first(frame, CatalogPanel.class);
            first(catalog, JTextField.class).setText("User RAG Eval Suite");
            click(frame, "Search");
            openRow(catalog, 0);
            assertTrue(button(frame, "Remove Imported").isEnabled());
            click(frame, "Add To Compare");
            assertTrue(button(frame, "Compare (1)").isEnabled());
            app.applyImports(new Catalog(List.of()));
            assertTrue(catalog.isVisible());
            assertTrue(button(frame, "Compare (0)").isEnabled());
            assertFalse(button(frame, "Detail").isEnabled());
            assertFalse(button(frame, "Remove Imported").isEnabled());
            assertFalse(button(frame, "Add To List").isEnabled());
            assertEquals(0, first(catalog, JList.class).getModel().getSize());
        });
    }

    @Test
    void editDialogRetainsFailedDraftAndSavesAllFieldsOnRetry() throws Exception {
        withApp(app -> {
            var controller = new UserDataControllerImpl(new UserDataService(new JsonUserDataRepository()),
                    new JsonCatalogRepository().loadCatalog(AppPaths.catalogLocation()), Map.of());
            var dialog = new EditItemDialog(app.window(), controller, "glue");
            try {
                dialog.prefillData("Review this benchmark", 4, "IN_PROGRESS");
                dialog.prefillTags(Set.of("Test", "Baseline"));
                controller.setSavePath("classpath:read-only");
                click(dialog, "Save");
                assertTrue(dialog.isDisplayable());
                assertTrue(controller.getUserDataByItemId().isEmpty());
                controller.setSavePath(AppPaths.userDataPath());
                click(dialog, "Save");
                assertFalse(dialog.isDisplayable());
                var saved = new JsonUserDataRepository().loadUserData(AppPaths.userDataPath()).get("glue");
                assertEquals("Review this benchmark", saved.getNotes());
                assertEquals(4, saved.getPersonalRating());
                assertEquals(ItemStatus.IN_PROGRESS, saved.getStatus());
                assertEquals(Set.of("test", "baseline"), saved.getUserTags());
            } finally {
                dialog.dispose();
            }
        });
    }

    private void withApp(java.util.function.Consumer<ModelShelfApplication> scenario) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "A display is required for JFrame tests");
        SwingUtilities.invokeAndWait(() -> {
            String previous = System.getProperty("modelshelf.data.dir");
            System.setProperty("modelshelf.data.dir", data.toString());
            try {
                new JsonListRepository().saveLists(List.of(new SavedList("Reading"), new SavedList("Later")),
                        AppPaths.listsPath());
                var app = new ModelShelfApplication();
                try {
                    app.window().setSize(850, 620);
                    app.window().addNotify();
                    app.window().validate();
                    scenario.accept(app);
                } finally {
                    app.window().dispose();
                }
            } finally {
                if (previous == null) System.clearProperty("modelshelf.data.dir");
                else System.setProperty("modelshelf.data.dir", previous);
            }
        });
    }

    private static void openRow(CatalogPanel catalog, int index) {
        JList<?> list = first(catalog, JList.class);
        assertTrue(index < list.getModel().getSize());
        list.setSelectedIndex(index);
        list.getActionMap().get("openItem").actionPerformed(null);
    }

    private static void click(Container root, String name) {
        AbstractButton button = button(root, name);
        assertTrue(button.isEnabled(), name);
        button.doClick(0);
    }

    private static AbstractButton button(Container root, String name) {
        return all(root).filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
                .filter(b -> name.equals(b.getText())).findFirst().orElseThrow(() -> new AssertionError(name));
    }

    private static <T> T first(Container root, Class<T> type) {
        return all(root).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    private static Stream<Component> all(Component root) {
        return Stream.concat(Stream.of(root), root instanceof Container c
                ? Arrays.stream(c.getComponents()).flatMap(ModelShelfApplicationTest::all) : Stream.empty());
    }
}
