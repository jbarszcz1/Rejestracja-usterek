package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.RoomDAO;
import org.example.Models.Room;

import javax.swing.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class RoomPanel extends AbstractPanel<Room> {

    private final RoomDAO roomDAO;

    public RoomPanel(Connection connection) {
        super(new String[]{"Nazwa pokoju", "Segment", "Piętro"});
        this.roomDAO = new RoomDAO(connection);

        setupActions();
        refreshData();
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> showRoomForm(null));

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

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2 && table.getSelectedRow() != -1) {
                    int row = table.getSelectedRow();

                    String roomName = (String) model.getValueAt(row, 0);

                    Object segmentObj = model.getValueAt(row, 1);
                    String segment = null;
                    if (segmentObj != null && !segmentObj.toString().trim().isEmpty()) {
                        segment = segmentObj.toString().trim();
                    }

                    Object floorObj = model.getValueAt(row, 2);
                    int floor = 0;
                    try {
                        floor = Integer.parseInt(floorObj.toString().trim());
                    } catch (NumberFormatException ex) {
                        JOptionPane.showMessageDialog(RoomPanel.this, "Niepoprawne piętro: " + floorObj);
                        return;
                    }

                    Room selected = new Room(roomName, segment, floor);
                    showRoomForm(selected);
                }
            }
        });
    }

    private void showRoomForm(Room existing) {
        JTextField roomNameField = new JTextField();
        JTextField segmentField = new JTextField();
        JTextField floorField = new JTextField();

        if (existing != null) {
            roomNameField.setText(existing.getRoomName());
            segmentField.setText(existing.getSegment() != null ? existing.getSegment() : "");
            floorField.setText(String.valueOf(existing.getFloorNumber()));
            roomNameField.setEditable(false);
        }

        JPanel panel = createStyledForm(
                new String[]{"Nazwa pokoju", "Segment", "Piętro"},
                new JComponent[]{roomNameField, segmentField, floorField}
        );

        int result = JOptionPane.showConfirmDialog(this, panel,
                existing == null ? "Dodaj pokój" : "Edytuj pokój",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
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
