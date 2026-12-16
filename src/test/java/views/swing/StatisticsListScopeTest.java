package views.swing;

import controllers.StatisticsControllerImpl;
import model.*;
import org.junit.jupiter.api.Test;
import service.StatisticsService;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class StatisticsListScopeTest {
    @Test
    void overlappingListsUseTheirOwnMembershipAndIgnoreSearchAndMissingReferences() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var dashboard = new Dashboard(list("one", "Study", "a", "b", "missing"),
                    list("two", "Projects", "b", "c"), list("empty", "Later"));
            assertEquals(7, dashboard.scope.getItemCount());
            dashboard.select(1);
            dashboard.expectItems("TASK_C");

            dashboard.select(4);
            dashboard.expectItems("TASK_A", "TASK_B");
            assertEquals(2, dashboard.summary.getRatedItemCount());
            assertEquals(3.0, dashboard.summary.getAverageRating());
            dashboard.select(5);
            dashboard.expectItems("TASK_B", "TASK_C");
            assertEquals(1, dashboard.summary.getRatedItemCount());
            assertEquals(5.0, dashboard.summary.getAverageRating());

            dashboard.select(6);
            dashboard.expectItems();
            dashboard.select(0);
            dashboard.expectItems("TASK_A", "TASK_B", "TASK_C");
        });
    }

    @Test
    void refreshingFollowsListIdThroughRenamesReorderingAndMembershipChanges() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var other = list("other", "Projects", "c");
            var dashboard = new Dashboard(list("selected", "Study", "a"), other);
            dashboard.select(4);
            dashboard.expectItems("TASK_A");

            // New instances simulate reopening the list store after edits.
            var renamed = list("selected", "Reading", "b", "c");
            dashboard.refreshWith(other, renamed);
            assertEquals(5, dashboard.scope.getSelectedIndex());
            dashboard.expectItems("TASK_B", "TASK_C");

            renamed.removeEntry("b");
            renamed.removeEntry("c");
            dashboard.refreshWith(other, renamed);
            assertEquals(5, dashboard.scope.getSelectedIndex());
            dashboard.expectItems();

            renamed.addEntry(new SavedListEntry("a", "", 0));
            dashboard.refreshWith(renamed, other);
            assertEquals(4, dashboard.scope.getSelectedIndex());
            dashboard.expectItems("TASK_A");
            assertEquals(1.0, dashboard.summary.getAverageRating());
        });
    }

    @Test
    void losingTheSelectedListResetsToFullCatalogEvenWhenItsNameIsReused() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var dashboard = new Dashboard(list("old", "Study", "a"));
            dashboard.select(4);
            dashboard.expectItems("TASK_A");

            dashboard.refreshWith(list("new", "Study", "b"));
            assertEquals(0, dashboard.scope.getSelectedIndex());
            dashboard.expectItems("TASK_A", "TASK_B", "TASK_C");
            dashboard.select(4);
            dashboard.expectItems("TASK_B");

            dashboard.refreshWith();
            assertEquals(4, dashboard.scope.getItemCount());
            assertEquals(0, dashboard.scope.getSelectedIndex());
            dashboard.expectItems("TASK_A", "TASK_B", "TASK_C");
            dashboard.refreshWith(list("third", "More", "missing"));
            dashboard.select(4);
            dashboard.expectItems();
            dashboard.select(1);
            dashboard.expectItems("TASK_C");
        });
    }

    private static final class Dashboard {
        private final StatisticsControllerImpl controller;
        private final JComboBox<?> scope;
        private final JTable table;
        private final JTabbedPane tabs;
        private List<SavedList> lists;
        private StatisticsSummary summary;

        Dashboard(SavedList... initial) {
            lists = List.of(initial);
            List<CatalogItem> items = List.of(item("a"), item("b"), item("c"));
            controller = new StatisticsControllerImpl(new StatisticsService(), items, Map.of(
                    "a", new UserItemData("a", "", ItemStatus.IN_PROGRESS, 1, Set.of()),
                    "b", new UserItemData("b", "", ItemStatus.USEFUL, 5, Set.of()),
                    "missing", new UserItemData("missing", "", ItemStatus.ARCHIVED, 2, Set.of())));
            controller.setCurrentResultsSupplier(() -> List.of(items.get(2)));
            controller.setSavedListsSupplier(() -> lists);
            var panel = new StatisticsPanel(controller);
            controller.setStatisticsPresenter(value -> {
                summary = value;
                panel.displayStatistics(value);
            });
            controller.refreshStatistics();
            scope = components(panel).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                    .filter(box -> !(box.getItemAt(0) instanceof StatisticsSummary.Dimension))
                    .findFirst().orElseThrow();
            table = components(panel).filter(JTable.class::isInstance).map(JTable.class::cast)
                    .findFirst().orElseThrow();
            tabs = components(panel).filter(JTabbedPane.class::isInstance).map(JTabbedPane.class::cast)
                    .findFirst().orElseThrow();
        }

        void select(int index) {
            scope.setSelectedIndex(index);
            assertEquals(index, scope.getSelectedIndex());
        }

        void refreshWith(SavedList... updated) {
            lists = List.of(updated);
            controller.refreshStatistics();
        }

        void expectItems(String... tasks) {
            assertEquals(Set.of(tasks), summary.getCountsByTaskType().keySet());
            assertEquals(tasks.length, summary.getTotalItemCount());
            assertEquals(tasks.length, table.getRowCount());
            assertEquals(tasks.length > 0, tabs.isVisible());
            for (int row = 0; row < table.getRowCount(); row++) {
                assertEquals(100.0 / tasks.length, (Double) table.getValueAt(row, 2), 1e-9);
            }
        }
    }

    private static SavedList list(String id, String name, String... items) {
        SavedList list = new SavedList(id, name, List.of());
        for (String item : items) {
            list.addEntry(new SavedListEntry(item, "", 0));
        }
        return list;
    }

    private static CatalogItem item(String id) {
        return new CatalogItem.Builder().id(id).name(id).assetType(AssetType.MODEL)
                .category(ItemCategory.NLP).taskType("TASK_" + id.toUpperCase(java.util.Locale.ROOT))
                .modality("TEXT").difficulty(DifficultyLevel.BEGINNER).releaseYear(2023).license("OPEN").build();
    }

    private static Stream<Component> components(Component root) {
        return root instanceof Container parent
                ? Stream.concat(Stream.of(root), Arrays.stream(parent.getComponents()).flatMap(StatisticsListScopeTest::components))
                : Stream.of(root);
    }
}
