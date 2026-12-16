package views.swing;

import controllers.StatisticsController;
import controllers.StatisticsController.Scope;
import model.ItemStatus;
import model.StatisticsSummary;
import views.StatisticsView;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Dashboard and drill-down views over a single catalog snapshot. */
public final class StatisticsPanel extends JPanel implements StatisticsView {
    private static final Color BLUE = new Color(0x295B91);
    private static final Color TEAL = new Color(0x237D70);
    private static final Color AMBER = new Color(0xAA6016);
    private static final Color TRACK = new Color(0xE6EDF3);
    private static final Color[] STATUS_COLORS = {
            new Color(0x8563AC), BLUE, TEAL, AMBER, new Color(0xBAC7D4)
    };

    private final StatisticsController controller;
    private final JComboBox<String> scope = new JComboBox<>(
            new String[]{"Full catalog", "Current search & filters", "Rated only", "Unrated only"});
    private final JButton editFilters = new JButton("Edit filters");
    private final JPanel metrics = new JPanel(new GridLayout(1, 5, 8, 0));
    private final JLabel insight = new JLabel("Click Refresh to load statistics.");
    private final JPanel overview = new JPanel(new BorderLayout(0, 10));
    private final JPanel activity = new JPanel(new BorderLayout(0, 10));
    private final StatisticsBreakdown breakdown = new StatisticsBreakdown();
    private final JTabbedPane tabs = new JTabbedPane();

    public StatisticsPanel(StatisticsController controller) {
        super(new BorderLayout(0, 6));
        this.controller = controller;
        setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        if (controller.supportsCurrentResults()) {
            scope.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                               boolean selected, boolean focus) {
                    int row = index < 0 ? scope.getSelectedIndex() : index;
                    Integer count = row < 0 ? null : controller.scopeCounts().get(Scope.values()[row]);
                    String text = value + (count == null || value == scope.getPrototypeDisplayValue()
                            ? "" : "  (" + count + ")");
                    return super.getListCellRendererComponent(list, text, index, selected, focus);
                }
            });
            scope.setPrototypeDisplayValue("Current search & filters  (99999)");
            JLabel label = new JLabel("Scope");
            label.setLabelFor(scope);
            controls.add(label);
            controls.add(scope);
            editFilters.setVisible(false);
            controls.add(editFilters);
            scope.addActionListener(e -> controller.setScope(selectedScope()));
        }
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> controller.refreshStatistics());
        controls.add(refreshButton);

        JPanel title = new JPanel(new BorderLayout());
        title.add(heading("Statistics", 20), BorderLayout.WEST);
        title.add(controls, BorderLayout.EAST);
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.add(title, BorderLayout.NORTH);
        header.add(metrics, BorderLayout.CENTER);
        insight.setForeground(new Color(0x495D71));
        header.add(insight, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        tabs.addTab("Overview", scroll(overview));
        tabs.addTab("My activity", scroll(activity));
        tabs.addTab("Breakdown", breakdown);
        add(tabs, BorderLayout.CENTER);
    }

    public void setEditFiltersListener(Runnable edit) {
        editFilters.addActionListener(e -> edit.run());
    }

    private Scope selectedScope() {
        return Scope.values()[scope.getSelectedIndex()];
    }

    @Override
    public void displayStatistics(StatisticsSummary summary) {
        Scope selected = selectedScope();
        editFilters.setVisible(selected == Scope.CURRENT && editFilters.getActionListeners().length > 0);
        scope.repaint();
        metrics.removeAll();
        overview.removeAll();
        activity.removeAll();
        int total = summary.getTotalItemCount();
        int rated = summary.getRatedItemCount();
        int tracked = summary.getTrackedItemCount();
        String newest = summary.getCountsByReleaseYear().keySet().stream()
                .max(Integer::compareTo).map(String::valueOf).orElse("—");
        metrics.add(metric("Items", String.valueOf(total)));
        metrics.add(metric("With status", String.valueOf(tracked)));
        metrics.add(metric("Rated", total == 0 ? "0" : rated + "  (" + percent(rated, total) + ")"));
        metrics.add(metric("Mean rating", rated == 0 ? "—" : String.format("%.2f / 5", summary.getAverageRating())));
        metrics.add(metric("Latest release", newest));
        breakdown.display(summary);
        tabs.setVisible(total > 0);
        if (total == 0) {
            insight.setText(switch (selected) {
                case FULL -> "Your catalog is empty. Import a catalog to see statistics.";
                case CURRENT -> "No matches. Choose Edit filters to change or clear the catalog search.";
                case RATED -> "No ratings yet. Open an item and save a rating from 1 to 5.";
                case UNRATED -> "All catalog items have a rating.";
            });
        } else {
            if (selected == Scope.CURRENT) {
                int full = controller.scopeCounts().getOrDefault(Scope.FULL, total);
                insight.setText(total == full
                        ? "Your search matches all items. Choose Edit filters to narrow the results in Catalog."
                        : "Your current search matches " + total + " of " + full + " catalog items.");
            } else if (selected == Scope.RATED) {
                insight.setText("Showing items rated 1–5 across the full catalog, independent of your search.");
            } else if (selected == Scope.UNRATED) {
                insight.setText("Showing items without a rating across the full catalog. A rating of 0 counts as unrated.");
            } else {
                int count = summary.getTopCategoryCount();
                String category = label(summary.getTopCategory());
                insight.setText(category + " accounts for " + count + " of " + total + " ("
                        + percent(count, total) + ").    "
                        + (rated == 0 ? "Edit an item to add your first rating."
                        : (total - rated) + " unrated. Your mean uses ratings from 1 to 5."));
            }
            overview.add(pair(
                    chart("Category", bars(summary.getCountsByCategory(), total, TEAL)),
                    chart("Asset type", bars(summary.getCountsByAssetType(), total, BLUE))
            ), BorderLayout.NORTH);
            overview.add(releases(summary.getCountsByReleaseYear()), BorderLayout.CENTER);
            activity.add(pair(
                    chart("Personal ratings · " + rated + " rated", ratingBars(summary)),
                    chart("Status · " + total + (total == 1 ? " item" : " items"), statusBars(summary))
            ), BorderLayout.NORTH);
            activity.add(chart("Status by asset type", workflow(summary)), BorderLayout.CENTER);
        }
        revalidate();
        repaint();
    }

    private static JPanel ratingBars(StatisticsSummary summary) {
        Map<String, Integer> ratings = new LinkedHashMap<>();
        for (int stars = 5; stars >= 1; stars--) {
            ratings.put(stars + (stars == 1 ? " star" : " stars"), summary.getCountsByRating().getOrDefault(stars, 0));
        }
        return bars(ratings, summary.getRatedItemCount(), AMBER);
    }

    private static JPanel statusBars(StatisticsSummary summary) {
        Map<String, Integer> statuses = new LinkedHashMap<>();
        for (ItemStatus status : ItemStatus.values()) {
            statuses.put(status.name(), summary.getCountsByStatus().getOrDefault(status.name(), 0));
        }
        statuses.put("UNTRACKED", summary.getTotalItemCount() - summary.getTrackedItemCount());
        return bars(statuses, summary.getTotalItemCount(), STATUS_COLORS);
    }

    /** The text columns expose every value in the stacked bars without relying on color. */
    private static JPanel workflow(StatisticsSummary summary) {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        cell(grid, new JLabel("Asset"), 0, 0, false);
        cell(grid, new JLabel("Share within type"), 1, 0, true);
        ItemStatus[] statuses = ItemStatus.values();
        for (int i = 0; i <= statuses.length; i++) {
            String name = i == statuses.length ? "Untracked" : label(statuses[i].name());
            JLabel key = new JLabel(name, SwingConstants.CENTER);
            key.setBorder(BorderFactory.createMatteBorder(0, 0, 4, 0, STATUS_COLORS[i]));
            cell(grid, key, i + 2, 0, false);
        }
        int row = 1;
        for (var entry : summary.getCountsByAssetType().entrySet()) {
            Map<String, Integer> counts = summary.getStatusCountsByAssetType().getOrDefault(entry.getKey(), Map.of());
            cell(grid, new JLabel(label(entry.getKey())), 0, row, false);
            int[] values = new int[statuses.length + 1];
            int remaining = entry.getValue();
            for (int i = 0; i < statuses.length; i++) {
                values[i] = counts.getOrDefault(statuses[i].name(), 0);
                remaining -= values[i];
            }
            values[statuses.length] = remaining;
            for (int i = 0; i < values.length; i++) {
                cell(grid, new JLabel(String.valueOf(values[i]), SwingConstants.CENTER), i + 2, row, false);
            }
            cell(grid, new Bar(values, entry.getValue(), STATUS_COLORS), 1, row++, true);
        }
        return grid;
    }

    private static JPanel bars(Map<String, Integer> counts, int denominator, Color... palette) {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        int row = 0;
        for (var entry : counts.entrySet()) {
            int value = entry.getValue();
            cell(grid, new JLabel(label(entry.getKey())), 0, row, false);
            cell(grid, new Bar(new int[]{value}, denominator, new Color[]{palette[row % palette.length]}), 1, row, true);
            cell(grid, new JLabel(String.valueOf(value), SwingConstants.RIGHT), 2, row, false);
            cell(grid, new JLabel(percent(value, denominator), SwingConstants.RIGHT), 3, row++, false);
        }
        return grid;
    }

    private static void cell(JPanel grid, JComponent value, int x, int y, boolean expand) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.weightx = expand ? 1 : 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 5, 4, 5);
        grid.add(value, c);
    }

    /** Fill ordinary gaps, but bound the layout even if imported years are centuries apart. */
    private static JPanel releases(Map<Integer, Integer> years) {
        TreeMap<Integer, Integer> bins = new TreeMap<>(years);
        if (bins.isEmpty()) {
            return chart("Releases", new JLabel("No release data."));
        }
        int span = bins.lastKey() - bins.firstKey();
        if (span <= 40) {
            for (int offset = 1; offset < span; offset++) {
                bins.putIfAbsent(bins.firstKey() + offset, 0);
            }
        }
        int peak = bins.values().stream().mapToInt(Integer::intValue).max().orElse(1);
        JPanel columns = new JPanel(new GridLayout(1, bins.size(), 5, 0));
        columns.setBackground(Color.WHITE);
        bins.forEach((year, count) -> {
            JPanel column = new JPanel(new BorderLayout(0, 3));
            column.setOpaque(false);
            column.add(new JLabel(String.valueOf(count), SwingConstants.CENTER), BorderLayout.NORTH);
            JComponent bar = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    int h = (int) Math.round((double) getHeight() * count / peak);
                    int w = Math.min(42, getWidth() - 6);
                    g.setColor(BLUE);
                    g.fillRect((getWidth() - w) / 2, getHeight() - h, w, h);
                }
            };
            bar.setPreferredSize(new Dimension(32, 80));
            column.add(bar);
            column.add(new JLabel(year.toString(), SwingConstants.CENTER), BorderLayout.SOUTH);
            columns.add(column);
        });
        JScrollPane scroller = scroll(columns);
        scroller.setPreferredSize(new Dimension(420, columns.getPreferredSize().height + 18));
        return chart(span <= 40 ? "Releases by year" : "Releases by year · years with releases only", scroller);
    }

    private static final class Bar extends JComponent {
        private final int[] values;
        private final int total;
        private final Color[] colors;

        Bar(int[] values, int total, Color[] colors) {
            this.values = values;
            this.total = total;
            this.colors = colors;
            setPreferredSize(new Dimension(64, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(TRACK);
            g.fillRect(0, 0, getWidth(), getHeight());
            if (total == 0) return;
            int x = 0;
            int sum = 0;
            for (int i = 0; i < values.length; i++) {
                sum += values[i];
                int end = (int) Math.round((double) getWidth() * sum / total);
                g.setColor(colors[i]);
                g.fillRect(x, 0, end - x, getHeight());
                x = end;
            }
        }
    }

    static String label(String raw) {
        if (raw.equals("NLP")) return raw;
        String lower = raw.replace('_', ' ').toLowerCase(Locale.ROOT).replace("llm ", "LLM ");
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static String percent(int count, int total) {
        return total == 0 ? "—" : String.format("%.1f%%", 100.0 * count / total);
    }

    private static JLabel heading(String text, int size) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, (float) size));
        return label;
    }

    private static JPanel metric(String title, String value) {
        JPanel panel = new JPanel(new BorderLayout(0, 2));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        panel.add(new JLabel(title), BorderLayout.NORTH);
        JLabel number = heading(value, 18);
        number.setForeground(BLUE);
        panel.add(number);
        return panel;
    }

    private static JPanel chart(String title, JComponent component) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        card.add(heading(title, 14), BorderLayout.NORTH);
        card.add(component);
        return card;
    }

    private static JPanel pair(JPanel left, JPanel right) {
        JPanel row = new JPanel(new GridLayout(1, 2, 10, 0));
        row.add(left);
        row.add(right);
        return row;
    }

    private static JScrollPane scroll(JPanel view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getHorizontalScrollBar().setUnitIncrement(36);
        return scroll;
    }
}
