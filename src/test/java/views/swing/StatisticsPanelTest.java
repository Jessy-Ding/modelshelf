package views.swing;

import controllers.StatisticsControllerImpl;
import model.*;
import org.junit.jupiter.api.Test;
import service.StatisticsService;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class StatisticsPanelTest {
    @Test
    void scopeAndRefreshUseLiveResultsAndNeverShowStaleRows() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var all = List.of(item("a", 2001), item("b", 2023));
            var filtered = new AtomicReference<>(List.of(all.get(0)));
            var controller = new StatisticsControllerImpl(new StatisticsService(), all, Map.of(
                    "b", new UserItemData("b", "", ItemStatus.USEFUL, 4, Set.of())));
            controller.setCurrentResultsSupplier(filtered::get);
            var panel = new StatisticsPanel(controller);
            controller.setStatisticsPresenter(panel::displayStatistics);
            controller.refreshStatistics();

            var scope = scopeSelector(panel);
            var table = find(panel, JTable.class);
            assertEquals(2, table.getRowCount());
            scope.setSelectedIndex(1);
            assertEquals(1, table.getRowCount());
            assertEquals(100.0, table.getValueAt(0, 2));
            assertEquals(0, table.getValueAt(0, 3));
            assertNull(table.getValueAt(0, 4));

            var refresh = components(panel).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .filter(b -> "Refresh".equals(b.getText())).findFirst().orElseThrow();
            filtered.set(List.of());
            refresh.doClick(0);
            assertEquals(0, table.getRowCount());
            assertFalse(find(panel, JTabbedPane.class).isVisible());
            filtered.set(List.of(all.get(1)));
            refresh.doClick(0);
            assertTrue(find(panel, JTabbedPane.class).isVisible());
            assertEquals(4.0, table.getValueAt(0, 4));
            scope.setSelectedIndex(0);
            assertEquals(2, table.getRowCount());
        });
    }

    @Test
    void matchingAllItemsIsExplainedAndTheNoticeClearsWhenFiltersNarrow() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var a = item("a", 2001);
            var b = item("b", 2023);
            var results = new AtomicReference<>(List.of(b, a)); // A different sort still matches all items.
            var controller = new StatisticsControllerImpl(new StatisticsService(), List.of(a, b), Map.of());
            controller.setCurrentResultsSupplier(results::get);
            var panel = new StatisticsPanel(controller);
            controller.setStatisticsPresenter(panel::displayStatistics);
            controller.refreshStatistics();

            var scope = scopeSelector(panel);
            var table = find(panel, JTable.class);
            assertEquals("Full catalog", scope.getSelectedItem());
            scope.setSelectedIndex(1);
            assertEquals("Current search & filters", scope.getSelectedItem());
            assertTrue(showsAllItemsNotice(panel));
            assertEquals(2, table.getRowCount());
            assertEquals(50.0, table.getValueAt(0, 2));

            results.set(List.of(a));
            controller.refreshStatistics();
            assertFalse(showsAllItemsNotice(panel));
            assertEquals(1, table.getRowCount());
            assertEquals(100.0, table.getValueAt(0, 2));
            scope.setSelectedIndex(0);
            assertEquals(2, table.getRowCount());
        });
    }

    @Test
    void ratingScopesPartitionTheCatalogAndFollowEditsEvenWithAnActiveSearch() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var all = List.of(item("a", 2001), item("b", 2015), item("c", 2023));
            var rated = new UserItemData("a", "", ItemStatus.USEFUL, 1, Set.of());
            var unrated = new UserItemData("b", "", ItemStatus.IN_PROGRESS, 0, Set.of());
            var controller = new StatisticsControllerImpl(new StatisticsService(), all,
                    Map.of("a", rated, "b", unrated));
            controller.setCurrentResultsSupplier(() -> List.of(all.get(1)));
            var panel = new StatisticsPanel(controller);
            controller.setStatisticsPresenter(panel::displayStatistics);
            controller.refreshStatistics();

            var scope = scopeSelector(panel);
            var table = find(panel, JTable.class);
            assertEquals(4, scope.getItemCount());
            assertEquals("Rated only", scope.getItemAt(2));
            assertEquals("Unrated only", scope.getItemAt(3));
            scope.setSelectedIndex(2);
            assertEquals(1, table.getRowCount());
            assertEquals(100.0, table.getValueAt(0, 2));
            assertEquals(1.0, table.getValueAt(0, 4));

            scope.setSelectedIndex(3);
            assertEquals(2, table.getRowCount());
            assertEquals(1, controller.getCurrentStatistics().getTrackedItemCount());
            for (int row = 0; row < 2; row++) {
                assertEquals(50.0, table.getValueAt(row, 2));
                assertEquals(0, table.getValueAt(row, 3));
                assertNull(table.getValueAt(row, 4));
            }
            controller.setUserData(Map.of("a", rated,
                    "b", new UserItemData("b", "", ItemStatus.IN_PROGRESS, 5, Set.of())));
            controller.refreshStatistics();
            assertEquals(3, scope.getSelectedIndex());
            assertEquals(1, table.getRowCount());
            assertEquals(0, controller.getCurrentStatistics().getTrackedItemCount());
            assertEquals(100.0, table.getValueAt(0, 2));
            scope.setSelectedIndex(2);
            assertEquals(2, table.getRowCount());
            assertEquals(3.0, controller.getCurrentStatistics().getAverageRating());
            controller.setUserData(Map.of());
            controller.refreshStatistics();
            assertEquals(0, table.getRowCount());
            assertFalse(find(panel, JTabbedPane.class).isVisible());
            scope.setSelectedIndex(3);
            assertEquals(3, table.getRowCount());
            assertTrue(find(panel, JTabbedPane.class).isVisible());
        });
    }

    private static JComboBox<?> scopeSelector(StatisticsPanel panel) {
        return components(panel).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                .filter(box -> "Full catalog".equals(box.getItemAt(0))).findFirst().orElseThrow();
    }

    private static boolean showsAllItemsNotice(StatisticsPanel panel) {
        return components(panel).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(Component::isVisible)
                .anyMatch(label -> label.getText() != null && label.getText().toLowerCase(Locale.ROOT).contains("all items"));
    }

    @Test
    void chartsAndEveryBreakdownRenderWithSparseYearsAndUnratedItems() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var panel = new StatisticsPanel(() -> {});
            var items = List.of(item("c", 1), item("a", Integer.MAX_VALUE), item("b", 2021));
            panel.displayStatistics(new StatisticsService().buildSummary(items, Map.of()));
            var tabs = find(panel, JTabbedPane.class);
            var dimensions = components(panel).filter(JComboBox.class::isInstance).map(JComboBox.class::cast)
                    .filter(box -> box.getItemAt(0) instanceof StatisticsSummary.Dimension).findFirst().orElseThrow();
            var table = find(panel, JTable.class);
            var image = new BufferedImage(850, 470, BufferedImage.TYPE_INT_RGB);
            panel.setSize(image.getWidth(), image.getHeight());
            Graphics2D g = image.createGraphics();
            try {
                for (int tab = 0; tab < tabs.getTabCount(); tab++) {
                    tabs.setSelectedIndex(tab);
                    components(panel).filter(Container.class::isInstance).forEach(Component::doLayout);
                    panel.printAll(g);
                }
            } finally {
                g.dispose();
            }
            for (int i = 0; i < dimensions.getItemCount(); i++) {
                dimensions.setSelectedIndex(i);
                double share = 0;
                for (int j = 0; j < table.getRowCount(); j++) {
                    share += (Double) table.getValueAt(j, 2);
                    assertNull(table.getValueAt(j, 4));
                }
                assertEquals(100.0, share, 1e-9);
            }
            dimensions.setSelectedItem(StatisticsSummary.Dimension.RELEASE_YEAR);
            table.getRowSorter().toggleSortOrder(0);
            assertEquals(1, table.getValueAt(0, 0));
            assertEquals(2021, table.getValueAt(1, 0));
        });
    }

    private static CatalogItem item(String id, int year) {
        return new CatalogItem.Builder().id(id).name(id).assetType(AssetType.MODEL)
                .category(ItemCategory.NLP).taskType("TASK_" + id).modality("TEXT")
                .difficulty(DifficultyLevel.BEGINNER).releaseYear(year).license("OPEN").build();
    }

    private static <T> T find(Container panel, Class<T> type) {
        return components(panel).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    private static Stream<Component> components(Component root) {
        return root instanceof Container parent
                ? Stream.concat(Stream.of(root), Arrays.stream(parent.getComponents()).flatMap(StatisticsPanelTest::components))
                : Stream.of(root);
    }
}
