package views.swing;

import controllers.RecommendationController;
import model.CatalogItem;
import model.RecommendationSummary;
import model.RecommendationSummary.Pick;
import views.RecommendationView;

import javax.swing.*;
import java.awt.*;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

/** Ranked items, with direct access to details and an explanation of each score. */
public class RecommendationPanel extends JPanel implements RecommendationView {
    private static final Color BLUE = new Color(0x295B91);
    private static final Color TEAL = new Color(0x237D70);
    private static final Color MUTED = new Color(0x495D71);
    private final JPanel results = new JPanel();
    private final JLabel subtitle = new JLabel("Refresh to see suggestions.");
    private final JLabel status = new JLabel();
    private Consumer<String> openItem;

    public RecommendationPanel(RecommendationController controller) {
        super(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));

        JPanel header = new JPanel(new BorderLayout(0, 6));
        JLabel title = new JLabel("Recommendations");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        header.add(title, BorderLayout.CENTER);
        subtitle.setForeground(MUTED);
        header.add(subtitle, BorderLayout.SOUTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton info = new JButton("How it works");
        info.addActionListener(event -> showScoringGuide());
        actions.add(info);
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(event -> controller.refreshRecommendations());
        actions.add(refresh);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        results.setLayout(new BoxLayout(results, BoxLayout.Y_AXIS));
        // Let labels elide long imported names before pushing the action buttons offscreen.
        JPanel viewport = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(0, super.getPreferredSize().height);
            }
        };
        viewport.add(results, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(viewport);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
        status.setForeground(MUTED);
        add(status, BorderLayout.SOUTH);
    }

    /** Install the catalog selection callback before presenting results. */
    public void setOpenItemListener(Consumer<String> listener) {
        openItem = Objects.requireNonNull(listener);
    }

    @Override
    public void displayRecommendations(RecommendationSummary summary) {
        results.removeAll();
        int count = summary.getSignalCount();
        subtitle.setText(count == 0
                ? "Explore different categories. Rate items or mark them Useful to personalize your picks."
                : "Using preferences from " + count + " of " + summary.getExcludedTrackedItemCount()
                        + (summary.getExcludedTrackedItemCount() == 1 ? " tracked item." : " tracked items.")
                        + " Higher scores indicate a closer match to your preferences.");
        if (summary.getPicks().isEmpty()) {
            subtitle.setText("No new items to suggest.");
            results.add(new JLabel("Import more items, change your active list or update your ratings."));
        } else {
            int rank = 1;
            for (Pick pick : summary.getPicks()) {
                results.add(card(rank++, pick));
                results.add(Box.createVerticalStrut(10));
            }
        }
        status.setText("Excluded   ·   " + summary.getExcludedTrackedItemCount() + " tracked   ·   "
                + summary.getExcludedSelectionCount() + " in active list or comparison   ·   "
                + summary.getNegativeCount() + " with negative scores");
        results.revalidate();
        results.repaint();
    }

    private JPanel card(int rank, Pick pick) {
        CatalogItem item = pick.item();
        JPanel card = new JPanel(new BorderLayout(14, 0));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xDAE2EB)),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel number = new JLabel(Integer.toString(rank));
        number.setForeground(BLUE);
        number.setFont(number.getFont().deriveFont(Font.BOLD, 22f));
        card.add(number, BorderLayout.WEST);

        JPanel body = new JPanel(new BorderLayout(0, 6));
        body.setOpaque(false);
        JLabel name = plainLabel(item.getName());
        name.setFont(name.getFont().deriveFont(Font.BOLD, 16f));
        body.add(name, BorderLayout.NORTH);
        String task = format(item.getTaskType()) + "   ·   " + format(item.getModality());
        String metadata = pick.points() == 0
                ? task + (item.getOrganization().isBlank() ? "" : "   ·   " + item.getOrganization())
                : item.getCategory().name().replace('_', ' ') + "   ·   " + task
                        + "   ·   " + format(item.getAssetType().name()) + "   ·   " + item.getReleaseYear();
        JLabel details = plainLabel(metadata);
        details.setForeground(MUTED);
        body.add(details, BorderLayout.CENTER);
        body.add(plainLabel(pick.reason()), BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(0, 8));
        actions.setOpaque(false);
        String score = pick.points() == 0 ? "Explore" : pick.points() < 0.05 ? "<0.1 pts"
                : String.format(Locale.ROOT, "%.1f pts", pick.points());
        JLabel points = new JLabel(score, SwingConstants.CENTER);
        points.setFont(points.getFont().deriveFont(Font.BOLD, 15f));
        points.setForeground(pick.points() == 0 ? BLUE : TEAL);
        actions.add(points, BorderLayout.CENTER);
        if (openItem != null) {
            JButton view = new JButton("View details");
            view.getAccessibleContext().setAccessibleName("View details for " + item.getName());
            view.addActionListener(event -> openItem.accept(item.getId()));
            actions.add(view, BorderLayout.SOUTH);
        }
        card.add(actions, BorderLayout.EAST);
        return card;
    }

    private static JLabel plainLabel(String text) {
        JLabel label = new JLabel();
        label.putClientProperty("html.disable", Boolean.TRUE);
        label.setText(text);
        label.setToolTipText(" " + text);
        label.setMinimumSize(new Dimension(0, label.getPreferredSize().height));
        return label;
    }

    private static String format(String value) {
        return value.substring(0, 1).toUpperCase(Locale.ROOT)
                + value.substring(1).toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private void showScoringGuide() {
        JOptionPane.showMessageDialog(this, """
                A rating of 4 or 5 favors similar items. A 1 or 2 lowers their scores.
                A 3 is neutral. With no rating, Useful, In Progress or a tagged
                To Explore item gives a weaker positive signal.

                Each tracked match can contribute up to 30 points for category,
                25 for task, 10 for modality and 35 for tag overlap. If you added
                personal tags, 15 of those 35 points come from your tags.
                We scale by each preference and average across all signals.
                Scores range from −100 to 100. Values are rounded for display.

                The top three positive matches appear first. Explore fills open
                slots with neutral items, favoring different categories, easier
                levels and newer releases. Negative matches stay hidden.
                """, "How recommendations work", JOptionPane.INFORMATION_MESSAGE);
    }
}
