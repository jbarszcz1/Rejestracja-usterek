package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.RoomDAO;
import org.example.Models.Room;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class RoomPanel extends AbstractPanel<Room> {

    private final RoomDAO roomDAO;

    // Kolory i stylizacja, analogicznie jak w ResidentPanel
    private static final Color CARD_BACKGROUND = new Color(245, 245, 245);
    private static final Color PRIMARY_COLOR = new Color(33, 150, 243);
    private static final Color TEXT_SECONDARY = new Color(117, 117, 117);
    private static final Color SUCCESS_COLOR = new Color(76, 175, 80);

    public RoomPanel(Connection connection) {
        super(new String[]{"Nazwa pokoju", "Segment", "Piętro"});
        this.roomDAO = new RoomDAO(connection);

        setupActions();
        refreshData();
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> showRoomForm(null));

        editButton.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz pokój do edycji.");
                return;
            }

            String roomName = (String) model.getValueAt(row, 0);

            Object segmentObj = model.getValueAt(row, 1);
            String segment = (segmentObj != null && !segmentObj.toString().trim().isEmpty())
                    ? segmentObj.toString().trim()
                    : null;

            Object floorObj = model.getValueAt(row, 2);
            int floor;
            try {
                floor = Integer.parseInt(floorObj.toString().trim());
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Niepoprawne piętro: " + floorObj);
                return;
            }

            Room selected = new Room(roomName, segment, floor);
            showRoomForm(selected);
        });

        deleteButton.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz pokój do usunięcia.");
                return;
            }
            String roomName = (String) model.getValueAt(row, 0);
            int confirm = JOptionPane.showConfirmDialog(this, "Czy na pewno chcesz usunąć pokój: " + roomName + "?", "Potwierdź", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    roomDAO.deleteByRoomName(roomName);
                    refreshData();
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Błąd usuwania: " + ex.getMessage());
                }
            }
        });

        refreshButton.addActionListener(e -> refreshData());
    }

    private void showRoomForm(Room existing) {
        JDialog dialog = createModernDialog(
                existing == null ? "Dodaj pokój" : "Edytuj pokój",
                350, 300
        );

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(CARD_BACKGROUND);
        formPanel.setBorder(new EmptyBorder(20, 30, 20, 30));

        JTextField roomNameField = createStyledTextField();
        JTextField segmentField = createStyledTextField();
        JTextField floorField = createStyledTextField();

        if (existing != null) {
            roomNameField.setText(existing.getRoomName());
            segmentField.setText(existing.getSegment() != null ? existing.getSegment() : "");
            floorField.setText(String.valueOf(existing.getFloorNumber()));
            roomNameField.setEditable(false);
        }

        formPanel.add(createLabeledField("Nazwa pokoju:", roomNameField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createLabeledField("Segment:", segmentField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createLabeledField("Piętro:", floorField));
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
            String roomName = roomNameField.getText().trim();
            String segment = segmentField.getText().trim();
            String floorStr = floorField.getText().trim();

            if (roomName.isEmpty() || floorStr.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Proszę wypełnić wszystkie wymagane pola.", "Walidacja", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int floorNumber;
            try {
                floorNumber = Integer.parseInt(floorStr);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(dialog, "Piętro musi być liczbą całkowitą.", "Walidacja", JOptionPane.WARNING_MESSAGE);
                return;
            }

            confirmed[0] = true;
            dialog.dispose();
        });

        cancelButton.addActionListener(ev -> dialog.dispose());

        dialog.pack();
        dialog.setMinimumSize(new Dimension(350, 300));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        if (!confirmed[0]) return;

        try {
            String segment = segmentField.getText().trim();
            if (segment.isEmpty()) segment = null;

            Room room = new Room(
                    roomNameField.getText().trim(),
                    segment,
                    Integer.parseInt(floorField.getText().trim())
            );

            if (existing == null) {
                roomDAO.insert(room);
            } else {
                roomDAO.update(room);
            }
            refreshData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Błąd zapisu: " + ex.getMessage());
        }
    }

    private JPanel createLabeledField(String labelText, JComponent field) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CARD_BACKGROUND);
        JLabel label = new JLabel(labelText);
        label.setForeground(TEXT_SECONDARY);
        panel.add(label, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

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

    private JButton createModernButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        btn.setForeground(Color.WHITE);
        btn.setBackground(color);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        return btn;
    }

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
            List<Room> rooms = roomDAO.getAllRooms();
            for (Room room : rooms) {
                model.addRow(new Object[]{
                        room.getRoomName(),
                        room.getSegment(),
                        room.getFloorNumber()
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd wczytywania pokoi: " + e.getMessage());
        }
    }
}
