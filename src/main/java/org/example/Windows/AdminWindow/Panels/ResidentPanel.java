package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.ResidentDAO;
import org.example.DAO.RoomDAO;
import org.example.Models.Resident;
import org.example.Models.Room;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResidentPanel extends AbstractPanel<Resident> {

    private final ResidentDAO residentDAO;
    private final RoomDAO roomDAO;
    private final Connection connection;

    private Map<String, Integer> roomNameToId = new HashMap<>();

    // Stałe kolorów (dopasuj do swoich)
    private static final Color CARD_BACKGROUND = new Color(245, 245, 245);
    private static final Color PRIMARY_COLOR = new Color(33, 150, 243);
    private static final Color TEXT_SECONDARY = new Color(117, 117, 117);
    private static final Color SUCCESS_COLOR = new Color(76, 175, 80);

    public ResidentPanel(Connection connection) {
        super(new String[]{"Email", "Imię", "Nazwisko", "Pokój"});
        this.connection = connection;
        this.residentDAO = new ResidentDAO(connection);
        this.roomDAO = new RoomDAO(connection);

        loadRooms();
        setupActions();
        refreshData();
    }

    private void loadRooms() {
        roomNameToId.clear();
        try {
            List<Room> rooms = roomDAO.getAllRooms();
            for (Room r : rooms) {
                int id = roomDAO.getRoomIdByName(r.getRoomName());
                roomNameToId.put(r.getRoomName(), id);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd wczytywania pokoi: " + e.getMessage());
        }
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> showResidentForm(null));

        editButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz mieszkańca do edycji.");
                return;
            }

            String email = (String) model.getValueAt(selectedRow, 0);
            String firstName = (String) model.getValueAt(selectedRow, 1);
            String lastName = (String) model.getValueAt(selectedRow, 2);
            String roomName = (String) model.getValueAt(selectedRow, 3);

            Integer roomId = null;
            if (roomName != null && !roomName.isEmpty()) {
                roomId = roomNameToId.get(roomName);
            }

            Resident selected = new Resident(email, firstName, lastName, roomId);

            showResidentForm(selected);
        });

        deleteButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz mieszkańca do usunięcia.");
                return;
            }
            String email = (String) model.getValueAt(selectedRow, 0);
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Czy na pewno chcesz usunąć mieszkańca o emailu: " + email + "?",
                    "Potwierdź", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    residentDAO.deleteByEmail(email);
                    refreshData();
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Błąd usuwania: " + ex.getMessage());
                }
            }
        });

        refreshButton.addActionListener(e -> {
            loadRooms();  // odśwież listę pokoi na wypadek zmian
            refreshData();
        });
    }

    private void showResidentForm(Resident existing) {
        JDialog dialog = createModernDialog(
                existing == null ? "Dodaj mieszkańca" : "Edytuj mieszkańca",
                300, 450
        );

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(CARD_BACKGROUND);
        formPanel.setBorder(new EmptyBorder(20, 30, 20, 30));

        JTextField emailField = createStyledTextField();
        JTextField firstNameField = createStyledTextField();
        JTextField lastNameField = createStyledTextField();

        JComboBox<String> roomComboBox = new JComboBox<>();
        roomComboBox.addItem(""); // opcja brak pokoju
        for (String roomName : roomNameToId.keySet()) {
            roomComboBox.addItem(roomName);
        }

        if (existing != null) {
            emailField.setText(existing.getEmail());
            firstNameField.setText(existing.getFirstName());
            lastNameField.setText(existing.getLastName());
            emailField.setEditable(false);

            if (existing.getRoomId() != null) {
                try {
                    String roomName = roomDAO.getRoomNameById(existing.getRoomId());
                    roomComboBox.setSelectedItem(roomName);
                } catch (SQLException e) {
                    roomComboBox.setSelectedItem("");
                }
            }
        }

        formPanel.add(createLabeledField("Email:", emailField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createLabeledField("Imię:", firstNameField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createLabeledField("Nazwisko:", lastNameField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createLabeledField("Pokój:", roomComboBox));
        formPanel.add(Box.createVerticalStrut(20));

        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(CARD_BACKGROUND);
        JButton submitButton = createModernButton(existing == null ? "Dodaj" : "Zapisz", SUCCESS_COLOR);
        JButton cancelButton = createModernButton("Anuluj", TEXT_SECONDARY);
        buttonPanel.add(submitButton);
        buttonPanel.add(cancelButton);

        dialog.setLayout(new BorderLayout());
        dialog.add(formPanel, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        final boolean[] confirmed = {false};

        submitButton.addActionListener(ev -> {
            String email = emailField.getText().trim();
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String selectedRoomName = (String) roomComboBox.getSelectedItem();

            if (email.isEmpty() || firstName.isEmpty() || lastName.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Proszę wypełnić wszystkie pola.", "Walidacja", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (existing == null && !email.endsWith("@pw.edu.pl")) {
                JOptionPane.showMessageDialog(dialog, "Email musi kończyć się na @pw.edu.pl", "Nieprawidłowy email", JOptionPane.WARNING_MESSAGE);
                return;
            }

            confirmed[0] = true;
            dialog.dispose();
        });

        cancelButton.addActionListener(ev -> dialog.dispose());

        dialog.pack();
        dialog.setMinimumSize(new Dimension(300, 450));  // Ustaw minimalny rozmiar
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        if (!confirmed[0]) return;

        String email = emailField.getText().trim();
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        Integer roomId = null;

        String selectedRoomName = (String) roomComboBox.getSelectedItem();
        if (selectedRoomName != null && !selectedRoomName.isEmpty()) {
            roomId = roomNameToId.get(selectedRoomName);
        }

        Resident resident = new Resident(email, firstName, lastName, roomId);

        try {
            if (existing == null) {
                if (residentDAO.existsByEmail(email)) {
                    JOptionPane.showMessageDialog(this, "Email już istnieje.");
                    return;
                }
                residentDAO.insert(resident);
            } else {
                residentDAO.update(resident);
            }
            refreshData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Błąd zapisu: " + ex.getMessage());
        }
    }

    // Pomocnicza metoda do tworzenia pola z etykietą w panelu BoxLayout Y_AXIS
    private JPanel createLabeledField(String labelText, JComponent field) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CARD_BACKGROUND);
        JLabel label = new JLabel(labelText);
        label.setForeground(TEXT_SECONDARY);
        panel.add(label, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    // Stylizowany JTextField
    private JTextField createStyledTextField() {
        JTextField tf = new JTextField();
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tf.setBackground(Color.WHITE);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARY_COLOR),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)
        ));
        return tf;
    }

    // Stylizowany JButton
    private JButton createModernButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        btn.setForeground(Color.WHITE);
        btn.setBackground(color);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        return btn;
    }

    // Nowoczesny dialog
    private JDialog createModernDialog(String title, int width, int height) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), title, true);
        dialog.setSize(width, height);
        dialog.setResizable(false);
        dialog.getContentPane().setBackground(CARD_BACKGROUND);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        return dialog;
    }

    @Override
    protected void refreshData() {
        model.setRowCount(0);
        try {
            List<Resident> residents = residentDAO.getAllResidents();
            for (Resident r : residents) {
                String roomName = "";
                if (r.getRoomId() != null) {
                    try {
                        roomName = roomDAO.getRoomNameById(r.getRoomId());
                    } catch (SQLException ex) {
                        roomName = "Nieznany pokój";
                    }
                }
                model.addRow(new Object[]{
                        r.getEmail(),
                        r.getFirstName(),
                        r.getLastName(),
                        roomName
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd wczytywania mieszkańców: " + e.getMessage());
        }
    }
}
