package views.swing;

import model.CatalogItem;
import model.UserItemData;
import views.ItemDetailView;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.net.URI;
import java.util.Set;

/** Catalog metadata and the user's private fields for the current item. */
public class ItemDetailPanel extends JPanel implements ItemDetailView {

    private static final String EMPTY = "—";
    private final JTextField name = field();
    private final JTextField type = field();
    private final JTextField category = field();
    private final JTextField task = field();
    private final JTextField modality = field();
    private final JTextField license = field();
    private final JTextField difficulty = field();
    private final JTextField year = field();
    private final JTextField organization = field();
    private final JTextField sizeLabel = field();
    private final JTextField tags = field();
    private final JTextField source = field();
    private final JTextArea description = textArea();
    private final JTextArea impact = textArea();
    private final JTextField status = field();
    private final JTextField rating = field();
    private final JTextField userTags = field();
    private final JTextArea notes = textArea();
    private final JButton openSource = new JButton("Open Source");
    private final JButton edit = new JButton("Edit Notes/Rating");
    private final JScrollPane scroll;
    private URI sourceUri;

    public ItemDetailPanel() {
        super(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));
        JPanel heading = new JPanel(new BorderLayout(10, 0));
        name.setFont(name.getFont().deriveFont(Font.BOLD, 20f));
        heading.add(name, BorderLayout.CENTER);
        heading.add(edit, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JPanel metadata = new JPanel(new GridLayout(0, 2, 14, 4));
        metadata.setBorder(BorderFactory.createTitledBorder("Catalog Information"));
        metadata.add(labeled("Asset Type", type));
        metadata.add(labeled("Category", category));
        metadata.add(labeled("Task Type", task));
        metadata.add(labeled("Modality", modality));
        metadata.add(labeled("License", license));
        metadata.add(labeled("Difficulty", difficulty));
        metadata.add(labeled("Release Year", year));
        metadata.add(labeled("Organization", organization));
        metadata.add(labeled("Size", sizeLabel));
        metadata.add(labeled("Tags", tags));
        content.add(metadata);

        JPanel sourceRow = labeled("Source", source);
        sourceRow.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        sourceRow.add(openSource, BorderLayout.EAST);
        sourceRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, sourceRow.getPreferredSize().height));
        openSource.addActionListener(event -> browseSource());
        content.add(sourceRow);
        content.add(scrolled("Description", description));
        content.add(scrolled("Impact Note", impact));

        JPanel personal = new JPanel(new GridLayout(1, 3, 10, 4));
        personal.setBorder(BorderFactory.createTitledBorder("User Data"));
        personal.add(labeled("Status", status));
        personal.add(labeled("Rating", rating));
        personal.add(labeled("Tags", userTags));
        content.add(personal);
        content.add(scrolled("User Notes", notes));
        content.add(Box.createVerticalGlue());

        scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        clearDetails();
    }

    @Override
    public void displayItem(CatalogItem item, UserItemData data) {
        name.setText(item.getName());
        type.setText(item.getAssetType().name());
        category.setText(item.getCategory().name().replace('_', ' '));
        task.setText(item.getTaskType().replace('_', ' '));
        modality.setText(item.getModality());
        license.setText(item.getLicense());
        difficulty.setText(item.getDifficulty().name());
        year.setText(Integer.toString(item.getReleaseYear()));
        organization.setText(orEmpty(item.getOrganization()));
        sizeLabel.setText(orEmpty(item.getSizeLabel()));
        tags.setText(formatTags(item.getTags()));
        source.setText(orEmpty(item.getSourceLink()));
        sourceUri = webLink(item.getSourceLink());
        openSource.setEnabled(sourceUri != null);
        description.setText(orEmpty(item.getDescription()));
        impact.setText(orEmpty(item.getImpactNote()));
        status.setText(data == null ? "Untracked" : data.getStatus().name().replace('_', ' '));
        rating.setText(data == null || data.getPersonalRating() == 0
                ? "Unrated" : data.getPersonalRating() + "/5");
        userTags.setText(data == null ? EMPTY : formatTags(data.getUserTags()));
        notes.setText(data == null ? "" : data.getNotes());
        description.setCaretPosition(0);
        impact.setCaretPosition(0);
        notes.setCaretPosition(0);
        scroll.getViewport().setViewPosition(new Point());
        edit.setEnabled(true);
    }

    @Override
    public void clearDetails() {
        name.setText("Choose an item in the catalog");
        for (JTextField value : new JTextField[]{type, category, task, modality, license, difficulty,
                year, organization, sizeLabel, tags, source, status, rating, userTags}) {
            value.setText(EMPTY);
        }
        description.setText("");
        impact.setText("");
        notes.setText("");
        sourceUri = null;
        openSource.setEnabled(false);
        edit.setEnabled(false);
    }

    @Override
    public void setEditListener(Runnable listener) {
        edit.addActionListener(event -> listener.run());
    }

    /** Imported metadata may contain local paths or other non-web URI schemes. */
    private static URI webLink(String link) {
        try {
            URI parsed = URI.create(link);
            return ("https".equalsIgnoreCase(parsed.getScheme()) || "http".equalsIgnoreCase(parsed.getScheme()))
                    && parsed.getHost() != null && parsed.getUserInfo() == null ? parsed : null;
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private void browseSource() {
        if (sourceUri == null) {
            return;
        }
        try {
            Desktop.getDesktop().browse(sourceUri);
        } catch (IOException | UnsupportedOperationException | SecurityException failure) {
            JOptionPane.showMessageDialog(this, "Unable to open the browser. Copy the URL from the Source field.",
                    "Open Source", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static JPanel labeled(String title, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        JLabel label = new JLabel(title);
        label.setLabelFor(field);
        label.setPreferredSize(new Dimension(100, label.getPreferredSize().height));
        label.setForeground(new Color(0x295B74));
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        panel.add(label, BorderLayout.WEST);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    /** Read-only single-line fields allow copying even long imported values. */
    private static JTextField field() {
        JTextField value = new JTextField(8) {
            @Override
            public void setText(String text) {
                super.setText(text);
                setToolTipText(text == null || text.isBlank() || EMPTY.equals(text) ? null : "Value: " + text);
                setCaretPosition(0);
            }
        };
        value.setEditable(false);
        value.setOpaque(false);
        value.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        return value;
    }

    private static JTextArea textArea() {
        JTextArea area = new JTextArea(3, 0);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        return area;
    }

    private static JScrollPane scrolled(String title, JTextArea area) {
        JScrollPane pane = new JScrollPane(area);
        pane.setBorder(BorderFactory.createTitledBorder(title));
        return pane;
    }

    private static String formatTags(Set<String> values) {
        return orEmpty(String.join(", ", values.stream().sorted().toList()));
    }

    private static String orEmpty(String value) {
        return value.isBlank() ? EMPTY : value;
    }
}
