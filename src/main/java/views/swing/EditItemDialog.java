package views.swing;

import controllers.UserDataController;
import model.ItemStatus;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/** Edits a single item's personal data. Failed saves leave the draft in the dialog. */
public class EditItemDialog extends JDialog {

    private final JTextArea notesArea = new JTextArea(6, 32);
    private final JTextField tagsField = new JTextField(20);
    private final JComboBox<Integer> ratingBox = new JComboBox<>(new Integer[]{0, 1, 2, 3, 4, 5});
    private final JComboBox<ItemStatus> statusBox = new JComboBox<>(ItemStatus.values());
    private final JLabel errorLabel = new JLabel();

    public EditItemDialog(Frame owner, UserDataController controller, String itemId) {
        super(owner, "Edit Item Data", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        setContentPane(content);

        JPanel formPanel = new JPanel(new GridLayout(3, 2, 8, 6));
        formPanel.add(new JLabel("Rating (0 = unrated)"));
        formPanel.add(ratingBox);
        formPanel.add(new JLabel("Status"));
        formPanel.add(statusBox);
        formPanel.add(new JLabel("Tags (comma-separated)"));
        formPanel.add(tagsField);
        add(formPanel, BorderLayout.NORTH);

        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        JScrollPane notesScroll = new JScrollPane(notesArea);
        notesScroll.setBorder(BorderFactory.createTitledBorder("User Notes"));
        add(notesScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 6));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton saveButton = new JButton("Save");
        JButton cancelButton = new JButton("Cancel");
        saveButton.addActionListener(e -> {
            Set<String> tags = Arrays.stream(tagsField.getText().split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
            try {
                controller.saveItemData(itemId, notesArea.getText(), (Integer) ratingBox.getSelectedItem(),
                        ((ItemStatus) statusBox.getSelectedItem()).name(), tags);
                dispose();
            } catch (RuntimeException failure) {
                errorLabel.setText("Could not save. " + failure.getMessage());
                errorLabel.setToolTipText(errorLabel.getText());
            }
        });
        cancelButton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(saveButton);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        buttons.add(cancelButton);
        buttons.add(saveButton);
        footer.add(errorLabel, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(owner);
    }

    /** Populate a draft before displaying the editor. */
    public void prefillData(String notes, int rating, String status) {
        notesArea.setText(notes);
        notesArea.setCaretPosition(0);
        ratingBox.setSelectedItem(rating);
        try {
            statusBox.setSelectedItem(status == null ? ItemStatus.TO_EXPLORE : ItemStatus.valueOf(status));
        } catch (IllegalArgumentException ignored) {
            statusBox.setSelectedItem(ItemStatus.TO_EXPLORE);
        }
    }

    /** Populate the current personal tags without changing catalog tags. */
    public void prefillTags(Set<String> tags) {
        tagsField.setText(String.join(", ", tags.stream().sorted().toList()));
        tagsField.setCaretPosition(0);
    }
}
