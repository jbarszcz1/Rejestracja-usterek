package org.example;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.sql.*;
import java.util.*;
import java.util.List;

import org.example.Account;

public class AdminWindow extends JFrame {

    private final Connection connection;

    public AdminWindow(Connection conn) {
        this.connection = conn;
        setTitle("Admin Panel");
        setSize(800, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Residents", createResidentsPanel());
        tabbedPane.addTab("Workers", createWorkersPanel());
        tabbedPane.addTab("Worker Functions", createWorkerFunctionsPanel());
        tabbedPane.addTab("Rooms", createRoomsPanel());
        tabbedPane.addTab("Defects", createDefectsPanel());
        tabbedPane.addTab("Registrations", createRegistrationsPanel());

        add(tabbedPane);
        setVisible(true);
    }

    // Residents panel
    private JPanel createResidentsPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {"User ID", "Email", "First Name", "Last Name", "Room Number", "Room ID"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Disable editing
            }
        };

        JTable table = new JTable(model);

        // Hide Room ID column
        table.getColumnModel().getColumn(5).setMinWidth(0);
        table.getColumnModel().getColumn(5).setMaxWidth(0);
        table.getColumnModel().getColumn(5).setWidth(0);
        table.getColumnModel().getColumn(5).setPreferredWidth(0);

        JScrollPane scrollPane = new JScrollPane(table);
        loadResidents(model);

        JPanel buttonPanel = new JPanel();
        JButton addBtn = new JButton("Add");
        JButton editBtn = new JButton("Edit");
        JButton deleteBtn = new JButton("Delete");
        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> showResidentForm(null, model));
        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                Vector<?> rowData = (Vector<?>) model.getDataVector().elementAt(row);
                showResidentForm(rowData, model);
            } else {
                JOptionPane.showMessageDialog(this, "Select a resident to edit.");
            }
        });

        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "Are you sure you want to delete this resident?",
                        "Confirm Deletion",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );

                if (confirm != JOptionPane.YES_OPTION) {
                    return; // Cancel deletion
                }

                int userId = Integer.parseInt(model.getValueAt(row, 0).toString());
                String email = model.getValueAt(row, 1).toString();
                try {
                    // Delete resident
                    try (PreparedStatement ps = connection.prepareStatement("DELETE FROM residents WHERE user_id = ?")) {
                        ps.setInt(1, userId);
                        ps.executeUpdate();
                    }
                    // Also delete from accounts
                    try (PreparedStatement ps = connection.prepareStatement("DELETE FROM accounts WHERE email = ?")) {
                        ps.setString(1, email);
                        ps.executeUpdate();
                    }
                    model.removeRow(row);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Error deleting resident: " + ex.getMessage());
                }
            }
        });

        return panel;
    }

    private void loadResidents(DefaultTableModel model) {
        model.setRowCount(0);
        String sql = "SELECT r.user_id, r.email, r.first_name, r.name, rm.room_name, rm.room_id " +
                "FROM residents r " +
                "LEFT JOIN rooms rm ON r.room_id = rm.room_id";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("user_id"),
                        rs.getString("email"),
                        rs.getString("first_name"),
                        rs.getString("name"),
                        rs.getString("room_name"),
                        rs.getInt("room_id")
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error loading residents: " + e.getMessage());
        }
    }

    private void showResidentForm(Vector<?> rowData, DefaultTableModel model) {
        boolean isEdit = rowData != null;

        JTextField emailField = new JTextField(20);
        JTextField firstNameField = new JTextField(20);
        JTextField lastNameField = new JTextField(20);
        JComboBox<String> roomComboBox = new JComboBox<>();
        java.util.List<Integer> roomIds = new java.util.ArrayList<>();

        // Load rooms
        try (PreparedStatement ps = connection.prepareStatement("SELECT room_id, room_name FROM rooms ORDER BY room_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("room_id");
                roomIds.add(id);
                roomComboBox.addItem(rs.getString("room_name"));
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error loading rooms: " + e.getMessage());
            return;
        }

        // Pre-fill fields if editing
        if (isEdit) {
            emailField.setText(rowData.get(1).toString());
            // Allow email editing now
            // emailField.setEditable(false);  <-- removed this line
            firstNameField.setText(rowData.get(2).toString());
            lastNameField.setText(rowData.get(3).toString());
            int residentRoomId = Integer.parseInt(rowData.get(5).toString());
            for (int i = 0; i < roomIds.size(); i++) {
                if (roomIds.get(i) == residentRoomId) {
                    roomComboBox.setSelectedIndex(i);
                    break;
                }
            }
        }

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1;
        formPanel.add(emailField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("First Name:"), gbc);
        gbc.gridx = 1;
        formPanel.add(firstNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Last Name:"), gbc);
        gbc.gridx = 1;
        formPanel.add(lastNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        formPanel.add(new JLabel("Room:"), gbc);
        gbc.gridx = 1;
        formPanel.add(roomComboBox, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        JDialog dialog = new JDialog(this, isEdit ? "Edit Resident" : "Add Resident", true);
        dialog.getContentPane().setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().add(formPanel, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

        final boolean[] confirmed = {false};

        okButton.addActionListener(e -> {
            if (emailField.getText().trim().isEmpty() || firstNameField.getText().trim().isEmpty()
                    || lastNameField.getText().trim().isEmpty() || roomComboBox.getSelectedIndex() < 0) {
                JOptionPane.showMessageDialog(dialog, "Please fill in all fields and select a room.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            confirmed[0] = true;
            dialog.dispose();
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.setVisible(true);

        if (!confirmed[0]) {
            return; // User cancelled
        }

        try {
            String newEmail = emailField.getText().trim();
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            int roomId = roomIds.get(roomComboBox.getSelectedIndex());

            if (isEdit) {
                int userId = Integer.parseInt(rowData.get(0).toString());
                String oldEmail = rowData.get(1).toString();

                connection.setAutoCommit(false); // Begin transaction

                try {
                    if (!oldEmail.equalsIgnoreCase(newEmail)) {
                        // Check if new email already exists in accounts
                        try (PreparedStatement checkEmail = connection.prepareStatement("SELECT email FROM accounts WHERE email = ?")) {
                            checkEmail.setString(1, newEmail);
                            try (ResultSet rs = checkEmail.executeQuery()) {
                                if (rs.next()) {
                                    JOptionPane.showMessageDialog(this, "Email already exists. Choose another one.", "Error", JOptionPane.ERROR_MESSAGE);
                                    connection.rollback();
                                    return;
                                }
                            }
                        }
                        // Update accounts.email
                        try (PreparedStatement ps = connection.prepareStatement("UPDATE accounts SET email = ? WHERE email = ?")) {
                            ps.setString(1, newEmail);
                            ps.setString(2, oldEmail);
                            ps.executeUpdate();
                        }
                        // Update residents.email
                        try (PreparedStatement ps = connection.prepareStatement("UPDATE residents SET email = ? WHERE user_id = ?")) {
                            ps.setString(1, newEmail);
                            ps.setInt(2, userId);
                            ps.executeUpdate();
                        }
                    }

                    // Update other resident data
                    String updateSql = "UPDATE residents SET first_name = ?, name = ?, room_id = ? WHERE user_id = ?";
                    try (PreparedStatement ps = connection.prepareStatement(updateSql)) {
                        ps.setString(1, firstName);
                        ps.setString(2, lastName);
                        ps.setInt(3, roomId);
                        ps.setInt(4, userId);
                        ps.executeUpdate();
                    }

                    connection.commit();
                } catch (Exception ex) {
                    connection.rollback();
                    throw ex;
                } finally {
                    connection.setAutoCommit(true);
                }
            } else {
                // Insert account if not exists
                try (PreparedStatement checkAccount = connection.prepareStatement("SELECT email FROM accounts WHERE email = ?")) {
                    checkAccount.setString(1, newEmail);
                    try (ResultSet rs = checkAccount.executeQuery()) {
                        if (!rs.next()) {
                            Account newAccount = new Account(newEmail, "default_password", Account.UserType.RESIDENT);
                            boolean inserted = newAccount.insert(connection);
                            if (!inserted) {
                                JOptionPane.showMessageDialog(this, "Failed to create account for resident.", "Error", JOptionPane.ERROR_MESSAGE);
                                return;
                            }
                        }
                    }
                }

                // Insert resident
                String insertSql = "INSERT INTO residents (email, first_name, name, room_id) VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = connection.prepareStatement(insertSql)) {
                    ps.setString(1, newEmail);
                    ps.setString(2, firstName);
                    ps.setString(3, lastName);
                    ps.setInt(4, roomId);
                    ps.executeUpdate();
                }
            }

            // Refresh table
            loadResidents(model);

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error saving resident: " + ex.getMessage());
        }
    }

    private List<String> getWorkerFunctions() {
        List<String> functions = new ArrayList<>();
        String sql = "SELECT func_name FROM worker_functions ORDER BY func_name";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                functions.add(rs.getString("func_name"));
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error loading worker functions: " + e.getMessage());
        }
        return functions;
    }


    // Placeholder panels for other tabs
    private JPanel createWorkersPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {"Worker ID", "Email", "First Name", "Last Name", "Worker Function"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JTable table = new JTable(model);

        // Hide Worker ID column (optional)
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setWidth(0);
        table.getColumnModel().getColumn(0).setPreferredWidth(0);

        JScrollPane scrollPane = new JScrollPane(table);
        loadWorkers(model);

        JPanel buttonPanel = new JPanel();
        JButton addBtn = new JButton("Add");
        JButton editBtn = new JButton("Edit");
        JButton deleteBtn = new JButton("Delete");
        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> showWorkerForm(null, model));
        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                Vector<?> rowData = (Vector<?>) model.getDataVector().elementAt(row);
                showWorkerForm(rowData, model);
            } else {
                JOptionPane.showMessageDialog(this, "Select a worker to edit.");
            }
        });
        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int confirm = JOptionPane.showConfirmDialog(this,
                        "Are you sure you want to delete this worker?",
                        "Confirm Deletion",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (confirm == JOptionPane.YES_OPTION) {
                    int workerId = Integer.parseInt(model.getValueAt(row, 0).toString());
                    try (PreparedStatement ps = connection.prepareStatement("DELETE FROM workers WHERE worker_id = ?")) {
                        ps.setInt(1, workerId);
                        ps.executeUpdate();
                        model.removeRow(row);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Error deleting worker: " + ex.getMessage());
                    }
                }
            }
        });

        return panel;
    }

    private void loadWorkers(DefaultTableModel model) {
        model.setRowCount(0);
        String sql = "SELECT worker_id, email, first_name, name, worker_func FROM workers ORDER BY worker_id";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("worker_id"),
                        rs.getString("email"),
                        rs.getString("first_name"),
                        rs.getString("name"),
                        rs.getString("worker_func")
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error loading workers: " + e.getMessage());
        }
    }

    private void showWorkerForm(Vector<?> rowData, DefaultTableModel model) {
        boolean isEdit = rowData != null;

        JTextField emailField = new JTextField(20);
        JTextField firstNameField = new JTextField(20);
        JTextField lastNameField = new JTextField(20);

        List<String> workerFuncs = getWorkerFunctions();
        JComboBox<String> funcComboBox = new JComboBox<>(workerFuncs.toArray(new String[0]));

        if (isEdit) {
            emailField.setText(rowData.get(1).toString());
            emailField.setEnabled(false);  // Email PK, don't edit
            firstNameField.setText(rowData.get(2).toString());
            lastNameField.setText(rowData.get(3).toString());
            funcComboBox.setSelectedItem(rowData.get(4).toString());
        }

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1;
        formPanel.add(emailField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("First Name:"), gbc);
        gbc.gridx = 1;
        formPanel.add(firstNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Last Name:"), gbc);
        gbc.gridx = 1;
        formPanel.add(lastNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        formPanel.add(new JLabel("Worker Function:"), gbc);
        gbc.gridx = 1;
        formPanel.add(funcComboBox, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        JDialog dialog = new JDialog(this, isEdit ? "Edit Worker" : "Add Worker", true);
        dialog.getContentPane().setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().add(formPanel, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

        final boolean[] confirmed = {false};

        okButton.addActionListener(e -> {
            if (emailField.getText().trim().isEmpty() || firstNameField.getText().trim().isEmpty() || lastNameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Please fill in all fields", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (funcComboBox.getSelectedItem() == null) {
                JOptionPane.showMessageDialog(dialog, "Please select a worker function", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            confirmed[0] = true;
            dialog.dispose();
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.setVisible(true);

        if (!confirmed[0]) return;

        try {
            String email = emailField.getText().trim();
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String workerFunc = funcComboBox.getSelectedItem().toString();

            if (isEdit) {
                String updateSql = "UPDATE workers SET first_name = ?, name = ?, worker_func = ? WHERE email = ?";
                try (PreparedStatement ps = connection.prepareStatement(updateSql)) {
                    ps.setString(1, firstName);
                    ps.setString(2, lastName);
                    ps.setString(3, workerFunc);
                    ps.setString(4, email);
                    ps.executeUpdate();
                }
            } else {
                // Also insert into accounts table for the worker
                connection.setAutoCommit(false);
                try {
                    String insertAccountSql = "INSERT INTO accounts (email, password, user_type) VALUES (?, ?, ?)";
                    try (PreparedStatement ps = connection.prepareStatement(insertAccountSql)) {
                        ps.setString(1, email);
                        ps.setString(2, "defaultPassword"); // You may want to set a real password
                        ps.setString(3, "worker");
                        ps.executeUpdate();
                    }
                    String insertWorkerSql = "INSERT INTO workers (email, first_name, name, worker_func) VALUES (?, ?, ?, ?)";
                    try (PreparedStatement ps = connection.prepareStatement(insertWorkerSql)) {
                        ps.setString(1, email);
                        ps.setString(2, firstName);
                        ps.setString(3, lastName);
                        ps.setString(4, workerFunc);
                        ps.executeUpdate();
                    }
                    connection.commit();
                } catch (Exception ex) {
                    connection.rollback();
                    throw ex;
                } finally {
                    connection.setAutoCommit(true);
                }
            }
            loadWorkers(model);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error saving worker: " + ex.getMessage());
        }
    }


    private JPanel createRoomsPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {"Room ID", "Room Name", "Segment", "Floor"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JTable table = new JTable(model);

        // Hide Room ID column
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setWidth(0);
        table.getColumnModel().getColumn(0).setPreferredWidth(0);

        JScrollPane scrollPane = new JScrollPane(table);
        loadRooms(model);

        JPanel buttonPanel = new JPanel();
        JButton addBtn = new JButton("Add");
        JButton editBtn = new JButton("Edit");
        JButton deleteBtn = new JButton("Delete");
        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> showRoomForm(null, model));
        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                Vector<?> rowData = (Vector<?>) model.getDataVector().elementAt(row);
                showRoomForm(rowData, model);
            } else {
                JOptionPane.showMessageDialog(this, "Select a room to edit.");
            }
        });

        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "Are you sure you want to delete this room?",
                        "Confirm Deletion",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );

                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }

                int roomId = Integer.parseInt(model.getValueAt(row, 0).toString());

                try {
                    try (PreparedStatement ps = connection.prepareStatement("DELETE FROM rooms WHERE room_id = ?")) {
                        ps.setInt(1, roomId);
                        ps.executeUpdate();
                    }
                    model.removeRow(row);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Error deleting room: " + ex.getMessage());
                }
            }
        });

        return panel;
    }

    private void loadRooms(DefaultTableModel model) {
        model.setRowCount(0);
        String sql = "SELECT room_id, room_name, segment_name, floor_number FROM rooms";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("room_id"),
                        rs.getString("room_name"),
                        rs.getString("segment_name"),
                        rs.getInt("floor_number")
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error loading rooms: " + e.getMessage());
        }
    }

    private void showRoomForm(Vector<?> rowData, DefaultTableModel model) {
        boolean isEdit = rowData != null;

        JTextField nameField = new JTextField(20);
        JTextField segmentField = new JTextField(20);
        JSpinner floorSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));

        if (isEdit) {
            nameField.setText(rowData.get(1).toString());
            segmentField.setText(rowData.get(2).toString());
            floorSpinner.setValue(Integer.parseInt(rowData.get(3).toString()));
        }

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Room Name:"), gbc);
        gbc.gridx = 1;
        formPanel.add(nameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Segment:"), gbc);
        gbc.gridx = 1;
        formPanel.add(segmentField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Floor Number:"), gbc);
        gbc.gridx = 1;
        formPanel.add(floorSpinner, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        JDialog dialog = new JDialog(this, isEdit ? "Edit Room" : "Add Room", true);
        dialog.getContentPane().setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().add(formPanel, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

        final boolean[] confirmed = {false};

        okButton.addActionListener(e -> {
            if (nameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Please fill in the room name", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            confirmed[0] = true;
            dialog.dispose();
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.setVisible(true);

        if (!confirmed[0]) return;

        try {
            String roomName = nameField.getText().trim();
            String segment = segmentField.getText().trim();
            int floor = (Integer) floorSpinner.getValue();

            if (isEdit) {
                int roomId = Integer.parseInt(rowData.get(0).toString());
                String updateSql = "UPDATE rooms SET room_name = ?, segment_name = ?, floor_number = ? WHERE room_id = ?";
                try (PreparedStatement ps = connection.prepareStatement(updateSql)) {
                    ps.setString(1, roomName);
                    ps.setString(2, segment);
                    ps.setInt(3, floor);
                    ps.setInt(4, roomId);
                    ps.executeUpdate();
                }
            } else {
                String insertSql = "INSERT INTO rooms (room_name, segment_name, floor_number) VALUES (?, ?, ?)";
                try (PreparedStatement ps = connection.prepareStatement(insertSql)) {
                    ps.setString(1, roomName);
                    ps.setString(2, segment);
                    ps.setInt(3, floor);
                    ps.executeUpdate();
                }
            }
            loadRooms(model);

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error saving room: " + ex.getMessage());
        }
    }


    private JPanel createDefectsPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {"Defect Name", "Worker Function"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JTable table = new JTable(model);
        JScrollPane scrollPane = new JScrollPane(table);
        loadDefects(model);

        JPanel buttonPanel = new JPanel();
        JButton addBtn = new JButton("Add");
        JButton editBtn = new JButton("Edit");
        JButton deleteBtn = new JButton("Delete");
        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> showDefectForm(null, model));
        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                Vector<?> rowData = (Vector<?>) model.getDataVector().elementAt(row);
                showDefectForm(rowData, model);
            } else {
                JOptionPane.showMessageDialog(this, "Select a defect to edit.");
            }
        });
        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int confirm = JOptionPane.showConfirmDialog(this,
                        "Are you sure you want to delete this defect?",
                        "Confirm Deletion",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (confirm == JOptionPane.YES_OPTION) {
                    String defectName = model.getValueAt(row, 0).toString();
                    try (PreparedStatement ps = connection.prepareStatement("DELETE FROM defects WHERE defect_name = ?")) {
                        ps.setString(1, defectName);
                        ps.executeUpdate();
                        model.removeRow(row);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Error deleting defect: " + ex.getMessage());
                    }
                }
            }
        });

        return panel;
    }

    private void loadDefects(DefaultTableModel model) {
        model.setRowCount(0);
        String sql = "SELECT defect_name, worker_func FROM defects ORDER BY defect_name";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getString("defect_name"),
                        rs.getString("worker_func")
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error loading defects: " + e.getMessage());
        }
    }

    private void showDefectForm(Vector<?> rowData, DefaultTableModel model) {
        boolean isEdit = rowData != null;

        JTextField defectNameField = new JTextField(20);
        List<String> workerFuncs = getWorkerFunctions();
        JComboBox<String> funcComboBox = new JComboBox<>(workerFuncs.toArray(new String[0]));

        if (isEdit) {
            defectNameField.setText(rowData.get(0).toString());
            defectNameField.setEnabled(false); // PK, don't allow edit
            funcComboBox.setSelectedItem(rowData.get(1).toString());
        }

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Defect Name:"), gbc);
        gbc.gridx = 1;
        formPanel.add(defectNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Worker Function:"), gbc);
        gbc.gridx = 1;
        formPanel.add(funcComboBox, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        JDialog dialog = new JDialog(this, isEdit ? "Edit Defect" : "Add Defect", true);
        dialog.getContentPane().setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().add(formPanel, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

        final boolean[] confirmed = {false};

        okButton.addActionListener(e -> {
            if (defectNameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Please fill in defect name", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (funcComboBox.getSelectedItem() == null) {
                JOptionPane.showMessageDialog(dialog, "Please select a worker function", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            confirmed[0] = true;
            dialog.dispose();
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.setVisible(true);

        if (!confirmed[0]) return;

        try {
            String defectName = defectNameField.getText().trim();
            String workerFunc = funcComboBox.getSelectedItem().toString();

            if (isEdit) {
                String updateSql = "UPDATE defects SET worker_func = ? WHERE defect_name = ?";
                try (PreparedStatement ps = connection.prepareStatement(updateSql)) {
                    ps.setString(1, workerFunc);
                    ps.setString(2, defectName);
                    ps.executeUpdate();
                }
            } else {
                String insertSql = "INSERT INTO defects (defect_name, worker_func) VALUES (?, ?)";
                try (PreparedStatement ps = connection.prepareStatement(insertSql)) {
                    ps.setString(1, defectName);
                    ps.setString(2, workerFunc);
                    ps.executeUpdate();
                }
            }
            loadDefects(model);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error saving defect: " + ex.getMessage());
        }
    }


    private JPanel createRegistrationsPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {"ID", "Defect Name", "Room", "Reported By", "Date", "Assigned Worker", "Status", "Assign To Worker"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return col == 7; // Only last column editable (combo box)
            }
        };

        JTable table = new JTable(model);

        // Hide ID column
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setWidth(0);
        table.getColumnModel().getColumn(0).setPreferredWidth(0);

        // Store worker mappings for each row
        Map<Integer, List<String>> rowWorkerMap = new HashMap<>();

        // Custom cell renderer for the combo box column
        table.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                String text = (value != null) ? value.toString() : "Select Worker...";
                setText(text);
                if (isSelected) {
                    setBackground(table.getSelectionBackground());
                    setForeground(table.getSelectionForeground());
                } else {
                    setBackground(table.getBackground());
                    setForeground(table.getForeground());
                }
                return this;
            }
        });

        // Custom cell editor with proper worker loading
        table.getColumnModel().getColumn(7).setCellEditor(new DefaultCellEditor(new JComboBox<String>()) {
            private JComboBox<String> comboBox;

            @Override
            public Component getTableCellEditorComponent(JTable table, Object value,
                                                         boolean isSelected, int row, int column) {
                comboBox = new JComboBox<>();

                // Get defect name for this row
                String defectName = (String) table.getValueAt(row, 1);
                if (defectName == null || defectName.trim().isEmpty()) {
                    comboBox.addItem("No defect specified");
                    return comboBox;
                }

                // Load function name for this defect
                String funcName = getFunctionNameForDefect(defectName);
                if (funcName == null || funcName.trim().isEmpty()) {
                    comboBox.addItem("No function found for defect");
                    return comboBox;
                }

                // Load workers for this function
                List<String> workers = loadWorkersByFunction(funcName);
                rowWorkerMap.put(row, workers);

                comboBox.addItem("Select Worker...");
                for (String worker : workers) {
                    comboBox.addItem(worker);
                }

                // Set current selection
                if (value != null && !value.toString().trim().isEmpty() &&
                        !value.toString().equals("Select Worker...")) {
                    comboBox.setSelectedItem(value.toString());
                } else {
                    comboBox.setSelectedIndex(0);
                }

                return comboBox;
            }

            @Override
            public Object getCellEditorValue() {
                if (comboBox != null && comboBox.getSelectedIndex() > 0) {
                    return comboBox.getSelectedItem();
                }
                return null;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        loadRegistrations(model);

        JPanel buttonPanel = new JPanel();
        JButton assignBtn = new JButton("Assign Selected");
        JButton refreshBtn = new JButton("Refresh");
        JButton viewDetailsBtn = new JButton("View Details");

        buttonPanel.add(assignBtn);
        buttonPanel.add(refreshBtn);
        buttonPanel.add(viewDetailsBtn);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        // Enhanced assign button with better error handling
        assignBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Please select a registration row first.");
                return;
            }

            // Stop any active editing
            if (table.isEditing()) {
                if (!table.getCellEditor().stopCellEditing()) {
                    table.getCellEditor().cancelCellEditing();
                }
            }

            try {
                // Get values from the selected row
                Object regIdObj = model.getValueAt(row, 0);
                Object workerObj = model.getValueAt(row, 7);

                if (regIdObj == null) {
                    JOptionPane.showMessageDialog(this, "Invalid registration ID.");
                    return;
                }

                String registrationId = regIdObj.toString();
                String selectedWorker = (workerObj != null) ? workerObj.toString().trim() : "";

                if (selectedWorker.isEmpty() || selectedWorker.equals("Select Worker...")) {
                    JOptionPane.showMessageDialog(this,
                            "Please select a worker from the dropdown in the 'Assign To Worker' column.");
                    return;
                }

                // Get worker ID
                int workerId = getWorkerIdByFullName(selectedWorker);
                if (workerId <= 0) {
                    JOptionPane.showMessageDialog(this,
                            "Worker not found: " + selectedWorker + "\nPlease refresh and try again.");
                    return;
                }

                // Check if already assigned to same worker
                String currentWorker = (String) model.getValueAt(row, 5);
                if (selectedWorker.equals(currentWorker)) {
                    JOptionPane.showMessageDialog(this,
                            "This registration is already assigned to " + selectedWorker);
                    return;
                }

                // Update database
                String sql = "UPDATE registrations SET worker_id = ?, assigned = TRUE WHERE registration_id = ?";
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setInt(1, workerId);
                    ps.setInt(2, Integer.parseInt(registrationId));

                    int rowsUpdated = ps.executeUpdate();
                    if (rowsUpdated > 0) {
                        JOptionPane.showMessageDialog(this,
                                "Successfully assigned " + selectedWorker + " to registration #" + registrationId);
                        loadRegistrations(model); // Refresh the table
                    } else {
                        JOptionPane.showMessageDialog(this,
                                "Failed to update database. Registration may not exist.");
                    }
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid registration ID format: " + ex.getMessage());
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
                ex.printStackTrace();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Unexpected error: " + ex.getMessage());
                ex.printStackTrace();
            }
        });

        refreshBtn.addActionListener(e -> {
            loadRegistrations(model);
            rowWorkerMap.clear();
        });

        // New button to view registration details
        viewDetailsBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                String regId = model.getValueAt(row, 0).toString();
                String defect = (String) model.getValueAt(row, 1);
                String room = (String) model.getValueAt(row, 2);
                String reporter = (String) model.getValueAt(row, 3);
                String date = model.getValueAt(row, 4).toString();
                String worker = (String) model.getValueAt(row, 5);
                String status = (String) model.getValueAt(row, 6);

                String details = String.format(
                        "Registration Details:\n\n" +
                                "ID: %s\n" +
                                "Defect: %s\n" +
                                "Room: %s\n" +
                                "Reported By: %s\n" +
                                "Date: %s\n" +
                                "Assigned Worker: %s\n" +
                                "Status: %s",
                        regId, defect, room, reporter, date,
                        (worker != null && !worker.isEmpty()) ? worker : "Not assigned",
                        status
                );

                JOptionPane.showMessageDialog(this, details, "Registration Details",
                        JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Please select a registration to view details.");
            }
        });

        return panel;
    }

    // Improved helper methods with better error handling and logging
    private String getFunctionNameForDefect(String defectName) {
        if (defectName == null || defectName.trim().isEmpty()) {
            return null;
        }

        String funcName = null;
        String sql = "SELECT worker_func FROM defects WHERE LOWER(TRIM(defect_name)) = LOWER(TRIM(?))";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, defectName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    funcName = rs.getString("worker_func");
                } else {
                    System.err.println("No function found for defect: " + defectName);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error loading defect function for '" + defectName + "': " + e.getMessage());
            e.printStackTrace();
        }
        return funcName;
    }

    private List<String> loadWorkersByFunction(String funcName) {
        List<String> workers = new ArrayList<>();
        if (funcName == null || funcName.trim().isEmpty()) {
            return workers;
        }

        String sql = "SELECT first_name, name FROM workers WHERE LOWER(TRIM(worker_func)) = LOWER(TRIM(?)) ORDER BY first_name, name";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, funcName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String firstName = rs.getString("first_name");
                    String lastName = rs.getString("name");
                    if (firstName != null && lastName != null) {
                        String fullName = firstName.trim() + " " + lastName.trim();
                        workers.add(fullName);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error loading workers for function '" + funcName + "': " + e.getMessage());
            e.printStackTrace();
        }
        return workers;
    }

    private int getWorkerIdByFullName(String fullName) throws SQLException {
        if (fullName == null || fullName.trim().isEmpty()) {
            return -1;
        }

        String[] parts = fullName.trim().split("\\s+", 2);
        if (parts.length < 2) {
            System.err.println("Invalid name format: " + fullName);
            return -1;
        }

        String firstName = parts[0];
        String lastName = parts[1];

        String sql = "SELECT worker_id FROM workers WHERE LOWER(TRIM(first_name)) = LOWER(TRIM(?)) AND LOWER(TRIM(name)) = LOWER(TRIM(?))";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, firstName);
            ps.setString(2, lastName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("worker_id");
                }
            }
        }
        return -1;
    }

    private void loadRegistrations(DefaultTableModel model) {
        model.setRowCount(0);
        String sql = "SELECT r.registration_id, r.defect_name, rm.room_name, " +
                "COALESCE(res.first_name || ' ' || res.name, 'Unknown') as reporter, " +
                "r.date, w.worker_id, " +
                "COALESCE(w.first_name || ' ' || w.name, '') as worker_name, " +
                "r.assigned, r.completed " +
                "FROM registrations r " +
                "LEFT JOIN rooms rm ON r.room_id = rm.room_id " +
                "LEFT JOIN residents res ON r.user_id = res.user_id " +
                "LEFT JOIN workers w ON r.worker_id = w.worker_id " +
                "ORDER BY r.date DESC";

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String status;
                boolean completed = rs.getBoolean("completed");
                boolean assigned = rs.getBoolean("assigned");

                if (completed) {
                    status = "Completed";
                } else if (assigned) {
                    status = "Assigned";
                } else {
                    status = "Unassigned";
                }

                String assignedWorkerName = rs.getString("worker_name");
                if (assignedWorkerName == null) assignedWorkerName = "";

                model.addRow(new Object[] {
                        rs.getInt("registration_id"),
                        rs.getString("defect_name"),
                        rs.getString("room_name"),
                        rs.getString("reporter"),
                        rs.getDate("date"),
                        assignedWorkerName,
                        status,
                        assignedWorkerName.isEmpty() ? "Select Worker..." : assignedWorkerName
                });
            }
        } catch (Exception e) {
            System.err.println("Error loading registrations: " + e.getMessage());
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading registrations: " + e.getMessage());
        }
    }

    private JPanel createWorkerFunctionsPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {"Function Name"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false; // no direct table editing
            }
        };

        JTable table = new JTable(model);
        JScrollPane scrollPane = new JScrollPane(table);
        loadWorkerFunctions(model);

        JPanel buttonPanel = new JPanel();
        JButton addBtn = new JButton("Add");
        JButton editBtn = new JButton("Edit");
        JButton deleteBtn = new JButton("Delete");
        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> showWorkerFunctionForm(null, model));
        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                String funcName = model.getValueAt(row, 0).toString();
                showWorkerFunctionForm(funcName, model);
            } else {
                JOptionPane.showMessageDialog(this, "Select a worker function to edit.");
            }
        });
        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int confirm = JOptionPane.showConfirmDialog(this,
                        "Are you sure you want to delete this worker function?",
                        "Confirm Deletion",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (confirm == JOptionPane.YES_OPTION) {
                    String funcName = model.getValueAt(row, 0).toString();
                    try (PreparedStatement ps = connection.prepareStatement("DELETE FROM worker_functions WHERE func_name = ?")) {
                        ps.setString(1, funcName);
                        ps.executeUpdate();
                        model.removeRow(row);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Error deleting worker function: " + ex.getMessage());
                    }
                }
            }
        });

        return panel;
    }

    private void loadWorkerFunctions(DefaultTableModel model) {
        model.setRowCount(0);
        String sql = "SELECT func_name FROM worker_functions ORDER BY func_name";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getString("func_name")});
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error loading worker functions: " + e.getMessage());
        }
    }

    private void showWorkerFunctionForm(String currentFuncName, DefaultTableModel model) {
        boolean isEdit = currentFuncName != null;
        JTextField funcNameField = new JTextField(20);
        if (isEdit) {
            funcNameField.setText(currentFuncName);
            funcNameField.setEnabled(false); // primary key, no editing
        }

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Function Name:"), gbc);
        gbc.gridx = 1;
        formPanel.add(funcNameField, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        JDialog dialog = new JDialog(this, isEdit ? "Edit Worker Function" : "Add Worker Function", true);
        dialog.getContentPane().setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().add(formPanel, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

        final boolean[] confirmed = {false};

        okButton.addActionListener(e -> {
            if (funcNameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Please fill in function name", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            confirmed[0] = true;
            dialog.dispose();
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.setVisible(true);

        if (!confirmed[0]) return;

        try {
            String funcName = funcNameField.getText().trim();

            if (isEdit) {
                // no update needed because primary key not changed
                JOptionPane.showMessageDialog(this, "No changes to save.");
            } else {
                String sql = "INSERT INTO worker_functions (func_name) VALUES (?)";
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setString(1, funcName);
                    ps.executeUpdate();
                }
                loadWorkerFunctions(model);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error saving worker function: " + ex.getMessage());
        }
    }


}
