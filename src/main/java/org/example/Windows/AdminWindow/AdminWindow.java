package org.example.Windows.AdminWindow;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.sql.*;
import java.util.*;
import java.util.List;

import com.formdev.flatlaf.FlatLightLaf;
import org.example.Models.Account;
import org.example.DAO.AccountDAO;

public class AdminWindow extends JFrame {

    private final Connection connection;
    private AccountDAO accountDAO;
    public AdminWindow(Connection conn) {
        this.connection = conn;
        this.accountDAO = new AccountDAO(conn);
        setTitle("Admin Panel");
        setSize(1400, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Mieszkańcy", createResidentsPanel());
        tabbedPane.addTab("Pracownicy", createWorkersPanel());
        tabbedPane.addTab("Funkcje Pracowników", createWorkerFunctionsPanel());
        tabbedPane.addTab("Pokoje", createRoomsPanel());
        tabbedPane.addTab("Kategorie usterek", createDefectsPanel());
        tabbedPane.addTab("Zgłoszenia", createRegistrationsPanel());
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 18));  // Bigger, bold font for tabs

        add(tabbedPane);
        setVisible(true);

        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception ex) {
            System.err.println("Failed to initialize LaF");
        }

    }

    // Residents panel
    private JPanel createResidentsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] columns = {"ID Mieszkańca", "Email", "Imię", "Nazwisko", "Pokój", "Room ID"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JLabel titleLabel = new JLabel("Mieszkańcy");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(titleLabel, BorderLayout.NORTH);
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(24);

        // Zebra striping
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

                if (isSelected) {
                    c.setBackground(table.getSelectionBackground());
                    c.setForeground(table.getSelectionForeground());
                } else {
                    c.setBackground(row % 2 == 0 ? new Color(245, 245, 245) : Color.WHITE);
                    c.setForeground(table.getForeground());
                }

                return c;
            }
        });


        // Hide Room ID column
        table.getColumnModel().getColumn(5).setMinWidth(0);
        table.getColumnModel().getColumn(5).setMaxWidth(0);
        table.getColumnModel().getColumn(5).setWidth(0);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));

        JScrollPane scrollPane = new JScrollPane(table);
        loadResidents(model);

        // Buttons
        JButton addBtn = new JButton("Dodaj");
        addBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        addBtn.setBackground(new Color(76, 175, 80));  // Green
        addBtn.setForeground(Color.WHITE);
        addBtn.setFocusPainted(false);

        JButton editBtn = new JButton("Edytuj");
        editBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        editBtn.setBackground(new Color(33, 150, 243)); // Blue
        editBtn.setForeground(Color.WHITE);
        editBtn.setFocusPainted(false);

        JButton deleteBtn = new JButton("Usuń");
        deleteBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        deleteBtn.setBackground(new Color(244, 67, 54)); // Red
        deleteBtn.setForeground(Color.WHITE);
        deleteBtn.setFocusPainted(false);


        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        // Button actions (same as your original)
        addBtn.addActionListener(e -> showResidentForm(null, model));
        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                Vector<?> rowData = (Vector<?>) model.getDataVector().elementAt(row);
                showResidentForm(rowData, model);
            } else {
                JOptionPane.showMessageDialog(this, "Wybierz mieszkańca do edycji.");
            }
        });

        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "Czy na pewno usunąć tego mieszkańca?",
                        "Tak, wywalamy gościa",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );
                if (confirm != JOptionPane.YES_OPTION) return;

                int userId = Integer.parseInt(model.getValueAt(row, 0).toString());
                String email = model.getValueAt(row, 1).toString();
                try {
                    try (PreparedStatement ps = connection.prepareStatement("DELETE FROM residents WHERE user_id = ?")) {
                        ps.setInt(1, userId);
                        ps.executeUpdate();
                    }
                    Account account = accountDAO.getAccountByEmail(email);

                    if (account != null) {
                        accountDAO.delete(account);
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
        formPanel.add(new JLabel("Imię:"), gbc);
        gbc.gridx = 1;
        formPanel.add(firstNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Nazwisko:"), gbc);
        gbc.gridx = 1;
        formPanel.add(lastNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        formPanel.add(new JLabel("Pokój:"), gbc);
        gbc.gridx = 1;
        formPanel.add(roomComboBox, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Anuluj");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        JDialog dialog = new JDialog(this, isEdit ? "Edytuj Mieszkańca" : "Dodaj Mieszkańca", true);
        dialog.getContentPane().setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().add(formPanel, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

        final boolean[] confirmed = {false};

        okButton.addActionListener(e -> {
            String email = emailField.getText().trim();
            if (emailField.getText().trim().isEmpty() || firstNameField.getText().trim().isEmpty()
                    || lastNameField.getText().trim().isEmpty() || roomComboBox.getSelectedIndex() < 0) {
                JOptionPane.showMessageDialog(dialog, "Proszę wypełnić wszystkie pola i wybrać pokój.", "Walidacja", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!email.endsWith("@pw.edu.pl")) {
                JOptionPane.showMessageDialog(dialog, "Email musi kończyć się na @pw.edu.pl", "Nieprawidłowy email", JOptionPane.WARNING_MESSAGE);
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
                        try{
                        Account account = accountDAO.getAccountByEmail(newEmail);
                            if (account != null) {

                                JOptionPane.showMessageDialog(this, "Email już istnieje. Użyj innego.", "Błąd", JOptionPane.ERROR_MESSAGE);
                                connection.rollback();
                                return;
                                }
                        }

                        catch (SQLException e) {
                            e.printStackTrace();
                            JOptionPane.showMessageDialog(this, "Błąd bazy danych: " + e.getMessage(),
                                    "Błąd", JOptionPane.ERROR_MESSAGE);
                        }

                        // Update accounts.email
                        try {
                            accountDAO.update_email(oldEmail, newEmail);
                        }
                        catch (SQLException e) {
                            e.printStackTrace();
                            JOptionPane.showMessageDialog(this, "Błąd podczas aktualizacji emaila: " + e.getMessage(),
                                    "Błąd", JOptionPane.ERROR_MESSAGE);
                            connection.rollback();
                            return;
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

                // Insert account if not exists using AccountDAO
                AccountDAO accountDAO = new AccountDAO(connection);
                try {
                    if (!accountDAO.existsByEmail(newEmail)) {
                        Account newAccount = new Account(newEmail, "haslo", Account.UserType.RESIDENT);
                        boolean inserted = accountDAO.insert(newAccount);
                        if (!inserted) {
                            JOptionPane.showMessageDialog(this, "Nie udało się utworzyć konta dla mieszkańca.", "Błąd", JOptionPane.ERROR_MESSAGE);
                            return;
                        }
                    }
                    else{
                        JOptionPane.showMessageDialog(this, "Nie udało się utworzyć konta dla mieszkańca. Konto o podanym email już istnieje.", "Błąd", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                } catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Błąd bazy danych podczas tworzenia konta: " + ex.getMessage(), "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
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
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("Pracownicy");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(titleLabel, BorderLayout.NORTH);

        String[] columns = {"ID Pracownika", "Email", "Imię", "Nazwisko", "Funkcja"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JTable table = new JTable(model);

        // Hide Worker ID column
        TableColumn idColumn = table.getColumnModel().getColumn(0);
        idColumn.setMinWidth(0);
        idColumn.setMaxWidth(0);
        idColumn.setWidth(0);
        idColumn.setPreferredWidth(0);

        table.setAutoCreateRowSorter(true);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (isSelected) {
                    c.setBackground(table.getSelectionBackground());
                    c.setForeground(table.getSelectionForeground());
                } else {
                    c.setBackground(row % 2 == 0 ? new Color(245, 245, 245) : Color.WHITE);
                    c.setForeground(table.getForeground());
                }
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        loadWorkers(model);

        JButton addBtn = new JButton("Dodaj");
        JButton editBtn = new JButton("Edytuj");
        JButton deleteBtn = new JButton("Usuń");

        addBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        addBtn.setBackground(new Color(76, 175, 80));
        addBtn.setForeground(Color.WHITE);
        addBtn.setFocusPainted(false);

        editBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        editBtn.setBackground(new Color(33, 150, 243));
        editBtn.setForeground(Color.WHITE);
        editBtn.setFocusPainted(false);

        deleteBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        deleteBtn.setBackground(new Color(244, 67, 54));
        deleteBtn.setForeground(Color.WHITE);
        deleteBtn.setFocusPainted(false);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> showWorkerForm(null, model));

        editBtn.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow >= 0) {
                int modelRow = table.convertRowIndexToModel(viewRow);
                Vector<?> rowData = (Vector<?>) model.getDataVector().elementAt(modelRow);
                showWorkerForm(rowData, model);
            } else {
                JOptionPane.showMessageDialog(this, "Wybierz pracownika do edycji.");
            }
        });

        deleteBtn.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow >= 0) {
                int modelRow = table.convertRowIndexToModel(viewRow);
                int workerId = Integer.parseInt(model.getValueAt(modelRow, 0).toString());
                int confirm = JOptionPane.showConfirmDialog(this,
                        "Czy na pewno chcesz usunąć tego pracownika?",
                        "Potwierdzenie",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (confirm == JOptionPane.YES_OPTION) {
                    try (PreparedStatement ps = connection.prepareStatement("DELETE FROM workers WHERE worker_id = ?")) {
                        ps.setInt(1, workerId);
                        ps.executeUpdate();
                        model.removeRow(modelRow);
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
        Integer workerId = null;

        JTextField emailField = new JTextField(20);
        JTextField firstNameField = new JTextField(20);
        JTextField lastNameField = new JTextField(20);

        List<String> workerFuncs = getWorkerFunctions();
        JComboBox<String> funcComboBox = new JComboBox<>(workerFuncs.toArray(new String[0]));

        if (isEdit) {
            workerId = Integer.parseInt(rowData.get(0).toString());
            emailField.setText(rowData.get(1).toString());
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
        formPanel.add(new JLabel("Imię:"), gbc);
        gbc.gridx = 1;
        formPanel.add(firstNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Nazwisko:"), gbc);
        gbc.gridx = 1;
        formPanel.add(lastNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        formPanel.add(new JLabel("Funkcja:"), gbc);
        gbc.gridx = 1;
        formPanel.add(funcComboBox, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        JDialog dialog = new JDialog(this, isEdit ? "Edytuj Pracownika" : "Dodaj Pracownika", true);
        dialog.getContentPane().setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().add(formPanel, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

        final boolean[] confirmed = {false};

        okButton.addActionListener(e -> {

            String email = emailField.getText().trim();
            if (email.isEmpty() || firstNameField.getText().trim().isEmpty() || lastNameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Proszę wypełnić wszystkie pola i wybrać funkcję.", "Walidacja", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!email.endsWith("@pw.edu.pl")) {
                JOptionPane.showMessageDialog(dialog, "Email musi kończyć się na @pw.edu.pl", "Nieprawidłowy email", JOptionPane.WARNING_MESSAGE);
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
                String updateSql = "UPDATE workers SET email = ?, first_name = ?, name = ?, worker_func = ? WHERE worker_id = ?";
                try (PreparedStatement ps = connection.prepareStatement(updateSql)) {
                    ps.setString(1, email);
                    ps.setString(2, firstName);
                    ps.setString(3, lastName);
                    ps.setString(4, workerFunc);
                    ps.setInt(5, workerId);
                    ps.executeUpdate();
                }

                String oldEmail = rowData.get(1).toString();
                if (!oldEmail.equals(email)) {
                    accountDAO.update_email(oldEmail, email);
                }

            } else {
                connection.setAutoCommit(false);
                try {

                    // Insert account if not exists using AccountDAO
                    AccountDAO accountDAO = new AccountDAO(connection);
                    try {
                        if (!accountDAO.existsByEmail(email)) {
                            Account newAccount = new Account(email, "haslo", Account.UserType.WORKER);
                            boolean inserted = accountDAO.insert(newAccount);
                            if (!inserted) {
                                JOptionPane.showMessageDialog(this, "Nie udało się utworzyć konta dla pracownika.", "Błąd", JOptionPane.ERROR_MESSAGE);
                                return;
                            }
                        }
                        else{
                            JOptionPane.showMessageDialog(this, "Nie udało się utworzyć konta dla pracownika. Konto o podanym email już istnieje.", "Błąd", JOptionPane.ERROR_MESSAGE);
                            return;
                        }
                    } catch (SQLException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(this, "Błąd bazy danych podczas tworzenia konta: " + ex.getMessage(), "Błąd", JOptionPane.ERROR_MESSAGE);
                        return;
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
            JOptionPane.showMessageDialog(this, "Błąd w dodawaniu pracownika: " + ex.getMessage());
        }
    }


    private JPanel createRoomsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("Pokoje");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(titleLabel, BorderLayout.NORTH);

        String[] columns = {"ID Pokoju", "Pokój", "Segment", "Piętro"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (isSelected) {
                    c.setBackground(table.getSelectionBackground());
                    c.setForeground(table.getSelectionForeground());
                } else {
                    c.setBackground(row % 2 == 0 ? new Color(245, 245, 245) : Color.WHITE);
                    c.setForeground(table.getForeground());
                }
                return c;
            }
        });

        // Hide Room ID column
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setWidth(0);
        table.getColumnModel().getColumn(0).setPreferredWidth(0);

        JScrollPane scrollPane = new JScrollPane(table);
        panel.add(scrollPane, BorderLayout.CENTER);

        JButton addBtn = new JButton("Dodaj");
        JButton editBtn = new JButton("Edytuj");
        JButton deleteBtn = new JButton("Usuń");

        for (JButton btn : new JButton[]{addBtn, editBtn, deleteBtn}) {
            btn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            btn.setForeground(Color.WHITE);
            btn.setFocusPainted(false);
        }

        addBtn.setBackground(new Color(76, 175, 80));
        editBtn.setBackground(new Color(33, 150, 243));
        deleteBtn.setBackground(new Color(244, 67, 54));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);

        panel.add(buttonPanel, BorderLayout.SOUTH);

        loadRooms(model);

        addBtn.addActionListener(e -> showRoomForm(null, model));
        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int modelRow = table.convertRowIndexToModel(row);
                Vector<?> rowData = (Vector<?>) model.getDataVector().elementAt(modelRow);
                showRoomForm(rowData, model);
            } else {
                JOptionPane.showMessageDialog(panel, "Wybierz pokój do edycji.");
            }
        });

        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int modelRow = table.convertRowIndexToModel(row);
                int confirm = JOptionPane.showConfirmDialog(
                        panel,
                        "Czy na pewno chcesz usunąć ten pokój?",
                        "Wywalanie pokoju",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );

                if (confirm == JOptionPane.YES_OPTION) {
                    int roomId = Integer.parseInt(model.getValueAt(modelRow, 0).toString());

                    try (PreparedStatement ps = connection.prepareStatement("DELETE FROM rooms WHERE room_id = ?")) {
                        ps.setInt(1, roomId);
                        ps.executeUpdate();
                        model.removeRow(modelRow);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(panel, "Error deleting room: " + ex.getMessage());
                    }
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
        formPanel.add(new JLabel("Numer pokoju:"), gbc);
        gbc.gridx = 1;
        formPanel.add(nameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Segment:"), gbc);
        gbc.gridx = 1;
        formPanel.add(segmentField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Pietro:"), gbc);
        gbc.gridx = 1;
        formPanel.add(floorSpinner, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Anuluj");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        JDialog dialog = new JDialog(this, isEdit ? "Edytuj pokój" : "Dodaj pokój", true);
        dialog.getContentPane().setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().add(formPanel, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

        final boolean[] confirmed = {false};

        okButton.addActionListener(e -> {
            if (nameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Proszę wypełnić numer pokoju", "Walidacja", JOptionPane.WARNING_MESSAGE);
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
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] columns = {"Nazwa", "Kategoria"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JLabel titleLabel = new JLabel("Kategorie Usterek");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(titleLabel, BorderLayout.NORTH);

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));
        table.getTableHeader().setReorderingAllowed(false);

        // Zebra striping
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, col);
                if (isSelected) {
                    c.setBackground(tbl.getSelectionBackground());
                    c.setForeground(tbl.getSelectionForeground());
                } else {
                    c.setBackground(row % 2 == 0 ? new Color(245, 245, 245) : Color.WHITE);
                    c.setForeground(tbl.getForeground());
                }
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        loadDefects(model);

        JButton addBtn = new JButton("Dodaj");
        addBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        addBtn.setBackground(new Color(76, 175, 80)); // Green
        addBtn.setForeground(Color.WHITE);
        addBtn.setFocusPainted(false);

        JButton editBtn = new JButton("Edytuj");
        editBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        editBtn.setBackground(new Color(33, 150, 243)); // Blue
        editBtn.setForeground(Color.WHITE);
        editBtn.setFocusPainted(false);

        JButton deleteBtn = new JButton("Usuń");
        deleteBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        deleteBtn.setBackground(new Color(244, 67, 54)); // Red
        deleteBtn.setForeground(Color.WHITE);
        deleteBtn.setFocusPainted(false);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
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
                JOptionPane.showMessageDialog(panel, "Wybierz rodzaj usterki do edycji.", "Brak wyboru", JOptionPane.WARNING_MESSAGE);
            }
        });

        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int confirm = JOptionPane.showConfirmDialog(panel,
                        "Czy na pewno chcesz usunąć ten rodzaj usterki?",
                        "Usuwanie usterki",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (confirm == JOptionPane.YES_OPTION) {
                    String defectName = model.getValueAt(row, 0).toString();
                    try (PreparedStatement ps = connection.prepareStatement("DELETE FROM defects WHERE defect_name = ?")) {
                        ps.setString(1, defectName);
                        ps.executeUpdate();
                        model.removeRow(row);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(panel, "Error deleting defect: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(panel, "Wybierz rodzaj usterki do usunięcia.", "Brak wyboru", JOptionPane.WARNING_MESSAGE);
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
        formPanel.add(new JLabel("Nazwa usterki:"), gbc);
        gbc.gridx = 1;
        formPanel.add(defectNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Kategoria:"), gbc);
        gbc.gridx = 1;
        formPanel.add(funcComboBox, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Anuluj");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        JDialog dialog = new JDialog(this, isEdit ? "Edytuj usterkę" : "Dodaj usterkę", true);
        dialog.getContentPane().setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().add(formPanel, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

        final boolean[] confirmed = {false};

        okButton.addActionListener(e -> {
            if (defectNameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Proszę wypełnić nazwę usterki", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (funcComboBox.getSelectedItem() == null) {
                JOptionPane.showMessageDialog(dialog, "Proszę wtbrać kategorię usterki", "Validation", JOptionPane.WARNING_MESSAGE);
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
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Title label
        JLabel titleLabel = new JLabel("Rejestracje");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(titleLabel, BorderLayout.NORTH);

        // Table columns
        String[] columns = {"ID", "Usterka", "Pokój", "Zgłaszający", "Data", "Przydzielony Pracownik", "Status", "Wybór Pracownika"};

        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return col == 7; // Only "Assign To Worker" editable
            }
        };

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));
        table.getTableHeader().setReorderingAllowed(false);

        // Hide ID column (0)
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setWidth(0);
        table.getColumnModel().getColumn(0).setPreferredWidth(0);

        // Zebra striping for rows
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);

                if (isSelected) {
                    c.setBackground(tbl.getSelectionBackground());
                    c.setForeground(tbl.getSelectionForeground());
                } else {
                    c.setBackground(row % 2 == 0 ? new Color(245, 245, 245) : Color.WHITE);
                    c.setForeground(tbl.getForeground());
                }
                return c;
            }
        });

        // Renderer for "Assign To Worker" column (7) to show combo box text properly
        table.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                String text = (value != null) ? value.toString() : "Wybierz Pracownika...";
                setText(text);
                setFont(new Font("Segoe UI", Font.PLAIN, 15));
                if (isSelected) {
                    setBackground(tbl.getSelectionBackground());
                    setForeground(tbl.getSelectionForeground());
                } else {
                    setBackground(tbl.getBackground());
                    setForeground(tbl.getForeground());
                }
                return this;
            }
        });

        // Editor for "Assign To Worker" column (combo box)
        table.getColumnModel().getColumn(7).setCellEditor(new DefaultCellEditor(new JComboBox<String>()) {
            private JComboBox<String> comboBox;

            @Override
            public Component getTableCellEditorComponent(JTable tbl, Object value,
                                                         boolean isSelected, int row, int column) {
                comboBox = new JComboBox<>();
                comboBox.setFont(new Font("Segoe UI", Font.PLAIN, 15));

                String defectName = (String) tbl.getValueAt(row, 1);
                if (defectName == null || defectName.trim().isEmpty()) {
                    comboBox.addItem("Usterka bez nazwy.");
                    return comboBox;
                }

                String funcName = getFunctionNameForDefect(defectName);
                if (funcName == null || funcName.trim().isEmpty()) {
                    comboBox.addItem("Usterka bez kategorii");
                    return comboBox;
                }

                List<String> workers = loadWorkersByFunction(funcName);

                comboBox.addItem("Wybierz Pracownika...");
                for (String worker : workers) {
                    comboBox.addItem(worker);
                }

                if (value != null && !value.toString().trim().isEmpty() && !value.toString().equals("Wybierz Pracownika...")) {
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
        scrollPane.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        panel.add(scrollPane, BorderLayout.CENTER);

        // Buttons styled consistently
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton assignBtn = new JButton("Przypisz");
        JButton refreshBtn = new JButton("Odśwież");
        JButton viewDetailsBtn = new JButton("Szczegóły");

        Font btnFont = new Font("Segoe UI", Font.BOLD, 16);
        Color assignColor = new Color(76, 175, 80);
        Color refreshColor = new Color(33, 150, 243);
        Color detailsColor = new Color(255, 193, 7);

        assignBtn.setFont(btnFont);
        assignBtn.setBackground(assignColor);
        assignBtn.setForeground(Color.WHITE);
        assignBtn.setFocusPainted(false);

        refreshBtn.setFont(btnFont);
        refreshBtn.setBackground(refreshColor);
        refreshBtn.setForeground(Color.WHITE);
        refreshBtn.setFocusPainted(false);

        viewDetailsBtn.setFont(btnFont);
        viewDetailsBtn.setBackground(detailsColor);
        viewDetailsBtn.setForeground(Color.BLACK);
        viewDetailsBtn.setFocusPainted(false);

        buttonPanel.add(assignBtn);
        buttonPanel.add(refreshBtn);
        buttonPanel.add(viewDetailsBtn);

        panel.add(buttonPanel, BorderLayout.SOUTH);

        // Button actions (mostly unchanged)
        assignBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(panel, "Wybierz zgłoszenie z tabeli.", "Brak zaznaczenia", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (table.isEditing()) {
                if (!table.getCellEditor().stopCellEditing()) {
                    table.getCellEditor().cancelCellEditing();
                }
            }

            try {
                Object regIdObj = model.getValueAt(row, 0);
                Object workerObj = model.getValueAt(row, 7);

                if (regIdObj == null) {
                    JOptionPane.showMessageDialog(panel, "Nieprawidłowe ID rejestracji.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                String registrationId = regIdObj.toString();
                String selectedWorker = (workerObj != null) ? workerObj.toString().trim() : "";

                if (selectedWorker.isEmpty() || selectedWorker.equals("Wybierz Pracownika...")) {
                    JOptionPane.showMessageDialog(panel,
                            "Wybierz pracownika z rozwijanej listy w kolumnie 'Przypisz do pracownika'.", "Weryfikacja", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                int workerId = getWorkerIdByFullName(selectedWorker);
                if (workerId <= 0) {
                    JOptionPane.showMessageDialog(panel,
                            "Nie znaleziono pracownika: " + selectedWorker + "\nOdśwież i spróbuj ponownie.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                String currentWorker = (String) model.getValueAt(row, 5);
                if (selectedWorker.equals(currentWorker)) {
                    JOptionPane.showMessageDialog(panel,
                            "Ta rejestracja jest już przypisana do " + selectedWorker, "Info", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }

                String sql = "UPDATE registrations SET worker_id = ?, assigned = TRUE WHERE registration_id = ?";
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setInt(1, workerId);
                    ps.setInt(2, Integer.parseInt(registrationId));

                    int rowsUpdated = ps.executeUpdate();
                    if (rowsUpdated > 0) {
                        JOptionPane.showMessageDialog(panel,
                                "Pomyślnie przypisano " + selectedWorker + " do zgłoszenia #" + registrationId, "Sukces", JOptionPane.INFORMATION_MESSAGE);
                        loadRegistrations(model);
                    } else {
                        JOptionPane.showMessageDialog(panel,
                                "Nie udało się zaktualizować bazy danych. Zgłoszenie może nie istnieć.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(panel, "Nieprawidłowy format ID zgłoszenia: " + ex.getMessage(), "Błąd", JOptionPane.ERROR_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(panel, "Błąd bazy danych: " + ex.getMessage(), "Błąd", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel, "Nieoczekiwany błąd: " + ex.getMessage(), "Błąd", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        });

        refreshBtn.addActionListener(e -> loadRegistrations(model));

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
                        "Szczegóły zgłoszenia:\n\n" +
                                "ID: %s\n" +
                                "Usterka: %s\n" +
                                "Pokój: %s\n" +
                                "Zgłaszający: %s\n" +
                                "Data: %s\n" +
                                "Przypisany pracownik: %s\n" +
                                "Status: %s",
                        regId, defect, room, reporter, date,
                        (worker != null && !worker.isEmpty()) ? worker : "Nie przypisano",
                        status
                );

                JOptionPane.showMessageDialog(panel, details, "Szczegóły zgłoszenia", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(panel, "Wybierz zgłoszenie, aby zobaczyć szczegóły.", "Brak zaznaczenia", JOptionPane.WARNING_MESSAGE);
            }
        });

        loadRegistrations(model);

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
                    System.err.println("Brak kategorii dla usterki: " + defectName);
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
                    status = "Naprawione";
                } else if (assigned) {
                    status = "Przydzielone";
                } else {
                    status = "Nieprzydzielone";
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
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] columns = {"Nazwa funkcji pracownika"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JLabel titleLabel = new JLabel("Funkcje Pracownika");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(titleLabel, BorderLayout.NORTH);

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));
        table.getTableHeader().setReorderingAllowed(false);

        // Zebra striping
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, col);
                if (isSelected) {
                    c.setBackground(tbl.getSelectionBackground());
                    c.setForeground(tbl.getSelectionForeground());
                } else {
                    c.setBackground(row % 2 == 0 ? new Color(245, 245, 245) : Color.WHITE);
                    c.setForeground(tbl.getForeground());
                }
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        loadWorkerFunctions(model);

        // Buttons with colors and fonts
        JButton addBtn = new JButton("Dodaj");
        addBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        addBtn.setBackground(new Color(76, 175, 80)); // Green
        addBtn.setForeground(Color.WHITE);
        addBtn.setFocusPainted(false);

        JButton editBtn = new JButton("Edytuj");
        editBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        editBtn.setBackground(new Color(33, 150, 243)); // Blue
        editBtn.setForeground(Color.WHITE);
        editBtn.setFocusPainted(false);

        JButton deleteBtn = new JButton("Usuń");
        deleteBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        deleteBtn.setBackground(new Color(244, 67, 54)); // Red
        deleteBtn.setForeground(Color.WHITE);
        deleteBtn.setFocusPainted(false);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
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
                JOptionPane.showMessageDialog(panel, "Wybierz funkcję pracownika do edycji.", "Brak zaznaczenia", JOptionPane.WARNING_MESSAGE);
            }
        });

        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                int confirm = JOptionPane.showConfirmDialog(panel,
                        "Czy na pewno chcesz usunąć tą funkcję pracownika?",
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
                        JOptionPane.showMessageDialog(panel, "Error deleting worker function: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(panel, "Wybierz funkcję pracownika do usunięcia.", "Brak zaznaczenia", JOptionPane.WARNING_MESSAGE);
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
        formPanel.add(new JLabel("Nazwa funkcji:"), gbc);
        gbc.gridx = 1;
        formPanel.add(funcNameField, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Anuluj");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        JDialog dialog = new JDialog(this, isEdit ? "Edytuj funkcję pracownika" : "Dodaj funkcję pracownika", true);
        dialog.getContentPane().setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().add(formPanel, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);

        final boolean[] confirmed = {false};

        okButton.addActionListener(e -> {
            if (funcNameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Proszę wypełnić nazwę funkcji pracownika", "Weryfikacja", JOptionPane.WARNING_MESSAGE);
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
                JOptionPane.showMessageDialog(this, "Brak zmian do zapisu.");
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
