// === WorkerWindow.java ===
package org.example;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.sql.Connection;
import java.util.List;

public class WorkerWindow extends JFrame {
    private final Connection connection;
    private final int workerId;
    private final WorkerDAO workerDAO;
    private JTable table;
    private DefaultTableModel tableModel;
    private final JPanel contentPanel;
    private final JTabbedPane tabbedPane;

    private static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 24);
    private static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Color PRIMARY_COLOR = new Color(74, 144, 226);
    private static final Color SUCCESS_COLOR = new Color(76, 175, 80);
    private static final Color WARNING_COLOR = new Color(255, 152, 0);
    private static final Color DANGER_COLOR = new Color(244, 67, 54);
    private static final Color LIGHT_GREEN = new Color(210, 232, 209);
    private static final Color CARD_BACKGROUND = Color.WHITE;
    private static final Color TEXT_PRIMARY = new Color(33, 37, 41);
    private static final Color TEXT_SECONDARY = new Color(108, 117, 125);
    private static final Color BORDER_COLOR = new Color(222, 226, 230);

    public WorkerWindow(Connection connection, int workerId) {
        this.connection = connection;
        this.workerId = workerId;
        this.workerDAO = new WorkerDAO(connection);

        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception ignored) {}

        setTitle("Panel Pracownika");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(LIGHT_GREEN);
        contentPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(FONT_REGULAR);
        tabbedPane.addTab("Zgłoszenia", createDefectsCard("Zgłoszone usterki", workerDAO.loadRegistrations(workerId, false), false));
        tabbedPane.addTab("Historia", createDefectsCard("Historia usterek", workerDAO.loadRegistrations(workerId, true), true));
        tabbedPane.addTab("Moje konto", createAccountCard());

        contentPanel.add(tabbedPane, BorderLayout.CENTER);
        setContentPane(contentPanel);
        setVisible(true);
    }

    private JPanel createDefectsCard(String title, List<Object[]> data, boolean history) {
        JPanel card = createCard();
        card.setLayout(new BorderLayout());

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(FONT_HEADER);
        titleLabel.setForeground(TEXT_PRIMARY);
        titleLabel.setBorder(new EmptyBorder(0, 0, 15, 0));

        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(CARD_BACKGROUND);
        titlePanel.add(titleLabel);

        tableModel = new DefaultTableModel(new String[]{"Data", "Usterka", "Opis", "Pokój", "Zgłaszający", "Status", "Zdjęcie"}, 0) {
            public boolean isCellEditable(int row, int column) {
                return column == 6;
            }
        };
        for (Object[] row : data) tableModel.addRow(row);

        table = new JTable(tableModel);
        styleTable(table);
        table.getColumn("Zdjęcie").setCellRenderer(new ShowButtonRenderer());
        table.getColumn("Zdjęcie").setCellEditor(new ShowButtonEditor(new JCheckBox()));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(CARD_BACKGROUND);

        card.add(titlePanel, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);

        if (!history) {
            JButton completeBtn = createModernButton("Oznacz jako zakończone", SUCCESS_COLOR);
            completeBtn.addActionListener(e -> markSelectedAsCompleted());
            JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            bottomPanel.setBackground(CARD_BACKGROUND);
            bottomPanel.add(completeBtn);
            card.add(bottomPanel, BorderLayout.SOUTH);
        }

        return card;
    }

    private JPanel createAccountCard() {
        JPanel card = createCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel("Moje konto");
        titleLabel.setFont(FONT_HEADER);
        titleLabel.setForeground(TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(titleLabel);
        card.add(Box.createVerticalStrut(20));

        List<String[]> details = workerDAO.getWorkerAccountDetails(workerId);
        for (String[] pair : details) {
            JLabel label = new JLabel(pair[0] + ": " + pair[1]);
            label.setFont(FONT_REGULAR);
            label.setForeground(TEXT_SECONDARY);
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(label);
            card.add(Box.createVerticalStrut(10));
        }

        JButton changePassBtn = createModernButton("Zmień hasło", WARNING_COLOR);
        changePassBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        changePassBtn.addActionListener(e -> openChangePasswordDialog());

        card.add(Box.createVerticalStrut(20));
        card.add(changePassBtn);
        return card;
    }

    private void openChangePasswordDialog() {
        JDialog dialog = new JDialog(this, "Zmień hasło", true);
        dialog.setSize(450, 400);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(CARD_BACKGROUND);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(30, 30, 30, 30));
        form.setBackground(CARD_BACKGROUND);

        JTextField emailField = new JTextField(workerDAO.getWorkerEmail(workerId));
        emailField.setEnabled(false);
        JPasswordField oldPass = new JPasswordField();
        JPasswordField newPass = new JPasswordField();
        JPasswordField repeatPass = new JPasswordField();

        form.add(createFieldGroup("Email:", emailField));
        form.add(Box.createVerticalStrut(15));
        form.add(createFieldGroup("Aktualne hasło:", oldPass));
        form.add(Box.createVerticalStrut(15));
        form.add(createFieldGroup("Nowe hasło:", newPass));
        form.add(Box.createVerticalStrut(15));
        form.add(createFieldGroup("Powtórz nowe hasło:", repeatPass));
        form.add(Box.createVerticalStrut(25));

        JButton submit = createModernButton("Zmień hasło", SUCCESS_COLOR);
        JButton cancel = createModernButton("Anuluj", DANGER_COLOR);

        submit.addActionListener(e -> {
            String current = new String(oldPass.getPassword());
            String newp = new String(newPass.getPassword());
            String repeat = new String(repeatPass.getPassword());

            if (current.isEmpty() || newp.isEmpty() || repeat.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Wypełnij wszystkie pola.");
                return;
            }
            if (!newp.equals(repeat)) {
                JOptionPane.showMessageDialog(dialog, "Nowe hasła nie są zgodne.");
                return;
            }
            if (newp.length() < 6) {
                JOptionPane.showMessageDialog(dialog, "Hasło musi mieć co najmniej 6 znaków.");
                return;
            }

            boolean success = workerDAO.updateWorkerPassword(workerId, current, newp);
            if (success) {
                JOptionPane.showMessageDialog(dialog, "Hasło zmienione.");
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog, "Błędne aktualne hasło.");
            }
        });

        cancel.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttons.setBackground(CARD_BACKGROUND);
        buttons.add(submit);
        buttons.add(cancel);

        form.add(buttons);
        dialog.add(form);
        dialog.setVisible(true);
    }

    private JPanel createFieldGroup(String label, JComponent component) {
        JPanel group = new JPanel();
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.setBackground(CARD_BACKGROUND);

        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setFont(FONT_REGULAR);
        fieldLabel.setForeground(TEXT_PRIMARY);
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        component.setMaximumSize(new Dimension(300, 35));

        group.add(fieldLabel);
        group.add(Box.createVerticalStrut(5));
        group.add(component);
        return group;
    }

    private JButton createModernButton(String text, Color bg) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(bg);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setPreferredSize(new Dimension(150, 40));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(10, 20, 10, 20));
        return button;
    }

    private JPanel createCard() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD_BACKGROUND);
        panel.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1, true), new EmptyBorder(20, 25, 20, 25)));
        return panel;
    }

    private void styleTable(JTable table) {
        table.setFont(FONT_REGULAR);
        table.setRowHeight(35);
        table.setGridColor(BORDER_COLOR);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setSelectionBackground(new Color(200, 220, 240));

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 14));
        header.setBackground(LIGHT_GREEN);
        header.setForeground(TEXT_PRIMARY);
        header.setReorderingAllowed(false);

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setFont(FONT_REGULAR);
                c.setBackground(row % 2 == 0 ? CARD_BACKGROUND : LIGHT_GREEN);
                c.setForeground(TEXT_PRIMARY);

                if (column == 5 && value != null) {
                    if (value.toString().equals("Zakończone")) {
                        c.setForeground(SUCCESS_COLOR);
                        c.setFont(c.getFont().deriveFont(Font.BOLD));
                    } else if (value.toString().equals("W toku")) {
                        c.setForeground(WARNING_COLOR);
                        c.setFont(c.getFont().deriveFont(Font.BOLD));
                    }
                }

                setBorder(new EmptyBorder(5, 10, 5, 10));
                return c;
            }
        });
    }

    private void markSelectedAsCompleted() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Wybierz zgłoszenie.");
            return;
        }

        String date = (String) tableModel.getValueAt(row, 0);
        String defect = (String) tableModel.getValueAt(row, 1);
        String room = (String) tableModel.getValueAt(row, 3);

        boolean updated = workerDAO.markAsCompleted(workerId, defect, date, room);
        if (updated) {
            JOptionPane.showMessageDialog(this, "Zgłoszenie zakończone.");
            tabbedPane.setComponentAt(0, createDefectsCard("Zgłoszone usterki", workerDAO.loadRegistrations(workerId, false), false));
        } else {
            JOptionPane.showMessageDialog(this, "Nie udało się oznaczyć zgłoszenia.");
        }
    }

    private class ShowButtonRenderer extends JButton implements TableCellRenderer {
        public ShowButtonRenderer() {
            setOpaque(true);
            setText("Pokaż");
            setFont(FONT_REGULAR);
            setBackground(PRIMARY_COLOR);
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            return this;
        }
    }

    private class ShowButtonEditor extends DefaultCellEditor {
        private final JButton button = new JButton("Pokaż");
        private String imageUrl;

        public ShowButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button.setFont(FONT_REGULAR);
            button.setBackground(PRIMARY_COLOR);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setBorderPainted(false);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.addActionListener(e -> showImageDialog(imageUrl));
        }

        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            imageUrl = (String) table.getModel().getValueAt(row, 6);
            return button;
        }

        public Object getCellEditorValue() {
            return "Pokaż";
        }
    }

    private void showImageDialog(String imagePath) {
        File file = new File("images/" + imagePath);
        if (!file.exists()) {
            JOptionPane.showMessageDialog(this, "Plik obrazu nie istnieje: " + file.getPath());
            return;
        }

        ImageIcon icon = new ImageIcon(file.getAbsolutePath());
        JLabel label = new JLabel(icon);
        JScrollPane scrollPane = new JScrollPane(label);
        scrollPane.setPreferredSize(new Dimension(500, 500));

        JOptionPane.showMessageDialog(this, scrollPane, "Podgląd zdjęcia", JOptionPane.PLAIN_MESSAGE);
    }
}
