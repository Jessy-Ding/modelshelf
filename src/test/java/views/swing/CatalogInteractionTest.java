package views.swing;

import controllers.CatalogControllerImpl;
import controllers.ComparisonControllerImpl;
import model.*;
import org.junit.jupiter.api.Test;
import service.CatalogService;
import service.ComparisonService;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CatalogInteractionTest {
    private final CatalogItem beta = item("beta", "Beta", "https://example.org/beta");
    private final CatalogItem alpha = item("alpha", "Alpha", "file:///tmp/no");
    private final UserItemData saved = new UserItemData("beta", "Study this example",
            ItemStatus.USEFUL, 5, Set.of("reading"));

    @Test
    void searchEnterApplyAndClearCombineAllControlsAndRefreshAfterEditing() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CatalogControllerImpl controller = new CatalogControllerImpl(new CatalogService(),
                    List.of(beta, alpha), Map.of("beta", saved));
            CatalogPanel panel = new CatalogPanel(controller);
            controller.setResultsPresenter(panel::displayResults);
            controller.initializeCatalog();
            layout(panel, 820, 440);
            JButton apply = button(panel, "Apply");
            Rectangle bounds = SwingUtilities.convertRectangle(apply.getParent(), apply.getBounds(), panel);
            assertTrue(bounds.width > 0 && bounds.height > 0 && panel.getBounds().contains(bounds));
            JList<?> list = find(panel, JList.class);
            JTextField search = find(panel, JTextField.class);
            assertEquals("alpha", list.getModel().getElementAt(0));
            assertVisibleRow(list, 0, "Alpha");

            search.setText("text classification");
            combo(panel, "Status").setSelectedItem("USEFUL");
            button(panel, "Search").doClick(0);
            assertEquals(1, list.getModel().getSize());
            assertEquals("beta", list.getModel().getElementAt(0));
            assertVisibleRow(list, 0, "5/5");

            search.setText("no match");
            apply.doClick(0);
            assertEquals(0, list.getModel().getSize());
            search.setText("reading");
            search.postActionEvent();
            assertEquals(1, list.getModel().getSize());

            button(panel, "Clear").doClick(0);
            assertEquals("", search.getText());
            assertEquals(2, list.getModel().getSize());
            combo(panel, "Sort by").setSelectedItem(SortOption.RATING_DESC);
            apply.doClick(0);
            assertEquals("beta", list.getModel().getElementAt(0));
            controller.setUserData(Map.of("alpha", new UserItemData("alpha", "", ItemStatus.USEFUL, 5, Set.of())));
            assertEquals("alpha", list.getModel().getElementAt(0));
        });
    }

    @Test
    void sameResultCanReopenByClickOrKeyboardAndBlankSpaceDoesNothing() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CatalogControllerImpl controller = new CatalogControllerImpl(new CatalogService(),
                    List.of(beta, alpha), Map.of());
            CatalogPanel panel = new CatalogPanel(controller);
            List<String> opened = new ArrayList<>();
            controller.setResultsPresenter(panel::displayResults);
            controller.setSelectionPresenter((item, data) -> opened.add(item.getId()));
            controller.search("alpha");
            layout(panel, 820, 440);
            JList<?> list = find(panel, JList.class);
            list.setSelectedIndex(0);
            click(list, 4);
            click(list, 4);
            click(list, list.getCellBounds(0, 0).height + 5);
            Object enter = list.getInputMap().get(KeyStroke.getKeyStroke("ENTER"));
            list.getActionMap().get(enter).actionPerformed(null);
            assertEquals(List.of("alpha", "alpha", "alpha"), opened);
            panel.highlightItem("beta");
            assertTrue(list.isSelectionEmpty());
            controller.selectItem("beta"); // Other panels can open an item outside the filter.
            assertEquals("beta", opened.get(3));
        });
    }

    @Test
    void comparisonControlsFollowSelectionAndEditedFields() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ComparisonControllerImpl controller = new ComparisonControllerImpl(new ComparisonService(),
                    new Catalog(List.of(beta, alpha)), Map.of());
            ComparisonPanel panel = new ComparisonPanel(controller);
            controller.setSelectionPresenter(panel::updateSelection);
            controller.setComparisonDetailsPresenter(panel::displayDetails);
            layout(panel, 820, 440);
            JCheckBox differences = find(panel, JCheckBox.class);
            JButton remove = button(panel, "Remove");
            JButton clear = button(panel, "Clear All");
            assertFalse(clear.isEnabled());
            controller.addItemToComparison("beta");
            assertFalse(differences.isEnabled());
            assertFalse(remove.isEnabled());
            controller.addItemToComparison("alpha");
            assertTrue(differences.isEnabled());
            JTable table = find(panel, JTable.class);
            int total = table.getRowCount();
            differences.doClick(0);
            assertEquals(3, table.getRowCount()); // Name and ID differ, as does source.
            differences.doClick(0);
            assertEquals(total, table.getRowCount());
            assertEquals(3, table.getColumnCount());
            assertFalse(table.isCellEditable(0, 1));
            assertEquals("Unrated", cell(table, "Rating"));
            controller.setUserData(Map.of("beta", saved));
            assertEquals("5/5", cell(table, "Rating"));
            assertEquals(ItemStatus.USEFUL, cell(table, "Status"));
            assertEquals("reading", cell(table, "User Tags"));
            assertEquals(saved.getNotes(), cell(table, "Notes"));

            find(panel, JList.class).setSelectedIndex(0);
            remove.doClick(0);
            assertEquals(List.of("alpha"), controller.getSelection().getItemIds());
            assertEquals(0, table.getRowCount());
            assertFalse(differences.isEnabled());
            clear.doClick(0);
            assertFalse(clear.isEnabled());
            assertTrue(controller.getSelection().isEmpty());
        });
    }

    @Test
    void detailActionsRequireASelectionAndOnlyWebSourcesCanOpen() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ItemDetailPanel panel = new ItemDetailPanel();
            AtomicInteger edits = new AtomicInteger();
            panel.setEditListener(edits::incrementAndGet);
            JButton edit = button(panel, "Edit Notes/Rating");
            JButton open = button(panel, "Open Source");
            assertFalse(edit.isEnabled());
            panel.displayItem(alpha, null);
            assertFalse(open.isEnabled());
            panel.displayItem(beta, saved);
            layout(panel, 1100, 640);
            assertTrue(open.isEnabled());
            assertTrue(open.getHeight() <= open.getPreferredSize().height + 3);
            assertTrue(components(panel).anyMatch(c -> c instanceof JTextField field
                    && field.getToolTipText() != null && field.getToolTipText().contains("reading")));
            edit.doClick(0);
            panel.clearDetails();
            assertFalse(open.isEnabled());
            edit.doClick(0);
            assertEquals(1, edits.get());
        });
    }

    private static CatalogItem item(String id, String name, String source) {
        return new CatalogItem.Builder().id(id).name(name).assetType(AssetType.MODEL)
                .category(ItemCategory.NLP).taskType("TEXT_CLASSIFICATION").modality("TEXT")
                .license("MIT").difficulty(DifficultyLevel.BEGINNER).releaseYear(2020)
                .sourceLink(source).build();
    }

    private static Object cell(JTable table, String field) {
        for (int row = 0; row < table.getRowCount(); row++) {
            if (field.equals(table.getValueAt(row, 0))) {
                return table.getValueAt(row, 1);
            }
        }
        throw new AssertionError("Missing row " + field);
    }

    private static <T> void assertVisibleRow(JList<T> list, int index, String text) {
        T value = list.getModel().getElementAt(index);
        Component row = list.getCellRenderer().getListCellRendererComponent(list, value, index, false, false);
        row.setBounds(list.getCellBounds(index, index));
        row.validate();
        assertTrue(components(row).anyMatch(c -> c instanceof JLabel label
                && text.equals(label.getText()) && label.getWidth() > 0 && label.getHeight() > 0));
    }

    private static void click(JList<?> list, int y) {
        list.dispatchEvent(new MouseEvent(list, MouseEvent.MOUSE_CLICKED, 0, 0,
                5, y, 1, false, MouseEvent.BUTTON1));
    }

    private static Stream<Component> components(Component component) {
        if (component instanceof Container container) {
            return Stream.concat(Stream.of(component),
                    Arrays.stream(container.getComponents()).flatMap(CatalogInteractionTest::components));
        }
        return Stream.of(component);
    }

    private static void layout(Container panel, int width, int height) {
        panel.setSize(width, height);
        components(panel).forEach(Component::doLayout);
    }

    private static <T> T find(Container panel, Class<T> type) {
        return components(panel).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    private static JButton button(Container panel, String name) {
        return components(panel).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(button -> name.equals(button.getText())).findFirst().orElseThrow();
    }

    private static JComboBox<?> combo(Container panel, String name) {
        JLabel label = components(panel).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .filter(candidate -> name.equals(candidate.getText())).findFirst().orElseThrow();
        return (JComboBox<?>) label.getLabelFor();
    }
}
