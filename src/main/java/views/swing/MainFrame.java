package views.swing;

import model.CatalogItem;
import model.ComparisonSelection;
import views.MainView;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/** Single-window navigation with a persistent indication of the selected item. */
public final class MainFrame extends JFrame implements MainView {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel navigation = new JPanel(new GridLayout(1, 0, 4, 0));
    private final ButtonGroup group = new ButtonGroup();
    private final Map<String, JToggleButton> tabs = new LinkedHashMap<>();
    private final Map<String, Runnable> refresh = new LinkedHashMap<>();
    private final JLabel selection = new JLabel();
    private final JLabel folder = new JLabel();
    private final JButton addList = new JButton("Add To List");
    private final JButton addCompare = new JButton("Add To Compare");
    private final JButton remove = new JButton("Remove Imported");
    private final JButton importFile = new JButton("Import Catalog");
    private String storage;

    public MainFrame(CatalogPanel catalog, ItemDetailPanel detail, ListPanel list,
                     ComparisonPanel comparison, RecommendationPanel recommendations,
                     StatisticsPanel statistics) {
        super("ModelShelf");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) {
                if (list.canLeave()) {
                    dispose();
                }
            }
        });
        setMinimumSize(new Dimension(850, 620));
        setSize(1100, 790);
        setLocationRelativeTo(null);

        addPage("Catalog", catalog);
        addPage("Detail", detail);
        addPage("Lists", list);
        addPage("Compare", comparison);
        addPage("Recommend", recommendations);
        addPage("Statistics", statistics);
        add(content, BorderLayout.CENTER);

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(new Color(0x19334C));
        header.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel title = new JLabel("ModelShelf");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 19f));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);
        navigation.setOpaque(false);
        header.add(navigation, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(10, 0));
        actions.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        actions.setBackground(Color.WHITE);
        selection.setForeground(new Color(0x295B74));
        actions.add(selection, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new GridLayout(1, 0, 6, 0));
        buttons.setOpaque(false);
        buttons.add(addList);
        buttons.add(addCompare);
        buttons.add(importFile);
        buttons.add(remove);
        actions.add(buttons, BorderLayout.EAST);
        JPanel top = new JPanel(new BorderLayout());
        top.add(header, BorderLayout.NORTH);
        top.add(actions, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBorder(BorderFactory.createEmptyBorder(6, 16, 8, 16));
        folder.setForeground(new Color(0x586879));
        footer.add(folder, BorderLayout.CENTER);
        JButton open = new JButton("Open Folder");
        open.addActionListener(event -> openStorageFolder());
        footer.add(open, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
        updateSelection(null, false, new ComparisonSelection());
        showCatalogView();
    }

    private void addPage(String name, JPanel panel) {
        JToggleButton tab = new JToggleButton(name);
        tab.setMargin(new Insets(6, 3, 6, 3));
        tab.setBackground(new Color(0x19334C));
        tab.setForeground(Color.WHITE);
        tab.putClientProperty("FlatLaf.style", "selectedBackground: #276F80; selectedForeground: #FFFFFF;"
                + "hoverBackground: #32546C; disabledBackground: #19334C; disabledText: #8495A6; borderWidth: 0");
        tab.addActionListener(e -> showPage(name));
        group.add(tab);
        tabs.put(name, tab);
        navigation.add(tab);
        content.add(panel, name);
    }

    private void showPage(String name) {
        Runnable update = refresh.get(name);
        if (update != null) {
            update.run();
        }
        tabs.get(name).setSelected(true);
        cards.show(content, name);
    }

    public void onRefresh(Runnable recommendations, Runnable statistics) {
        refresh.put("Recommend", recommendations);
        refresh.put("Statistics", statistics);
    }

    public void onActions(Runnable addToList, Runnable addToCompare, Runnable importCatalog, Runnable removeImport) {
        addList.addActionListener(e -> addToList.run());
        addCompare.addActionListener(e -> addToCompare.run());
        importFile.addActionListener(e -> importCatalog.run());
        remove.addActionListener(e -> removeImport.run());
    }

    public void updateSelection(CatalogItem item, boolean imported, ComparisonSelection compared) {
        boolean selected = item != null;
        selection.setText(selected ? "Selected   ·   " + item.getName() : "Select an item to view details");
        selection.setToolTipText(selected ? " " + item.getName() : null);
        tabs.get("Detail").setEnabled(selected);
        tabs.get("Compare").setText("Compare (" + compared.size() + ")");
        addList.setEnabled(selected);
        boolean included = selected && compared.contains(item.getId());
        addCompare.setText(included ? "In comparison" : "Add To Compare");
        addCompare.setEnabled(selected && !included && !compared.isFull());
        addCompare.setToolTipText(compared.isFull() ? "Remove an item in Compare to free a slot." : null);
        remove.setEnabled(imported);
        remove.setToolTipText(imported ? "Remove this local import." : "Select an imported item to remove it.");
    }

    @Override public void display() { setVisible(true); }
    @Override public void showCatalogView() { showPage("Catalog"); }
    @Override public void showItemDetailView() { showPage("Detail"); }
    @Override public void showListView() { showPage("Lists"); }
    @Override public void showComparisonView() { showPage("Compare"); }
    @Override public void showRecommendationView() { showPage("Recommend"); }
    @Override public void showStatisticsView() { showPage("Statistics"); }

    @Override
    public void setStorageLocation(String path) {
        storage = path;
        String home = System.getProperty("user.home") + File.separator;
        String shortPath = path.startsWith(home) ? "~" + path.substring(home.length() - 1) : path;
        folder.setText("Local data   ·   " + shortPath);
        folder.setToolTipText(path);
    }

    private void openStorageFolder() {
        try {
            Desktop.getDesktop().open(new File(storage));
        } catch (Exception unavailable) {
            JOptionPane.showMessageDialog(this, "Open this folder in your file manager.\n" + storage,
                    "Local data", JOptionPane.INFORMATION_MESSAGE);
        }
    }
}
