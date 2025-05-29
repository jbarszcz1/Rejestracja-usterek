package org.example;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.*;
import java.util.Date;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class AppWindow extends JFrame {

    private JComboBox<Integer> floorComboBox;
    private JComboBox<Room> roomComboBox;
    private JComboBox<ResidentEntry> residentComboBox;
    private JComboBox<String> categoryFilterComboBox;
    private JTable defectTable;
    private DefaultTableModel defectTableModel;

    private Connection connection;

    public AppWindow(Connection connection) {
        this.connection = connection;

        setTitle("Room Defects Manager (Database)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);

        JPanel topPanel = new JPanel(new FlowLayout());

        roomComboBox = new JComboBox<>();
        roomComboBox.setEnabled(false);
        residentComboBox = new JComboBox<>();
        residentComboBox.setEnabled(false);
        floorComboBox = new JComboBox<>();
        categoryFilterComboBox = new JComboBox<>(new String[]{"All Categories"});
        JButton refreshButton = new JButton("Refresh");
        JButton addDefectButton = new JButton("Add Defect");
        JButton changePasswordButton = new JButton("Change Password");

        floorComboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                if (value == null) {
                    value = "Select floor";
                }
                return super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            }
        });

        defectTableModel = new DefaultTableModel(new String[]{"Date", "Defect Name", "Category", "Status"}, 0) {

            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        defectTable = new JTable(defectTableModel);
        defectTable.setAutoCreateRowSorter(true);

        JScrollPane scrollPane = new JScrollPane(defectTable);

        topPanel.add(new JLabel("Select Floor:"));
        topPanel.add(floorComboBox);
        topPanel.add(new JLabel("Select Room:"));
        topPanel.add(roomComboBox);
        topPanel.add(new JLabel("Select Resident:"));
        topPanel.add(residentComboBox);
        topPanel.add(new JLabel("Filter by Category:"));
        topPanel.add(categoryFilterComboBox);
        topPanel.add(refreshButton);
        topPanel.add(addDefectButton);
        topPanel.add(changePasswordButton);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(topPanel, BorderLayout.NORTH);
        getContentPane().add(scrollPane, BorderLayout.CENTER);

        // Add action listeners
        changePasswordButton.addActionListener(e -> openChangePasswordDialog());
        refreshButton.addActionListener(e -> updateDefectTable());
        roomComboBox.addActionListener(e -> {
            updateResidentsComboBox();
            updateDefectTable();
        });
        residentComboBox.addActionListener(e -> updateDefectTable());
        floorComboBox.addActionListener(e -> {
            Integer selectedFloor = (Integer) floorComboBox.getSelectedItem();
            if (selectedFloor != null) {
                loadRoomsForFloor(selectedFloor);
                roomComboBox.setEnabled(true);  // Enable room selection after floor is selected
            } else {
                roomComboBox.setEnabled(false);  // Disable room selection if no floor selected
            }
        });
        categoryFilterComboBox.addActionListener(e -> updateDefectTable());

        addDefectButton.addActionListener(e -> openAddDefectDialog());

        loadFloors();
        loadCategories();

        setVisible(true);

        defectTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int selectedRow = defectTable.getSelectedRow();
                    if (selectedRow != -1) {
                        String defectName = (String) defectTable.getValueAt(selectedRow, 1);
                        showDefectDetails(defectName);
                    }
                }
            }
        });
    }

    private void openChangePasswordDialog() {
        JDialog dialog = new JDialog(this, "Change Password", true);
        dialog.setSize(400, 300);
        dialog.setLayout(new BorderLayout());
        dialog.setLocationRelativeTo(this);

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;

        JTextField emailField = new JTextField(20);
        JPasswordField currentPasswordField = new JPasswordField(20);
        JPasswordField newPasswordField = new JPasswordField(20);
        JPasswordField confirmPasswordField = new JPasswordField(20);

        // Email field
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1;
        formPanel.add(emailField, gbc);

        // Current password field
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Current Password:"), gbc);
        gbc.gridx = 1;
        formPanel.add(currentPasswordField, gbc);

        // New password field
        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("New Password:"), gbc);
        gbc.gridx = 1;
        formPanel.add(newPasswordField, gbc);

        // Confirm password field
        gbc.gridx = 0; gbc.gridy = 3;
        formPanel.add(new JLabel("Confirm New Password:"), gbc);
        gbc.gridx = 1;
        formPanel.add(confirmPasswordField, gbc);

        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton changeButton = new JButton("Change Password");
        JButton cancelButton = new JButton("Cancel");

        changeButton.addActionListener(e -> {
            String email = emailField.getText().trim();
            String currentPassword = new String(currentPasswordField.getPassword());
            String newPassword = new String(newPasswordField.getPassword());
            String confirmPassword = new String(confirmPasswordField.getPassword());

            // Validation
            if (email.isEmpty() || currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Please fill in all fields.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                JOptionPane.showMessageDialog(dialog, "New passwords do not match.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (newPassword.length() < 6) {
                JOptionPane.showMessageDialog(dialog, "New password must be at least 6 characters long.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Verify current password and update
            if (changePassword(email, currentPassword, newPassword)) {
                JOptionPane.showMessageDialog(dialog, "Password changed successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog, "Invalid email or current password.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        buttonPanel.add(changeButton);
        buttonPanel.add(cancelButton);

        dialog.add(formPanel, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private boolean changePassword(String email, String currentPassword, String newPassword) {
        // First verify the current email and password
        try (PreparedStatement verifyStmt = connection.prepareStatement(
                "SELECT password FROM accounts WHERE email = ?")) {

            verifyStmt.setString(1, email);
            ResultSet rs = verifyStmt.executeQuery();

            if (rs.next()) {
                String storedPassword = rs.getString("password");

                // Check if current password matches
                if (verifyPassword(currentPassword, storedPassword)) {
                    // Hash the new password
                    String hashedNewPassword = hashPassword(newPassword);

                    // Update password
                    try (PreparedStatement updateStmt = connection.prepareStatement(
                            "UPDATE accounts SET password = ? WHERE email = ?")) {

                        updateStmt.setString(1, hashedNewPassword);
                        updateStmt.setString(2, email);

                        int rowsAffected = updateStmt.executeUpdate();
                        return rowsAffected > 0;

                    } catch (SQLException e) {
                        e.printStackTrace();
                        JOptionPane.showMessageDialog(this, "Error updating password: " + e.getMessage(),
                                "Database Error", JOptionPane.ERROR_MESSAGE);
                        return false;
                    }
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error verifying credentials: " + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }

        return false;
    }

    private String hashPassword(String password) {
        try {
            // Generate a random salt
            SecureRandom random = new SecureRandom();
            byte[] salt = new byte[16];
            random.nextBytes(salt);

            // Hash the password with salt
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            byte[] hashedPassword = md.digest(password.getBytes("UTF-8"));

            // Combine salt and hash for storage
            String saltBase64 = Base64.getEncoder().encodeToString(salt);
            String hashBase64 = Base64.getEncoder().encodeToString(hashedPassword);

            return saltBase64 + ":" + hashBase64;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error hashing password", e);
        }
    }

    private boolean verifyPassword(String inputPassword, String storedPassword) {
        try {
            // Check if password is already hashed (new format)
            if (storedPassword.contains(":")) {
                // Split salt and hash
                String[] parts = storedPassword.split(":");
                if (parts.length != 2) {
                    return false;
                }

                String saltBase64 = parts[0];
                String storedHashBase64 = parts[1];

                // Decode salt
                byte[] salt = Base64.getDecoder().decode(saltBase64);

                // Hash input password with same salt
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                md.update(salt);
                byte[] inputHash = md.digest(inputPassword.getBytes("UTF-8"));
                String inputHashBase64 = Base64.getEncoder().encodeToString(inputHash);

                // Compare hashes
                return storedHashBase64.equals(inputHashBase64);

            } else {
                // Old format - plain text password (for backward compatibility)
                // This allows migration from plain text to hashed passwords
                return inputPassword.equals(storedPassword);
            }

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private void showDefectDetails(String defectName) {
        Room selectedRoom = (Room) roomComboBox.getSelectedItem();
        ResidentEntry selectedResident = (ResidentEntry) residentComboBox.getSelectedItem();
        if (selectedRoom == null || selectedResident == null || defectName == null) {
            return;
        }
        try(PreparedStatement stmt = connection.prepareStatement(
                "SELECT r.date, r.description, r.image_url, res.first_name, res.name, room.room_name FROM registrations r " +
                        " JOIN residents res ON r.user_id = res.user_id" +
                        " JOIN rooms room ON room.room_id = res.room_id" +
                        " WHERE r.defect_name = ? AND r.room_id = ? AND r.user_id = ? ORDER BY r.date DESC LIMIT 1"))
        {

            stmt.setString(1, defectName);
            stmt.setInt(2, selectedRoom.getId());
            stmt.setInt(3, selectedResident.getUserId());

            ResultSet rs = stmt.executeQuery();
            if(rs.next()){
                String description = rs.getString("description");
                String imageUrl = rs.getString("image_url");
                Date date = rs.getDate("date");
                String firstName = rs.getString("first_name");
                String name = rs.getString("name");
                String roomName = rs.getString("room_name");

                JDialog dialog = new JDialog(this, "Defect Details", true);
                dialog.setSize(800, 600);
                dialog.setLayout(new BorderLayout());

                JPanel contentPanel = new JPanel();
                contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
                contentPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

                // Creating defect label and adding it to window
                JLabel defectNameLabel = new JLabel("Defect Name: " + defectName);
                contentPanel.add(defectNameLabel);
                contentPanel.add(Box.createVerticalStrut(5));

                // Creating date label and adding it to window
                JLabel dateLabel = new JLabel("Date of registration: " + date.toString());
                contentPanel.add(dateLabel);
                contentPanel.add(Box.createVerticalStrut(5));

                // Creating resident label and adding it to window
                JLabel residentLabel = new JLabel("Resident name: " + firstName + " " + name);
                contentPanel.add(residentLabel);
                contentPanel.add(Box.createVerticalStrut(5));

                // Creating room label and adding it to window
                JLabel roomLabel = new JLabel("Room name: " + roomName);
                contentPanel.add(roomLabel);
                contentPanel.add(Box.createVerticalStrut(5));

                // Prevents cutting text in labels
                residentLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, residentLabel.getPreferredSize().height));
                roomLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, roomLabel.getPreferredSize().height));
                dateLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, dateLabel.getPreferredSize().height));
                defectNameLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, defectNameLabel.getPreferredSize().height));

                // Creating description text area
                JTextArea descriptionTextArea = new JTextArea(description != null ? description : "No description");
                descriptionTextArea.setLineWrap(true);
                descriptionTextArea.setWrapStyleWord(true);
                descriptionTextArea.setEditable(false);
                descriptionTextArea.setRows(8); // 8 rows visible
                JScrollPane descriptionScrollPane = new JScrollPane(descriptionTextArea);
                descriptionScrollPane.setAlignmentX(Component.LEFT_ALIGNMENT);
                contentPanel.add(descriptionScrollPane);
                contentPanel.add(Box.createVerticalStrut(10));

                // Adding image with proper scaling
                JLabel imageLabel = new JLabel();
                if (imageUrl != null && !imageUrl.isEmpty()) {
                    try{
                        ImageIcon icon = new ImageIcon(imageUrl);
                        Image image = icon.getImage();

                        int maxWidth = 400;
                        int maxHeight = 400;

                        int width = image.getWidth(null);
                        int height = image.getHeight(null);

                        double scale = Math.min((double) maxWidth / width, (double) maxHeight / height);
                        int scaledWidth = (int) (scale * width);
                        int scaledHeight = (int) (scale * height);
                        Image scaled = image.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH);

                        imageLabel.setIcon(new ImageIcon(scaled));

                    } catch (Exception e){
                        imageLabel.setText("No image found");
                    }
                } else{
                    imageLabel.setText("No image");
                }
                imageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                contentPanel.add(imageLabel);

                JScrollPane mainScrollPane = new JScrollPane(contentPanel);
                dialog.add(mainScrollPane, BorderLayout.CENTER);

                dialog.setLocationRelativeTo(this);
                dialog.setVisible(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadFloors() {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT DISTINCT floor_number FROM rooms ORDER BY floor_number")) {

            floorComboBox.removeAllItems();
            floorComboBox.addItem(null); // Placeholder "no selection"

            while (rs.next()) {
                floorComboBox.addItem(rs.getInt("floor_number"));
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading floors", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadRooms() {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT room_id, room_name, segment_name, floor_number FROM rooms")) {

            roomComboBox.removeAllItems();
            while (rs.next()) {
                int id = rs.getInt("room_id");
                String name = rs.getString("room_name");
                String segment = rs.getString("segment_name");
                int floor = rs.getInt("floor_number");
                roomComboBox.addItem(new Room(id, name, segment, floor));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading rooms", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadRoomsForFloor(int floor) {
        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT room_id, room_name, segment_name, floor_number FROM rooms WHERE floor_number = ? ORDER BY room_name")) {

            stmt.setInt(1, floor);
            ResultSet rs = stmt.executeQuery();

            roomComboBox.removeAllItems();
            while (rs.next()) {
                int id = rs.getInt("room_id");
                String name = rs.getString("room_name");
                String segment = rs.getString("segment_name");
                int floorNumber = rs.getInt("floor_number");

                roomComboBox.addItem(new Room(id, name, segment, floorNumber));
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

    private void updateResidentsComboBox() {
        Room selectedRoom = (Room) roomComboBox.getSelectedItem();
        if (selectedRoom != null) {
            // Jeśli pokój to kuchnia, to wczytujemy wszystkich mieszkańców piętra
            if (selectedRoom.name.equalsIgnoreCase("kuchnia")) {
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT r.user_id, r.first_name, r.name " +
                                "FROM residents r " +
                                "JOIN rooms rm ON r.room_id = rm.room_id " +
                                "WHERE rm.floor_number = ?")) {
                    ps.setInt(1, selectedRoom.floor); // Używamy tylko piętra, bo to kuchnia
                    ResultSet rs = ps.executeQuery();
                    residentComboBox.removeAllItems();
                    while (rs.next()) {
                        int userId = rs.getInt("user_id");
                        String fullName = rs.getString("first_name") + " " + rs.getString("name");
                        residentComboBox.addItem(new ResidentEntry(userId, fullName));
                    }
                    residentComboBox.setEnabled(true); // Aktywujemy combo box, bo są dostępni mieszkańcy
                } catch (SQLException e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Error loading residents", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                // Standardowa logika, kiedy wybrano pokój z przypisanym mieszkańcem
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT user_id, first_name, name FROM residents WHERE room_id = ?")) {
                    ps.setInt(1, selectedRoom.getId());
                    ResultSet rs = ps.executeQuery();
                    residentComboBox.removeAllItems();
                    while (rs.next()) {
                        int userId = rs.getInt("user_id");
                        String fullName = rs.getString("first_name") + " " + rs.getString("name");
                        residentComboBox.addItem(new ResidentEntry(userId, fullName));
                    }
                    residentComboBox.setEnabled(true); // Aktywujemy combo box, bo są dostępni mieszkańcy
                } catch (SQLException e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Error loading residents", "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else {
            residentComboBox.setEnabled(false);  // Wyłączamy combo box, gdy nie ma wybranego pokoju
        }
    }



    private void openAddDefectDialog() {
        Room selectedRoom = (Room) roomComboBox.getSelectedItem();
        ResidentEntry selectedResident = (ResidentEntry) residentComboBox.getSelectedItem();

        if (selectedRoom == null || selectedResident == null) {
            JOptionPane.showMessageDialog(this, "Please select both a room and a resident to add a defect.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Add Defect", true);
        dialog.setSize(400, 350);
        dialog.setLayout(new BoxLayout(dialog.getContentPane(), BoxLayout.Y_AXIS));
        dialog.setLocationRelativeTo(this);

        JPanel formPanel = new JPanel(new GridLayout(0, 1));
        JComboBox<String> defectComboBox = new JComboBox<>();
        JTextArea descriptionArea = new JTextArea(4, 20);
        JButton uploadImageButton = new JButton("Choose Image");
        JLabel selectedImageLabel = new JLabel("No image selected");
        final String[] selectedImagePath = {null};

        // Load defects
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

        uploadImageButton.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            int result = fileChooser.showOpenDialog(dialog);
            if (result == JFileChooser.APPROVE_OPTION) {
                selectedImagePath[0] = fileChooser.getSelectedFile().getAbsolutePath();
                selectedImageLabel.setText("Selected: " + fileChooser.getSelectedFile().getName());
            }
        });

        JButton submitButton = new JButton("Add Defect");

        submitButton.addActionListener(ev -> {
            String selectedDefect = (String) defectComboBox.getSelectedItem();
            String description = descriptionArea.getText();
            String imagePath = selectedImagePath[0]; // May be null

            if (selectedDefect != null && selectedResident != null) {
                try (PreparedStatement stmt = connection.prepareStatement(
                        "INSERT INTO registrations (defect_name, room_id, user_id, date, description, image_url) " +
                                "VALUES (?, ?, ?, ?, ?, ?)")) {

                    stmt.setString(1, selectedDefect);
                    stmt.setInt(2, selectedRoom.getId());
                    stmt.setInt(3, selectedResident.getUserId());
                    stmt.setDate(4, new java.sql.Date(System.currentTimeMillis()));
                    stmt.setString(5, description.isEmpty() ? null : description);
                    stmt.setString(6, imagePath); // You could process or rename the image before storing

                    stmt.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Defect added successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                    dialog.dispose();
                    updateDefectTable();

                } catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Error adding defect", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(dialog, "Please select a defect and a resident.");
            }
        });

        formPanel.add(new JLabel("Select Defect:"));
        formPanel.add(defectComboBox);
        formPanel.add(new JLabel("Description:"));
        formPanel.add(new JScrollPane(descriptionArea));
        formPanel.add(uploadImageButton);
        formPanel.add(selectedImageLabel);
        formPanel.add(submitButton);

        dialog.add(formPanel);
        dialog.setVisible(true);
    }

    private void updateDefectTable() {
        Room selectedRoom = (Room) roomComboBox.getSelectedItem();
        ResidentEntry selectedResident = (ResidentEntry) residentComboBox.getSelectedItem();
        String selectedCategory = (String) categoryFilterComboBox.getSelectedItem();

        if (selectedRoom == null || selectedResident == null) {
            return; // Can't load defects if room or resident not selected
        }

        String query = "SELECT r.date, r.defect_name, d.worker_func, r.completed " +
                "FROM registrations r " +
                "JOIN defects d ON r.defect_name = d.defect_name " +
                "WHERE r.room_id = ? AND r.user_id = ?";

        if (selectedCategory != null && !"All Categories".equals(selectedCategory)) {
            query += " AND d.worker_func = ?";
        }

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, selectedRoom.getId());
            stmt.setInt(2, selectedResident.getUserId());
            if (selectedCategory != null && !"All Categories".equals(selectedCategory)) {
                stmt.setString(3, selectedCategory);
            }

            ResultSet rs = stmt.executeQuery();
            defectTableModel.setRowCount(0); // Clear table

            while (rs.next()) {
                Date date = rs.getDate("date");
                String defectName = rs.getString("defect_name");
                String category = rs.getString("worker_func");
                boolean completed = rs.getBoolean("completed");

                String status = completed ? "Completed" : "Reported";

                defectTableModel.addRow(new Object[]{date.toString(), defectName, category, status});
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading defects", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static class Room {
        private int id;
        private String name;
        private String segment;
        private int floor;

        public Room(int id, String name, String segment, int floor) {
            this.id = id;
            this.name = name;
            this.segment = segment;
            this.floor = floor;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static class ResidentEntry {
        private int userId;
        private String displayName;

        public ResidentEntry(int userId, String displayName) {
            this.userId = userId;
            this.displayName = displayName;
        }

        public int getUserId() {
            return userId;
        }

        @Override
        public String toString() {
            return displayName;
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