package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.*;
import org.example.Models.*;

import javax.swing.*;
import javax.swing.event.TableModelEvent;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class RegistrationPanel extends AbstractPanel<Registration> {

    private final RegistrationDAO registrationDAO;
    private final RoomDAO roomDAO;
    private final ResidentDAO residentDAO;
    private final WorkerDAO workerDAO;
    private final Connection connection;
    private List<Worker> workersList;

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
        } catch (SQLException e) {
            workersList = List.of();
            JOptionPane.showMessageDialog(this, "Błąd wczytywania pracowników: " + e.getMessage());
        }

        setupWorkerAssignmentColumn();

        // Ukryj kolumnę ID (0)
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setWidth(0);
        table.getColumnModel().getColumn(0).setPreferredWidth(0);

        // Dodaj renderer i editor dla przycisku w kolumnie 8 (ostatnia kolumna)
        table.getColumnModel().getColumn(8).setCellRenderer(new ButtonRenderer());
        table.getColumnModel().getColumn(8).setCellEditor(new ButtonEditor(new JCheckBox()));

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

    private void showRegistrationForm() {
        JTextField dateField = new JTextField();
        JTextField defectNameField = new JTextField();
        JTextField roomIdField = new JTextField();
        JTextField userIdField = new JTextField();
        JTextField imageUrlField = new JTextField();
        JTextField descriptionField = new JTextField();

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; panel.add(new JLabel("Data (yyyy-mm-dd):"), gbc);
        gbc.gridx = 1; panel.add(dateField, gbc);

        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("Nazwa usterki:"), gbc);
        gbc.gridx = 1; panel.add(defectNameField, gbc);

        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("ID pokoju:"), gbc);
        gbc.gridx = 1; panel.add(roomIdField, gbc);

        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("ID zgłaszającego (userId):"), gbc);
        gbc.gridx = 1; panel.add(userIdField, gbc);

        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("URL zdjęcia:"), gbc);
        gbc.gridx = 1; panel.add(imageUrlField, gbc);

        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("Opis:"), gbc);
        gbc.gridx = 1; panel.add(descriptionField, gbc);

        int result = JOptionPane.showConfirmDialog(this, panel, "Dodaj zgłoszenie",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                LocalDate date = LocalDate.parse(dateField.getText().trim());
                String defectName = defectNameField.getText().trim();
                int roomId = Integer.parseInt(roomIdField.getText().trim());
                int userId = Integer.parseInt(userIdField.getText().trim());
                String imageUrl = imageUrlField.getText().trim();
                String description = descriptionField.getText().trim();

                if (defectName.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Nazwa usterki nie może być pusta.");
                    return;
                }

                Registration newRegistration = new Registration(
                        userId,
                        defectName,
                        null, // brak przypisania pracownika na start
                        date,
                        roomId,
                        imageUrl,
                        description
                );

                Integer newId = newRegistration.insert(connection);
                if (newId != null) {
                    JOptionPane.showMessageDialog(this, "Zgłoszenie dodane. ID: " + newId);
                    refreshData();
                } else {
                    JOptionPane.showMessageDialog(this, "Błąd podczas dodawania zgłoszenia.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Błąd: " + ex.getMessage());
            }
        }
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> showRegistrationForm());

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

                String status = completed ? "Zakończone" : (assigned ? "Przypisane" : "Nieprzypisane");

                Worker workerObj = null;
                if (workerFirstName != null) {
                    for (Worker w : workersList) {
                        if (w.getFirstName().equals(workerFirstName) && w.fetchIdByEmail(connection, w.getEmail()) == workerId) {
                            workerObj = w;
                            break;
                        }
                    }
                }

                model.addRow(new Object[]{
                        registrationId,
                        date.toLocalDate(),
                        defectName,
                        roomName,
                        residentEmail,
                        status,
                        workerFirstName != null ? workerFirstName : "",
                        workerObj,
                        "Przypisz"
                });
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Błąd ładowania danych: " + ex.getMessage());
        }
    }

    private void assignWorkerToRegistration(int row) {
        Object workerObj = model.getValueAt(row, 7);
        if (!(workerObj instanceof Worker)) {
            JOptionPane.showMessageDialog(this, "Wybierz pracownika z listy.");
            return;
        }
        Worker selectedWorker = (Worker) workerObj;
        int registrationId = (int) model.getValueAt(row, 0);
        try {
            registrationDAO.assignWorker(registrationId, selectedWorker.fetchIdByEmail(connection, selectedWorker.getEmail() ));
            JOptionPane.showMessageDialog(this, "Pracownik przypisany pomyślnie.");
            refreshData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Błąd przypisywania pracownika: " + ex.getMessage());
        }
    }

    // Renderer dla ComboBox w kolumnie "Przypisz pracownika"
    class WorkerComboBoxRenderer extends JComboBox<Worker> implements TableCellRenderer {
        public WorkerComboBoxRenderer() {
            super();
            for (Worker w : workersList) {
                this.addItem(w);
            }
            this.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                              boolean isSelected, boolean cellHasFocus) {
                    super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                    if (value instanceof Worker) {
                        setText(((Worker) value).getFirstName());
                    } else {
                        setText("");
                    }
                    return this;
                }
            });
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            if (value instanceof Worker) {
                setSelectedItem(value);
            } else {
                setSelectedItem(null);
            }
            return this;
        }
    }

    class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() {
            setText("Przypisz");
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            return this;
        }
    }

    class ButtonEditor extends DefaultCellEditor {
        protected JButton button;
        private boolean isPushed;
        private int currentRow;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton("Przypisz");
            button.setOpaque(true);
            button.addActionListener(e -> fireEditingStopped());
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            currentRow = row;
            isPushed = true;
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            if (isPushed) {
                assignWorkerToRegistration(currentRow);
            }
            isPushed = false;
            return null;
        }

        @Override
        public boolean stopCellEditing() {
            isPushed = false;
            return super.stopCellEditing();
        }
    }
}
