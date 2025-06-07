package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.*;
import org.example.Models.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class RegistrationPanel extends AbstractPanel<Registration> {

    private final RegistrationDAO registrationDAO;
    private final RoomDAO roomDAO;
    private final ResidentDAO residentDAO;
    private final WorkerDAO workerDAO;
    private final Connection connection;

    private List<Worker> workersList;
    private List<Room> roomsList;
    private List<Resident> residentsList;

    public RegistrationPanel(Connection connection) {
        super(new String[]{"ID", "Data", "Nazwa usterki", "Miejsce", "Zgłaszający", "Status",
                "Przypisany pracownik", "Przypisz pracownika", "Akcja"});
        this.connection = connection;
        this.registrationDAO = new RegistrationDAO(connection);
        this.roomDAO = new RoomDAO(connection);
        this.residentDAO = new ResidentDAO(connection);
        this.workerDAO = new WorkerDAO(connection);

        try {
            workersList = workerDAO.getAllWorkers();
            roomsList = roomDAO.getAllRooms();
            residentsList = residentDAO.getAllResidents();
        } catch (SQLException e) {
            workersList = List.of();
            roomsList = List.of();
            residentsList = List.of();
            JOptionPane.showMessageDialog(this, "Błąd wczytywania danych: " + e.getMessage());
        }

        model = new DefaultTableModel(new String[]{
                "ID", "Data", "Nazwa usterki", "Miejsce", "Zgłaszający", "Status",
                "Przypisany pracownik", "Przypisz pracownika", "Akcja"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // Allow editing only worker assignment and button columns
                return column == 7 || column == 8;
            }
        };
        table.setModel(model);

        setupWorkerAssignmentColumn();

        // Hide ID column
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setWidth(0);
        table.getColumnModel().getColumn(0).setPreferredWidth(0);

        // Button renderer/editor for "Akcja"
        table.getColumnModel().getColumn(8).setCellRenderer(new ButtonRenderer());
        table.getColumnModel().getColumn(8).setCellEditor(new ButtonEditor(new JCheckBox()));

        // Status color renderer
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusRenderer());

        setupActions();
        refreshData();
    }

    private void setupWorkerAssignmentColumn() {
        JComboBox<Worker> workerComboBox = new JComboBox<>(workersList.toArray(new Worker[0]));
        workerComboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Worker) {
                    setText(((Worker) value).getFirstName());
                } else {
                    setText("");
                }
                return this;
            }
        });
        table.getColumnModel().getColumn(7).setCellEditor(new DefaultCellEditor(workerComboBox));
        table.getColumnModel().getColumn(7).setCellRenderer(new WorkerComboBoxRenderer());
    }

    private void showRegistrationForm(Registration existingRegistration) {
        JTextField dateField = new JTextField();
        JTextField defectNameField = new JTextField();
        JTextField imageUrlField = new JTextField();
        JTextField descriptionField = new JTextField();

        JComboBox<Room> roomComboBox = new JComboBox<>(roomsList.toArray(new Room[0]));
        JComboBox<Resident> residentComboBox = new JComboBox<>(residentsList.toArray(new Resident[0]));

        roomComboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Room) {
                    setText(((Room) value).getRoomName());
                } else {
                    setText("");
                }
                return this;
            }
        });

        residentComboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Resident) {
                    setText(((Resident) value).getEmail());
                } else {
                    setText("");
                }
                return this;
            }
        });

        if (existingRegistration != null) {
            dateField.setText(existingRegistration.getDate().toString());
            defectNameField.setText(existingRegistration.getDefectName());
            imageUrlField.setText(existingRegistration.getImageUrl());
            descriptionField.setText(existingRegistration.getDescription());

            // Select proper room
            for (int i = 0; i < roomsList.size(); i++) {
                if (roomsList.get(i).fetchIdByName(connection, roomsList.get(i).getRoomName()) == existingRegistration.getRoomId()) {
                    roomComboBox.setSelectedIndex(i);
                    break;
                }
            }
            // Select proper resident
            for (int i = 0; i < residentsList.size(); i++) {
                if (residentsList.get(i).fetchIdByEmail(connection, residentsList.get(i).getEmail()) == existingRegistration.getUserId()) {
                    residentComboBox.setSelectedIndex(i);
                    break;
                }
            }
        } else {
            dateField.setText(LocalDate.now().toString());
        }

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; panel.add(new JLabel("Data (yyyy-mm-dd):"), gbc);
        gbc.gridx = 1; panel.add(dateField, gbc);

        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("Nazwa usterki:"), gbc);
        gbc.gridx = 1; panel.add(defectNameField, gbc);

        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("Miejsce (pokój):"), gbc);
        gbc.gridx = 1; panel.add(roomComboBox, gbc);

        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("Zgłaszający (email):"), gbc);
        gbc.gridx = 1; panel.add(residentComboBox, gbc);

        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("URL zdjęcia:"), gbc);
        gbc.gridx = 1; panel.add(imageUrlField, gbc);

        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("Opis:"), gbc);
        gbc.gridx = 1; panel.add(descriptionField, gbc);

        String dialogTitle = existingRegistration == null ? "Dodaj zgłoszenie" : "Edytuj zgłoszenie";

        int result = JOptionPane.showConfirmDialog(this, panel, dialogTitle,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                LocalDate date = LocalDate.parse(dateField.getText().trim());
                String defectName = defectNameField.getText().trim();
                Room selectedRoom = (Room) roomComboBox.getSelectedItem();
                Resident selectedResident = (Resident) residentComboBox.getSelectedItem();
                String imageUrl = imageUrlField.getText().trim();
                String description = descriptionField.getText().trim();

                if (defectName.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Nazwa usterki nie może być pusta.");
                    return;
                }
                if (selectedRoom == null) {
                    JOptionPane.showMessageDialog(this, "Wybierz miejsce (pokój).");
                    return;
                }
                if (selectedResident == null) {
                    JOptionPane.showMessageDialog(this, "Wybierz zgłaszającego.");
                    return;
                }

                if (existingRegistration == null) {
                    Registration newRegistration = new Registration(
                            selectedResident.fetchIdByEmail(connection, selectedResident.getEmail()),   // Pobierz userId z obiektu, zamiast fetchIdByEmail
                            defectName,
                            null,                          // workerId jest null bo nikt jeszcze nie jest przypisany
                            false,                         // assigned domyślnie false
                            date,
                            selectedRoom.fetchIdByName(connection,selectedRoom.getRoomName()),      // Pobierz roomId z obiektu, zamiast fetchIdByName
                            imageUrl,
                            description
                    );

                    Integer newId = newRegistration.insert(connection);
                    if (newId != null) {
                        newRegistration.setRegistrationId(newId);
                        // ewentualnie dalsza obsługa nowego zgłoszenia...
                    } else {
                        JOptionPane.showMessageDialog(this, "Błąd podczas dodawania zgłoszenia.");
                    }
                } else {
                    // Edycja istniejącego zgłoszenia
                    existingRegistration.setDate(date);
                    existingRegistration.setDefectName(defectName);
                    existingRegistration.setRoomId(selectedRoom.fetchIdByName(connection, selectedRoom.getRoomName()));
                    existingRegistration.setUserId(selectedResident.fetchIdByEmail(connection, selectedResident.getEmail()));
                    existingRegistration.setImageUrl(imageUrl);
                    existingRegistration.setDescription(description);

                    boolean updated = existingRegistration.update(connection);
                    if (updated) {
                        JOptionPane.showMessageDialog(this, "Zgłoszenie zaktualizowane.");
                        refreshData();
                    } else {
                        JOptionPane.showMessageDialog(this, "Błąd podczas aktualizacji zgłoszenia.");
                    }
                }
            } catch (DateTimeParseException dtpe) {
                JOptionPane.showMessageDialog(this, "Niepoprawny format daty (yyyy-mm-dd).");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Błąd: " + ex.getMessage());
            }
        }
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> showRegistrationForm(null));

        deleteButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz zgłoszenie do usunięcia.");
                return;
            }
            int registrationId = (int) model.getValueAt(selectedRow, 0);

            try {
                registrationDAO.deleteById(registrationId);
                refreshData();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Błąd usuwania zgłoszenia: " + ex.getMessage());
            }
        });

        refreshButton.addActionListener(e -> refreshData());

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    int row = table.getSelectedRow();
                    if (row != -1) {
                        int registrationId = (int) model.getValueAt(row, 0);
                        try {
                            Registration reg = registrationDAO.getById(registrationId);
                            if (reg != null) {
                                showRegistrationForm(reg);
                            } else {
                                JOptionPane.showMessageDialog(RegistrationPanel.this, "Nie znaleziono zgłoszenia.");
                            }
                        } catch (SQLException ex) {
                            JOptionPane.showMessageDialog(RegistrationPanel.this, "Błąd podczas pobierania zgłoszenia: " + ex.getMessage());
                        }
                    }
                }
            }
        });
    }

    @Override
    protected void refreshData() {
        model.setRowCount(0);
        String query = "SELECT r.registration_id, r.date, r.defect_name, r.assigned, r.completed, " +
                "rm.room_name, res.email AS resident_email, w.first_name AS worker_first_name, w.worker_id " +
                "FROM registrations r " +
                "JOIN rooms rm ON r.room_id = rm.room_id " +
                "JOIN residents res ON r.user_id = res.user_id " +
                "LEFT JOIN workers w ON r.worker_id = w.worker_id " +
                "ORDER BY r.date DESC";

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                int registrationId = rs.getInt("registration_id");
                Date date = rs.getDate("date");
                String defectName = rs.getString("defect_name");
                boolean assigned = rs.getBoolean("assigned");
                boolean completed = rs.getBoolean("completed");
                String roomName = rs.getString("room_name");
                String residentEmail = rs.getString("resident_email");
                String workerFirstName = rs.getString("worker_first_name");
                int workerId = rs.getInt("worker_id");

                String status = completed ? "Zakończone" : (assigned ? "Przyjęte" : "Nowe");
                String workerDisplay = workerFirstName != null ? workerFirstName : "";
                String assignWorkerText = assigned ? "Zmien pracownika" : "Przypisz pracownika";

                model.addRow(new Object[]{
                        registrationId,
                        date.toString(),
                        defectName,
                        roomName,
                        residentEmail,
                        status,
                        workerDisplay,
                        workersList.stream().filter(w -> w.fetchIdByEmail(connection, w.getEmail()) == workerId).findFirst().orElse(null),
                        assignWorkerText
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd wczytywania danych: " + e.getMessage());
        }
    }

    // Custom renderer to display worker first name in JComboBox column properly
    private static class WorkerComboBoxRenderer extends JLabel implements TableCellRenderer {
        public WorkerComboBoxRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            if (value instanceof Worker) {
                setText(((Worker) value).getFirstName());
            } else {
                setText("");
            }
            if (isSelected) {
                setBackground(table.getSelectionBackground());
                setForeground(table.getSelectionForeground());
            } else {
                setBackground(table.getBackground());
                setForeground(table.getForeground());
            }
            return this;
        }
    }

    // Button renderer for "Akcja" column
    private static class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            setText(value != null ? value.toString() : "");
            return this;
        }
    }

    // Button editor for "Akcja" column (edytuj zgłoszenie)
    private class ButtonEditor extends DefaultCellEditor {
        private JButton button;
        private int currentRow;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(e -> {
                int registrationId = (int) model.getValueAt(currentRow, 0);
                try {
                    Registration reg = registrationDAO.getById(registrationId);
                    if (reg != null) {
                        showRegistrationForm(reg);
                    }
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(RegistrationPanel.this, "Błąd pobierania zgłoszenia: " + ex.getMessage());
                }
                fireEditingStopped();
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            currentRow = row;
            button.setText(value != null ? value.toString() : "");
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return button.getText();
        }
    }

    // Renderer for status column with color coding
    private static class StatusRenderer extends JLabel implements TableCellRenderer {
        public StatusRenderer() {
            setOpaque(true);
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String status = value != null ? value.toString() : "";
            setText(status);

            switch (status) {
                case "Nowe" -> setBackground(Color.RED);
                case "Przyjęte" -> setBackground(Color.ORANGE);
                case "Zakończone" -> setBackground(Color.GREEN);
                default -> setBackground(Color.WHITE);
            }
            setForeground(Color.BLACK);

            if (isSelected) {
                setBackground(table.getSelectionBackground());
                setForeground(table.getSelectionForeground());
            }
            return this;
        }
    }
}
