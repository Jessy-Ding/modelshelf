package views.swing;

import model.StatisticsSummary;
import model.StatisticsSummary.Dimension;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/** Sort the complete set of groups without discarding the long tail of tasks. */
final class StatisticsBreakdown extends JPanel {
    private final JTable table = new JTable();
    private final JComboBox<Dimension> dimensions = new JComboBox<>(Dimension.values());
    private StatisticsSummary summary;

    StatisticsBreakdown() {
        super(new BorderLayout(0, 6));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JLabel group = new JLabel("Group by");
        group.setLabelFor(dimensions);
        controls.add(group);
        dimensions.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> list, Object value,
                                                                   int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, StatisticsPanel.label(value.toString()),
                        index, selected, focus);
            }
        });
        dimensions.addActionListener(event -> updateTable());
        controls.add(dimensions);
        controls.add(new JLabel("Select a column to sort. A dash means no ratings."));
        add(controls, BorderLayout.NORTH);
        table.getAccessibleContext().setAccessibleName("Catalog breakdown");
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setRowHeight(Math.max(table.getRowHeight(), 26));
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Double.class, new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                                    boolean focus, int row, int column) {
                String format = column == 2 ? "%.1f%%" : "%.2f";
                setHorizontalAlignment(SwingConstants.RIGHT);
                return super.getTableCellRendererComponent(t, value == null ? "—" : String.format(format, value),
                        selected, focus, row, column);
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setColumnHeaderView(table.getTableHeader());
        add(scroll);
    }

    void display(StatisticsSummary summary) {
        this.summary = summary;
        updateTable();
    }

    private void updateTable() {
        if (summary == null) return;
        Dimension dimension = (Dimension) dimensions.getSelectedItem();
        String[] headings = {StatisticsPanel.label(dimension.name()), "Items", "Share", "Rated", "Mean / 5"};
        DefaultTableModel model = new DefaultTableModel(headings, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }

            @Override
            public Class<?> getColumnClass(int column) {
                return switch (column) {
                    case 0 -> dimension == Dimension.RELEASE_YEAR ? Integer.class : String.class;
                    case 1, 3 -> Integer.class;
                    default -> Double.class;
                };
            }
        };
        summary.getGroups(dimension).forEach((key, group) -> {
            Object label = switch (dimension) {
                case RELEASE_YEAR -> Integer.valueOf(key);
                case LICENSE -> key;
                default -> StatisticsPanel.label(key);
            };
            double share = group.count() * 100.0 / summary.getTotalItemCount();
            model.addRow(new Object[]{label, group.count(), share, group.rated(),
                    group.rated() == 0 ? null : group.average()});
        });
        table.setModel(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(325);
    }
}
