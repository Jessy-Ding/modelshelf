package views.swing;

import app.AppPaths;
import controllers.ListController;
import model.SavedList;
import views.ListView;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Manage multiple saved lists. List choices use IDs and entry rows use their position. */
public class ListPanel extends JPanel implements ListView {
    private final ListController controller;
    private final JComboBox<SavedList> chooser = new JComboBox<>();
    private final JList<String> entries = new JList<>();
    private final JLabel status = new JLabel();
    private final JButton delete = new JButton("Delete list");
    private final JButton undo = new JButton("Undo delete");
    private final JButton statistics = new JButton("View statistics");
    private final JButton open = new JButton("Open item");
    private final JButton up = new JButton("Move up");
    private final JButton down = new JButton("Move down");
    private final JButton remove = new JButton("Remove selected");
    private final JButton save = new JButton("Save all lists");
    private final JButton export = new JButton("Export CSV");
    private boolean rebuilding;
    private Consumer<String> openItem;

    public ListPanel(ListController controller) {
        super(new BorderLayout(12, 12));
        this.controller = controller;
        setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
        JPanel header = new JPanel(new BorderLayout(12, 0));
        JLabel title = new JLabel("Active list");
        title.setLabelFor(chooser);
        header.add(title, BorderLayout.WEST);
        header.add(chooser, BorderLayout.CENTER);
        JButton create = new JButton("New list");
        JPanel actions = new JPanel(new GridLayout(1, 3, 6, 0));
        actions.add(statistics);
        actions.add(create);
        delete.setForeground(new Color(0xA42C34));
        delete.setToolTipText("Delete the active list while keeping all catalog items and personal data.");
        actions.add(delete);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        chooser.setRenderer(new PlainRenderer());
        entries.setCellRenderer(new PlainRenderer());
        entries.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        entries.setFixedCellHeight(32);
        entries.getAccessibleContext().setAccessibleName("List entries");
        entries.addListSelectionListener(e -> updateButtons());
        entries.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(event)
                        && !entries.isSelectionEmpty()
                        && entries.getCellBounds(entries.getSelectedIndex(), entries.getSelectedIndex())
                                .contains(event.getPoint())) {
                    open.doClick();
                }
            }
        });
        JPanel body = new JPanel(new BorderLayout(8, 8));
        body.add(new JScrollPane(entries), BorderLayout.CENTER);
        JPanel rowActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        for (JButton button : List.of(open, up, down, remove)) {
            rowActions.add(button);
        }
        body.add(rowActions, BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.add(status, BorderLayout.CENTER);
        JButton load = new JButton("Load JSON");
        JPanel fileActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        fileActions.add(undo);
        fileActions.add(load);
        fileActions.add(export);
        fileActions.add(save);
        footer.add(fileActions, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        chooser.addActionListener(event -> {
            if (!rebuilding && chooser.getSelectedItem() instanceof SavedList selected) {
                controller.setActiveList(selected.getId());
            }
        });
        create.addActionListener(e -> runAction(this::createList));
        delete.addActionListener(e -> runAction(() -> {
            SavedList target = controller.getActiveList();
            if (target != null && confirmDelete(target) && controller.getActiveList() == target) {
                controller.deleteActiveList();
            }
        }));
        undo.addActionListener(e -> runAction(controller::undoDeleteList));
        open.addActionListener(e -> runAction(() -> openItem.accept(selectedId())));
        up.addActionListener(e -> runAction(() -> move(-1)));
        down.addActionListener(e -> runAction(() -> move(1)));
        remove.addActionListener(e -> runAction(() -> controller.removeSelectedItemFromList(selectedId())));
        load.addActionListener(e -> runAction(this::loadLists));
        export.addActionListener(e -> runAction(this::exportList));
        save.addActionListener(e -> runAction(this::saveLists));
        updateButtons();
    }

    public void setStatisticsListener(Consumer<String> listener) {
        statistics.addActionListener(e -> listener.accept(controller.getActiveList().getId()));
        updateButtons();
    }

    public void setOpenItemListener(Consumer<String> listener) {
        openItem = listener;
        updateButtons();
    }

    /** Also used when adding a catalog item before the user has created their first list. */
    public boolean createList() {
        String name = JOptionPane.showInputDialog(this, "New list name");
        if (name == null) {
            return false;
        }
        controller.createNewList(name.trim());
        return true;
    }

    boolean confirmDelete(SavedList list) {
        int count = list.getEntries().size();
        String description = "Delete “" + list.getName() + "” (" + count + (count == 1 ? " item" : " items") + ")?";
        JTextArea message = new JTextArea(description + "\n\n"
                + "Catalog items, notes, ratings and other lists will stay intact.\n"
                + "You can undo this until you save all lists.", 0, 38);
        message.setFont(UIManager.getFont("Label.font"));
        message.setEditable(false);
        message.setOpaque(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        String[] options = {"Cancel", "Delete list"};
        return JOptionPane.showOptionDialog(this, message, "Delete list",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[0]) == 1;
    }

    private void runAction(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException failure) {
            JOptionPane.showMessageDialog(this, failure.getMessage(), "Lists", JOptionPane.WARNING_MESSAGE);
        }
    }

    private String selectedId() {
        return controller.getActiveList().getEntries().get(entries.getSelectedIndex()).getItemId();
    }

    private void move(int delta) {
        int index = entries.getSelectedIndex() + delta;
        controller.moveEntry(selectedId(), index);
        entries.setSelectedIndex(index);
        entries.ensureIndexIsVisible(index);
    }

    private void saveLists() {
        controller.saveCurrentList();
        status.setText("All lists saved");
        status.setToolTipText(AppPaths.listsPath());
    }

    /** Called before replacing the workspace or closing the last window. */
    public boolean canLeave() {
        if (!controller.hasUnsavedChanges()) {
            return true;
        }
        int answer = JOptionPane.showOptionDialog(this, "Save changes to your lists?", "Unsaved lists",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                new String[]{"Save", "Discard", "Cancel"}, "Save");
        if (answer == 0) {
            runAction(this::saveLists);
            return !controller.hasUnsavedChanges();
        }
        return answer == 1;
    }

    private void loadLists() {
        JFileChooser files = new JFileChooser(AppPaths.userDirectory().toFile());
        files.setFileFilter(new FileNameExtensionFilter("Saved lists (*.json)", "json"));
        if (files.showOpenDialog(this) != JFileChooser.APPROVE_OPTION || !canLeave()) {
            return;
        }
        File file = files.getSelectedFile();
        if (!file.isFile()) {
            throw new IllegalArgumentException("Choose an existing JSON file.");
        }
        controller.loadList(file.getAbsolutePath());
    }

    private void exportList() {
        JFileChooser files = new JFileChooser(AppPaths.userDirectory().toFile());
        files.setFileFilter(new FileNameExtensionFilter("CSV files (*.csv)", "csv"));
        files.setSelectedFile(new File(AppPaths.defaultCsvExportPath()));
        if (files.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = files.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            file = new File(file.getAbsolutePath() + ".csv");
        }
        if (file.exists() && JOptionPane.showConfirmDialog(this, "Replace " + file.getName() + "?",
                "Export CSV", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        controller.exportToCsv(file.getAbsolutePath());
        JOptionPane.showMessageDialog(this, "Exported to " + file);
    }

    private void updateButtons() {
        int index = entries.getSelectedIndex();
        open.setEnabled(index >= 0 && openItem != null);
        up.setEnabled(index > 0);
        down.setEnabled(index >= 0 && index + 1 < entries.getModel().getSize());
        remove.setEnabled(index >= 0);
        statistics.setEnabled(controller.getActiveList() != null && statistics.getActionListeners().length > 0);
        delete.setEnabled(controller.getActiveList() != null);
        SavedList pending = controller.lastDeletedList();
        undo.setVisible(pending != null);
        undo.setEnabled(pending != null);
        undo.setToolTipText(pending == null ? null : "Restore “" + pending.getName() + "”");
        save.setEnabled(controller.getActiveList() != null || controller.hasUnsavedChanges());
        export.setEnabled(controller.getActiveList() != null);
        chooser.setEnabled(controller.getActiveList() != null);
    }

    @Override
    public void displayList(String listName, List<String> items) {
        rebuilding = true;
        try {
            List<SavedList> lists = controller.getSavedLists();
            chooser.setModel(new DefaultComboBoxModel<>(lists.toArray(SavedList[]::new)));
            chooser.setSelectedIndex(lists.isEmpty() ? -1 : lists.indexOf(controller.getActiveList()));
        } finally {
            rebuilding = false;
        }
        entries.setListData(items.toArray(String[]::new));
        status.setToolTipText(null);
        String summary = controller.getActiveList() == null
                ? (controller.hasUnsavedChanges() ? "No lists" : "Create a list or load a JSON file")
                : items.size() + (items.size() == 1 ? " item" : " items");
        status.setText(summary + (controller.hasUnsavedChanges() ? "   •   Unsaved changes" : ""));
        updateButtons();
    }

    private static class PlainRenderer extends DefaultListCellRenderer {
        private PlainRenderer() {
            putClientProperty("html.disable", Boolean.TRUE);
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean selected, boolean focused) {
            Object label = value instanceof SavedList saved ? saved.getName() : value;
            return super.getListCellRendererComponent(list, label, index, selected, focused);
        }
    }
}
