package views.swing;

import controllers.ComparisonController;
import model.CatalogItem;
import model.UserItemData;
import views.ComparisonView;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Side-by-side catalog and personal fields for up to four selected assets. */
public class ComparisonPanel extends JPanel implements ComparisonView {

    private final DefaultListModel<String> selectionModel = new DefaultListModel<>();
    private final JList<String> selectionList = new JList<>(selectionModel);
    private final JCheckBox differencesOnly = new JCheckBox("Differences only");
    private final JButton removeButton = new JButton("Remove");
    private final JButton clearButton = new JButton("Clear All");
    private final JLabel statusLabel = new JLabel();
    private final DefaultTableModel model = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final WrappedCell cell = new WrappedCell();

    public ComparisonPanel(ComparisonController controller) {
        super(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));
        JLabel titleLabel = new JLabel("Item Comparison");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 20f));
        add(titleLabel, BorderLayout.NORTH);

        JPanel leftPanel = new JPanel(new BorderLayout(6, 8));
        leftPanel.setPreferredSize(new Dimension(170, 0));
        leftPanel.add(new JLabel("Selected items"), BorderLayout.NORTH);
        selectionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultListCellRenderer idLabel = new DefaultListCellRenderer();
        idLabel.putClientProperty("html.disable", true);
        selectionList.setCellRenderer(idLabel);
        selectionList.addListSelectionListener(event -> removeButton.setEnabled(!selectionList.isSelectionEmpty()));
        leftPanel.add(new JScrollPane(selectionList), BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new GridLayout(3, 1, 5, 5));
        differencesOnly.addActionListener(e -> controller.showComparison());
        removeButton.addActionListener(e -> controller.removeItemFromComparison(selectionList.getSelectedValue()));
        clearButton.addActionListener(e -> controller.clearComparison());
        buttonPanel.add(differencesOnly);
        buttonPanel.add(removeButton);
        buttonPanel.add(clearButton);
        leftPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(leftPanel, BorderLayout.WEST);

        table.setDefaultRenderer(Object.class, cell);
        if (table.getTableHeader().getDefaultRenderer() instanceof JComponent header) {
            header.putClientProperty("html.disable", true);
        }
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setResizingAllowed(false);
        table.setCellSelectionEnabled(true);
        table.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                wrapRows();
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
        updateSelection(List.of());
    }

    @Override
    public void updateSelection(List<String> itemIds) {
        selectionModel.clear();
        selectionModel.addAll(itemIds);
        differencesOnly.setEnabled(itemIds.size() >= 2);
        if (!differencesOnly.isEnabled()) {
            differencesOnly.setSelected(false);
        }
        removeButton.setEnabled(false);
        clearButton.setEnabled(!itemIds.isEmpty());
        model.setDataVector(new Object[0][0], new Object[]{"Field"});
        statusLabel.setText(itemIds.size() + " selected. Open an item in the catalog and choose Add To Compare.");
    }

    @Override
    public void displayComparison(List<CatalogItem> items) {
        displayDetails(items, Map.of());
    }

    /** Include the user's edits alongside the immutable catalog metadata. */
    public void displayDetails(List<CatalogItem> items, Map<String, UserItemData> userData) {
        model.setDataVector(new Object[][] {
                {"Name"}, {"Asset Type"}, {"Category"}, {"Task Type"}, {"Modality"},
                {"License"}, {"Organization"}, {"Release Year"}, {"Difficulty"}, {"Size"},
                {"Rating"}, {"Status"}, {"User Tags"}, {"Notes"},
                {"Tags"}, {"Impact Note"}, {"Description"}, {"Source"}, {"ID"}
        }, new Object[]{"Field"});
        for (CatalogItem item : items) {
            UserItemData data = userData.get(item.getId());
            model.addColumn(item.getName(), new Object[]{
                    item.getName(), item.getAssetType(), item.getCategory().name().replace('_', ' '),
                    item.getTaskType().replace('_', ' '),
                    item.getModality(), item.getLicense(), item.getOrganization(), item.getReleaseYear(),
                    item.getDifficulty(), item.getSizeLabel(),
                    data == null || data.getPersonalRating() == 0 ? "Unrated" : data.getPersonalRating() + "/5",
                    data == null ? "Untracked" : data.getStatus(),
                    data == null ? "" : tags(data.getUserTags()),
                    data == null ? "" : data.getNotes(),
                    tags(item.getTags()), item.getImpactNote(), item.getDescription(),
                    item.getSourceLink(), item.getId()
            });
        }
        if (differencesOnly.isSelected()) {
            for (int row = model.getRowCount() - 1; row >= 0; row--) {
                if (sameAcrossItems(row)) {
                    model.removeRow(row);
                }
            }
        }
        table.getColumnModel().getColumn(0).setMinWidth(112);
        table.getColumnModel().getColumn(0).setPreferredWidth(114);
        table.getColumnModel().getColumn(0).setMaxWidth(130);
        for (int i = 1; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(180);
        }
        table.doLayout();
        wrapRows();
        statusLabel.setText("Comparing " + items.size() + " items. Select an ID on the left to remove it.");
    }

    private boolean sameAcrossItems(int row) {
        for (int column = 2; column < model.getColumnCount(); column++) {
            if (!model.getValueAt(row, 1).equals(model.getValueAt(row, column))) {
                return false;
            }
        }
        return true;
    }

    private static String tags(Set<String> tags) {
        return String.join(", ", tags.stream().sorted().toList());
    }

    /** Use the tallest wrapped value in each row, including multi-line notes. */
    private void wrapRows() {
        if (table.getWidth() == 0) {
            return;
        }
        for (int row = 0; row < table.getRowCount(); row++) {
            int height = table.getRowHeight();
            for (int column = 0; column < table.getColumnCount(); column++) {
                Component text = table.prepareRenderer(cell, row, column);
                text.setSize(table.getCellRect(row, column, false).width, Integer.MAX_VALUE);
                height = Math.max(height, text.getPreferredSize().height + table.getRowMargin());
            }
            table.setRowHeight(row, height);
        }
    }

    @Override
    public void showError(String message) {
        statusLabel.setText(message);
    }

    private static final class WrappedCell extends JTextArea implements TableCellRenderer {
        private static final Color FIELD = new Color(0x295B74);
        private static final Color STRIPE = new Color(0xF2F6FA);

        WrappedCell() {
            setLineWrap(true);
            setWrapStyleWord(true);
            setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 6));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                        boolean focus, int row, int column) {
            setFont(column == 0 ? table.getFont().deriveFont(Font.BOLD) : table.getFont());
            setText(value == null || value.toString().isBlank() ? "—" : value.toString());
            Color text = column == 0 ? FIELD : table.getForeground();
            Color background = row % 2 == 0 ? STRIPE : table.getBackground();
            setForeground(selected ? table.getSelectionForeground() : text);
            setBackground(selected ? table.getSelectionBackground() : background);
            return this;
        }
    }
}
