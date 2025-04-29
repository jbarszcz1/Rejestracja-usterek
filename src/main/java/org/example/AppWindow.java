package org.example;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.*;

public class AppWindow extends JFrame {

    private JComboBox<Room> roomComboBox;
    private JComboBox<String> categoryFilterComboBox;
    private JTable defectTable;
    private DefaultTableModel defectTableModel;

    private Connection connection;

    public AppWindow(Connection connection) {
        this.connection = connection;

        setTitle("Room Defects Manager (Database)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);

        JPanel topPanel = new JPanel(new FlowLayout());

        roomComboBox = new JComboBox<>();
        categoryFilterComboBox = new JComboBox<>(new String[]{"All Categories"});
        JButton refreshButton = new JButton("Refresh");
        JButton addDefectButton = new JButton("Add Defect");

        topPanel.add(new JLabel("Select Room:"));
        topPanel.add(roomComboBox);
        topPanel.add(new JLabel("Filter by Category:"));
        topPanel.add(categoryFilterComboBox);
        topPanel.add(refreshButton);
        topPanel.add(addDefectButton);

        defectTableModel = new DefaultTableModel(new String[]{"Registration ID", "Defect Name", "Category"}, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        defectTable = new JTable(defectTableModel);
        defectTable.setAutoCreateRowSorter(true);

        JScrollPane scrollPane = new JScrollPane(defectTable);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(topPanel, BorderLayout.NORTH);
        getContentPane().add(scrollPane, BorderLayout.CENTER);

        refreshButton.addActionListener(e -> updateDefectTable());
        roomComboBox.addActionListener(e -> updateDefectTable());
        categoryFilterComboBox.addActionListener(e -> updateDefectTable());

        addDefectButton.addActionListener(e -> openAddDefectDialog());

        loadRooms();
        loadCategories(); // Load all worker functions

        setVisible(true);
    }

    private void loadRooms() {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT room_id, room_name FROM rooms")) {

            roomComboBox.removeAllItems();
            while (rs.next()) {
                int id = rs.getInt("room_id");
                String name = rs.getString("room_name");
                roomComboBox.addItem(new Room(id, name));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading rooms", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadCategories() {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT func_name FROM worker_functions")) {

            while (rs.next()) {
                String category = rs.getString("func_name");
                categoryFilterComboBox.addItem(category);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading categories", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openAddDefectDialog() {
        Room selectedRoom = (Room) roomComboBox.getSelectedItem();
        if (selectedRoom == null) {
            JOptionPane.showMessageDialog(this, "Please select a room first.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Create a dialog
        JDialog dialog = new JDialog(this, "Add Defect", true);
        dialog.setSize(300, 200);
        dialog.setLayout(new FlowLayout());

        JComboBox<String> defectComboBox = new JComboBox<>();

        // Load available defects
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT defect_name FROM defects")) {
            while (rs.next()) {
                defectComboBox.addItem(rs.getString("defect_name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading defects", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JButton submitButton = new JButton("Add");

        submitButton.addActionListener(ev -> {
            String selectedDefect = (String) defectComboBox.getSelectedItem();
            if (selectedDefect != null) {
                try (PreparedStatement stmt = connection.prepareStatement(
                        "INSERT INTO registrations (defect_name, room_id, user_id, date) VALUES (?, ?, ?, ?)")) {
                    stmt.setString(1, selectedDefect);
                    stmt.setInt(2, selectedRoom.getId());
                    stmt.setInt(3, 1); // Replace 1 with the actual user_id
                    stmt.setDate(4, new java.sql.Date(System.currentTimeMillis()));

                    stmt.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Defect added successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                    dialog.dispose(); // Close dialog
                    updateDefectTable(); // Refresh table
                } catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Error adding defect", "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        dialog.add(new JLabel("Select Defect:"));
        dialog.add(defectComboBox);
        dialog.add(submitButton);

        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void updateDefectTable() {
        Room selectedRoom = (Room) roomComboBox.getSelectedItem();
        String selectedCategory = (String) categoryFilterComboBox.getSelectedItem();

        if (selectedRoom == null) return;

        String query = "SELECT r.registration_id, r.defect_name, d.worker_func " +
                "FROM registrations r " +
                "JOIN defects d ON r.defect_name = d.defect_name " +
                "WHERE r.room_id = ?";
        if (selectedCategory != null && !"All Categories".equals(selectedCategory)) {
            query += " AND d.worker_func = ?";
        }

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, selectedRoom.getId());
            if (selectedCategory != null && !"All Categories".equals(selectedCategory)) {
                stmt.setString(2, selectedCategory);
            }

            ResultSet rs = stmt.executeQuery();

            defectTableModel.setRowCount(0); // Clear

            while (rs.next()) {
                int registrationId = rs.getInt("registration_id");
                String defectName = rs.getString("defect_name");
                String category = rs.getString("worker_func");

                defectTableModel.addRow(new Object[]{registrationId, defectName, category});
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading defects", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static class Room {
        private int id;
        private String name;

        public Room(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static void main(String[] args) {
        Connection connection = DatabaseManager.getConnection();
        if (connection != null) {
            SwingUtilities.invokeLater(() -> new AppWindow(connection));
        } else {
            System.err.println("Cannot connect to the database!");
        }
    }
}
