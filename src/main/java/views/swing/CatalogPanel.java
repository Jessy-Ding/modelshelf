package views.swing;

import controllers.CatalogController;
import model.CatalogItem;
import model.DifficultyLevel;
import model.FilterCriteria;
import model.ItemCategory;
import model.ItemStatus;
import model.SortOption;
import model.UserItemData;
import views.CatalogView;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Browse, search and activate catalog entries by stable ID. */
public class CatalogPanel extends JPanel implements CatalogView {

    private final CatalogController controller;
    private final JTextField searchField = new JTextField();
    private final JComboBox<String> categoryBox = choices(ItemCategory.values());
    private final JComboBox<String> difficultyBox = choices(DifficultyLevel.values());
    private final JComboBox<String> statusBox = choices(ItemStatus.values());
    private final JComboBox<SortOption> sortBox = new JComboBox<>(SortOption.values());
    private final JLabel statusLabel = new JLabel();
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> itemList = new JList<>(listModel);
    private final Map<String, Row> rows = new HashMap<>();

    public CatalogPanel(CatalogController controller) {
        super(new BorderLayout(8, 12));
        this.controller = controller;
        setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JLabel title = new JLabel("Library Catalog");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JPanel controls = new JPanel(new BorderLayout(8, 10));
        controls.add(title, BorderLayout.NORTH);

        JPanel searchPanel = new JPanel(new BorderLayout(6, 0));
        searchField.getAccessibleContext().setAccessibleName("Search catalog");
        searchField.putClientProperty("JTextField.placeholderText", "Search names, tasks, tags, organizations or descriptions");
        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear");
        searchPanel.add(searchField, BorderLayout.CENTER);
        JPanel actions = new JPanel(new GridLayout(1, 2, 6, 0));
        actions.add(searchButton);
        actions.add(clearButton);
        searchPanel.add(actions, BorderLayout.EAST);
        controls.add(searchPanel, BorderLayout.CENTER);

        // Keep the action in its own column. FlowLayout used to wrap Apply below the visible area.
        JPanel filterPanel = new JPanel(new BorderLayout(8, 0));
        JPanel fields = new JPanel(new GridLayout(1, 4, 8, 0));
        fields.add(labeled("Category", categoryBox));
        fields.add(labeled("Difficulty", difficultyBox));
        fields.add(labeled("Status", statusBox));
        fields.add(labeled("Sort by", sortBox));
        filterPanel.add(fields, BorderLayout.CENTER);
        JButton applyButton = new JButton("Apply");
        JPanel applyPanel = new JPanel(new BorderLayout());
        applyPanel.add(applyButton, BorderLayout.SOUTH);
        filterPanel.add(applyPanel, BorderLayout.EAST);
        controls.add(filterPanel, BorderLayout.SOUTH);
        add(controls, BorderLayout.NORTH);

        itemList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        itemList.getAccessibleContext().setAccessibleName("Catalog items");
        itemList.setCellRenderer(new RowRenderer());
        add(new JScrollPane(itemList), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        // A click is an activation even if the selection didn't change on return from details.
        // Ignore clicks on the blank space after the last row (locationToIndex finds the nearest).
        itemList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (!SwingUtilities.isLeftMouseButton(event)) {
                    return;
                }
                int index = itemList.locationToIndex(event.getPoint());
                if (index >= 0 && itemList.getCellBounds(index, index).contains(event.getPoint())) {
                    controller.selectItem(listModel.get(index));
                }
            }
        });
        itemList.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "openItem");
        itemList.getActionMap().put("openItem", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (!itemList.isSelectionEmpty()) {
                    controller.selectItem(itemList.getSelectedValue());
                }
            }
        });

        searchField.addActionListener(event -> applyControls());
        searchButton.addActionListener(event -> applyControls());
        applyButton.addActionListener(event -> applyControls());
        clearButton.addActionListener(event -> {
            searchField.setText("");
            categoryBox.setSelectedIndex(0);
            difficultyBox.setSelectedIndex(0);
            statusBox.setSelectedIndex(0);
            sortBox.setSelectedItem(SortOption.NAME_ASC);
            applyControls();
        });
    }

    private static JComboBox<String> choices(Enum<?>[] values) {
        JComboBox<String> box = new JComboBox<>();
        box.addItem("All");
        for (Enum<?> value : values) {
            box.addItem(value.name().replace('_', ' '));
        }
        return box;
    }

    private static JPanel labeled(String text, JComboBox<?> box) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        JLabel label = new JLabel(text);
        label.setLabelFor(box);
        panel.add(label, BorderLayout.NORTH);
        panel.add(box, BorderLayout.CENTER);
        return panel;
    }

    private static <T> T selected(JComboBox<String> box, T[] choices) {
        int index = box.getSelectedIndex();
        return index <= 0 ? null : choices[index - 1];
    }

    /** Also commit pending search text and dropdown choices when opening Statistics. */
    public void applyControls() {
        controller.setFilter(new FilterCriteria.Builder()
                .category(selected(categoryBox, ItemCategory.values()))
                .difficulty(selected(difficultyBox, DifficultyLevel.values()))
                .status(selected(statusBox, ItemStatus.values()))
                .build());
        controller.setSort((SortOption) sortBox.getSelectedItem());
        controller.search(searchField.getText().trim());
    }

    @Override
    public void displayItems(List<String> itemIds) {
        rows.clear();
        replaceRows(itemIds);
    }

    /** Render friendly labels without conflating names with unique IDs. */
    public void displayResults(List<CatalogItem> items, Map<String, UserItemData> userData) {
        rows.clear();
        for (CatalogItem item : items) {
            UserItemData data = userData.get(item.getId());
            String rating = data == null || data.getPersonalRating() == 0
                    ? "Unrated" : data.getPersonalRating() + "/5";
            String status = data == null ? "Untracked" : readable(data.getStatus().name());
            String category = item.getCategory() == ItemCategory.NLP ? "NLP" : readable(item.getCategory().name());
            rows.put(item.getId(), new Row(item.getName(), item.getReleaseYear() + "  ·  " + item.getId(),
                    readable(item.getTaskType()), category + "  ·  " + readable(item.getAssetType().name()),
                    status, rating));
        }
        replaceRows(items.stream().map(CatalogItem::getId).toList());
    }

    private static String readable(String label) {
        return label.charAt(0) + label.substring(1).toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private record Row(String name, String identity, String task, String category, String status, String rating) {}

    /** Three aligned columns keep item names and personal ratings easy to scan. */
    private final class RowRenderer extends JPanel implements ListCellRenderer<String> {
        private static final Color SECONDARY = new Color(0x52697D);
        private static final Color STRIPE = new Color(0xF2F6FA);
        private final JLabel[] fields = new JLabel[6];

        RowRenderer() {
            super(new GridLayout(2, 3, 12, 2));
            setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
            for (int index = 0; index < fields.length; index++) {
                JLabel field = new JLabel();
                field.putClientProperty("html.disable", true);
                if (index % 3 == 2) {
                    field.setHorizontalAlignment(SwingConstants.RIGHT);
                }
                if (index == 0) {
                    field.setFont(field.getFont().deriveFont(Font.BOLD));
                }
                fields[index] = field;
                add(field);
            }
        }

        @Override
        public void validate() {
            // CellRendererPane also paints offscreen without a displayable peer.
            doLayout();
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list, String id,
                                                      int index, boolean selected, boolean focus) {
            Row row = rows.get(id);
            fields[0].setText(row == null ? id : row.name());
            fields[1].setText(row == null ? "" : row.task());
            fields[2].setText(row == null ? "" : row.status());
            fields[3].setText(row == null ? "" : row.identity());
            fields[4].setText(row == null ? "" : row.category());
            fields[5].setText(row == null ? "" : row.rating());
            for (int i = 0; i < fields.length; i++) {
                Color text = i < 3 ? list.getForeground() : SECONDARY;
                fields[i].setForeground(selected ? list.getSelectionForeground() : text);
            }
            Color background = index % 2 == 0 ? list.getBackground() : STRIPE;
            setBackground(selected ? list.getSelectionBackground() : background);
            getAccessibleContext().setAccessibleName(row == null ? id :
                    String.join(", ", row.name(), row.identity(), row.task(), row.category(), row.status(), row.rating()));
            return this;
        }
    }

    /** Sync the highlight when another screen opens an item, without changing the filters. */
    public void highlightItem(String id) {
        int index = listModel.indexOf(id);
        if (index < 0) {
            itemList.clearSelection();
        } else {
            itemList.setSelectedIndex(index);
            itemList.ensureIndexIsVisible(index);
        }
    }

    private void replaceRows(List<String> itemIds) {
        String previous = itemList.getSelectedValue();
        listModel.clear();
        listModel.addAll(itemIds);
        if (previous != null) {
            itemList.setSelectedValue(previous, false);
        }
        statusLabel.setText(itemIds.isEmpty()
                ? "No matches. Try another search or click Clear."
                : itemIds.size() + (itemIds.size() == 1 ? " result" : " results")
                        + "   ·   Click a result or press Enter to view details.");
    }
}
