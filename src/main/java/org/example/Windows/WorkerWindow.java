// === WorkerWindow.java ===
package org.example.Windows;

import com.formdev.flatlaf.FlatLightLaf;
import org.example.DAO.WorkerDAO;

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
    private final CardLayout cardLayout;
    private final JPanel mainView;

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

        JPanel tabButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        tabButtons.setBackground(LIGHT_GREEN);

        JButton btnDefects = createModernButton("Zgłoszenia", PRIMARY_COLOR);
        JButton btnHistory = createModernButton("Historia", WARNING_COLOR);
        JButton btnAccount = createModernButton("Moje konto", SUCCESS_COLOR);

        cardLayout = new CardLayout();
        mainView = new JPanel(cardLayout);

        refreshCards();

        btnDefects.addActionListener(e -> cardLayout.show(mainView, "defects"));
        btnHistory.addActionListener(e -> cardLayout.show(mainView, "history"));
        btnAccount.addActionListener(e -> cardLayout.show(mainView, "account"));

        tabButtons.add(btnDefects);
        tabButtons.add(btnHistory);
        tabButtons.add(btnAccount);

        contentPanel.add(tabButtons, BorderLayout.NORTH);
        contentPanel.add(mainView, BorderLayout.CENTER);
        setContentPane(contentPanel);
        setVisible(true);
    }

    private void refreshCards() {
        mainView.removeAll();
        mainView.add(createDefectsCard("Zgłoszone usterki", workerDAO.loadRegistrations(workerId, false), false), "defects");
        mainView.add(createDefectsCard("Historia usterek", workerDAO.loadRegistrations(workerId, true), true), "history");
        mainView.add(createAccountCard(), "account");
        cardLayout.show(mainView, "defects");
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

        String[] columnNames = {"Data", "Usterka", "Opis", "Pokój", "Zgłaszający", "Status"};

        tableModel = new DefaultTableModel(columnNames, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Object[] row : data) {
            Object[] visibleRow = new Object[]{
                    row[0],  // Data
                    row[1],  // Usterka
                    row[2],  // Opis
                    row[3],  // Pokój
                    row[4],  // Zgłaszający
                    row[5]   // Status
            };
            tableModel.addRow(visibleRow);
        }

        JTable localTable = new JTable(tableModel);
        styleTable(localTable);

        localTable.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = localTable.rowAtPoint(e.getPoint());
                    int column = localTable.columnAtPoint(e.getPoint());
                    if (column == 2 && row != -1) {
                        String defect = (String) localTable.getValueAt(row, 1);
                        String description = (String) localTable.getValueAt(row, column);
                        String imagePath = (String) data.get(row)[6];
                        showDefectDetails(defect, description, imagePath);

                    }
                }
            }
        });

        if (!history) {
            this.table = localTable;
        }

        JScrollPane scroll = new JScrollPane(localTable);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(CARD_BACKGROUND);

        card.add(titlePanel, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);

        if (!history) {
            JButton completeBtn = createModernButton("Oznacz jako zakończone", SUCCESS_COLOR);
            completeBtn.setPreferredSize(new Dimension(240, 45));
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

    private void markSelectedAsCompleted() {
        if (table == null) {
            JOptionPane.showMessageDialog(this, "Tabela nie została zainicjalizowana.");
            return;
        }

        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Wybierz zgłoszenie.");
            return;
        }

        try {
            String date = table.getValueAt(row, 0).toString().trim();
            String defect = table.getValueAt(row, 1).toString().trim();
            String room = table.getValueAt(row, 3).toString().trim();

            boolean updated = workerDAO.markAsCompleted(workerId, defect, date, room);
            if (updated) {
                JOptionPane.showMessageDialog(this, "Zgłoszenie zakończone.");
                refreshCards();
            } else {
                JOptionPane.showMessageDialog(this, "Nie udało się oznaczyć zgłoszenia. Spróbuj ponownie.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Wystąpił błąd: " + ex.getMessage());
        }
    }

    private JPanel createLeftAlignedGroup(String labelText, JComponent field) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBackground(CARD_BACKGROUND);

        JLabel label = new JLabel(labelText);
        label.setPreferredSize(new Dimension(150, 30));
        label.setFont(FONT_REGULAR);
        label.setForeground(TEXT_PRIMARY);

        field.setPreferredSize(new Dimension(250, 30));
        field.setFont(FONT_REGULAR);

        panel.add(label);
        panel.add(field);
        return panel;
    }


    private void showDefectDetails(String defectTitle, String description, String imagePath) {
        JDialog dialog = new JDialog(this, "Szczegóły usterki", true);
        dialog.setSize(700, 650);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(CARD_BACKGROUND);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        panel.setBackground(CARD_BACKGROUND);

        JLabel titleLabel = new JLabel(defectTitle);
        titleLabel.setFont(FONT_HEADER);
        titleLabel.setForeground(TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea textArea = new JTextArea(description);
        textArea.setFont(FONT_REGULAR);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setEditable(false);
        textArea.setBackground(CARD_BACKGROUND);
        textArea.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1),
                new EmptyBorder(10, 10, 10, 10)
        ));

        JScrollPane scroll = new JScrollPane(textArea);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(640, 200));
        scroll.setBorder(null);

        JLabel imageLabel = new JLabel();
        imageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        if (imagePath != null && !imagePath.trim().isEmpty()) {
            try {
                File imageFile = new File(imagePath);
                if (imageFile.exists()) {
                    ImageIcon icon = new ImageIcon(imageFile.getAbsolutePath());
                    Image image = icon.getImage();

                    int maxWidth = 640;
                    int maxHeight = 300;

                    int width = image.getWidth(null);
                    int height = image.getHeight(null);

                    if (width > 0 && height > 0) {
                        double scale = Math.min((double) maxWidth / width, (double) maxHeight / height);
                        int scaledWidth = (int) (width * scale);
                        int scaledHeight = (int) (height * scale);

                        Image scaledImage = image.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH);
                        imageLabel.setIcon(new ImageIcon(scaledImage));
                    } else {
                        imageLabel.setText("Nie można załadować obrazu");
                        imageLabel.setForeground(DANGER_COLOR);
                    }
                } else {
                    imageLabel.setText("Plik obrazu nie istnieje: " + imagePath);
                    imageLabel.setForeground(DANGER_COLOR);
                }
            } catch (Exception ex) {
                imageLabel.setText("Błąd ładowania obrazu");
                imageLabel.setForeground(DANGER_COLOR);
                ex.printStackTrace();
            }
        }

        JButton closeButton = createModernButton("Zamknij", PRIMARY_COLOR);
        closeButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        closeButton.addActionListener(e -> dialog.dispose());

        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(15));
        panel.add(scroll);
        panel.add(Box.createVerticalStrut(20));
        panel.add(imageLabel);
        panel.add(Box.createVerticalStrut(20));
        panel.add(closeButton);

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }


    private JPanel createCard() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD_BACKGROUND);
        panel.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1, true), new EmptyBorder(20, 25, 20, 25)));
        return panel;
    }

    private JButton createModernButton(String text, Color bg) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(bg);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setPreferredSize(new Dimension(180, 40));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(10, 20, 10, 20));
        return button;
    }
    private void openChangePasswordDialog() {
        JDialog dialog = new JDialog(this, "Zmień hasło", true);
        dialog.setSize(600, 550);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(CARD_BACKGROUND);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(30, 40, 30, 40));
        form.setBackground(CARD_BACKGROUND);

        // Utwórz pola
        JTextField emailField = new JTextField(workerDAO.getWorkerEmail(workerId));
        emailField.setEnabled(false);
        JPasswordField oldPass = new JPasswordField();
        JPasswordField newPass = new JPasswordField();
        JPasswordField repeatPass = new JPasswordField();

        // Wyrównanie do lewej (owinięte w FlowLayout.LEFT)
        form.add(createLeftAlignedGroup("Email:", emailField));
        form.add(Box.createVerticalStrut(15));
        form.add(createLeftAlignedGroup("Aktualne hasło:", oldPass));
        form.add(Box.createVerticalStrut(15));
        form.add(createLeftAlignedGroup("Nowe hasło:", newPass));
        form.add(Box.createVerticalStrut(15));
        form.add(createLeftAlignedGroup("Powtórz nowe hasło:", repeatPass));
        form.add(Box.createVerticalStrut(25));

        JButton submit = createModernButton("Zmień hasło", SUCCESS_COLOR);
        JButton cancel = createModernButton("Anuluj", DANGER_COLOR);

        submit.setPreferredSize(new Dimension(150, 40));
        cancel.setPreferredSize(new Dimension(130, 40));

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

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.setBackground(CARD_BACKGROUND);
        buttons.add(submit);
        buttons.add(Box.createHorizontalStrut(15));
        buttons.add(cancel);

        form.add(buttons);

        dialog.setContentPane(form);
        dialog.setVisible(true);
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

}

