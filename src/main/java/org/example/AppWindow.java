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

    private JComboBox<Room> roomComboBox;
    private JComboBox<String> categoryFilterComboBox;
    private JTable defectTable;
    private DefaultTableModel defectTableModel;
    private JLabel welcomeLabel;
    private JLabel roomInfoLabel;
    private JLabel floorInfoLabel;

    private Connection connection;
    private String residentEmail;
    private ResidentInfo currentResident;

    public AppWindow(Connection connection) {
        this(connection, null);
    }

    public AppWindow(Connection connection, String residentEmail) {
        this.connection = connection;
        this.residentEmail = residentEmail;

        // Load current resident information
        loadCurrentResidentInfo();

        setTitle("Room Defects Manager - Resident Portal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);

        // Create welcome panel
        JPanel welcomePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        welcomeLabel = new JLabel();
        roomInfoLabel = new JLabel();
        floorInfoLabel = new JLabel();

        welcomePanel.add(welcomeLabel);
        welcomePanel.add(Box.createHorizontalStrut(20));
        welcomePanel.add(roomInfoLabel);
        welcomePanel.add(Box.createHorizontalStrut(20));
        welcomePanel.add(floorInfoLabel);

        // Create control panel
        JPanel controlPanel = new JPanel(new FlowLayout());
        roomComboBox = new JComboBox<>();
        categoryFilterComboBox = new JComboBox<>(new String[]{"Wszystkie usterki"});
        JButton refreshButton = new JButton("Odśwież");
        JButton addDefectButton = new JButton("Dodaj nową usterkę");
        JButton changePasswordButton = new JButton("Zmień hasło");

        controlPanel.add(new JLabel("Wybierz miejsce usterki:"));
        controlPanel.add(roomComboBox);
        controlPanel.add(new JLabel("Filtrowane według:"));
        controlPanel.add(categoryFilterComboBox);
        controlPanel.add(refreshButton);
        controlPanel.add(addDefectButton);
        controlPanel.add(changePasswordButton);

        // Create top panel combining welcome and controls
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(welcomePanel, BorderLayout.NORTH);
        topPanel.add(controlPanel, BorderLayout.CENTER);

        defectTableModel = new DefaultTableModel(new String[]{"Data", "Nazwa usterki", "Kategoria", "Status", "Miejsce"}, 0) {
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

        // Add action listeners
        changePasswordButton.addActionListener(e -> openChangePasswordDialog());
        refreshButton.addActionListener(e -> updateDefectTable());
        roomComboBox.addActionListener(e -> updateDefectTable());
        categoryFilterComboBox.addActionListener(e -> updateDefectTable());
        addDefectButton.addActionListener(e -> openAddDefectDialog());

        // Initialize data
        updateWelcomeInfo();
        loadAvailableRoomsForResident();
        loadCategories();
        updateDefectTable();

        setVisible(true);

        defectTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int selectedRow = defectTable.getSelectedRow();
                    if (selectedRow != -1) {
                        String defectName = (String) defectTable.getValueAt(selectedRow, 1);
                        String location = (String) defectTable.getValueAt(selectedRow, 4);
                        showDefectDetails(defectName, location);
                    }
                }
            }
        });
    }

    private void loadCurrentResidentInfo() {
        if (residentEmail == null) return;

        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT r.user_id, r.first_name, r.name, r.room_id, rm.room_name, rm.segment_name, rm.floor_number " +
                        "FROM residents r " +
                        "JOIN rooms rm ON r.room_id = rm.room_id " +
                        "WHERE r.email = ?")) {

            stmt.setString(1, residentEmail);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                currentResident = new ResidentInfo(
                        rs.getInt("user_id"),
                        rs.getString("first_name"),
                        rs.getString("name"),
                        rs.getInt("room_id"),
                        rs.getString("room_name"),
                        rs.getString("segment_name"),
                        rs.getInt("floor_number")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading resident information: " + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateWelcomeInfo() {
        if (currentResident != null) {
            welcomeLabel.setText("Witaj " + currentResident.firstName + " " + currentResident.lastName + "!");
            roomInfoLabel.setText("Twój pokój: " + currentResident.roomName);
            floorInfoLabel.setText("Twoje piętro: " + currentResident.floorNumber);
        }
    }

    private void loadAvailableRoomsForResident() {
        if (currentResident == null) return;

        roomComboBox.removeAllItems();

        // Add resident's own room
        roomComboBox.addItem(new Room(currentResident.roomId, currentResident.roomName,
                currentResident.segmentName, currentResident.floorNumber, "Twój pokój"));


        // Add kitchen on the same floor
        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT room_id, room_name, segment_name, floor_number FROM rooms " +
                        "WHERE floor_number = ? AND room_name ILIKE '%Kuchnia%'")) {

            stmt.setInt(1, currentResident.floorNumber);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                roomComboBox.addItem(new Room(rs.getInt("room_id"), rs.getString("room_name"),
                        rs.getString("segment_name"), rs.getInt("floor_number"), "Twoje piętro"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void openChangePasswordDialog() {
        JDialog dialog = new JDialog(this, "Zmień hasło", true);
        dialog.setSize(400, 300);
        dialog.setLayout(new BorderLayout());
        dialog.setLocationRelativeTo(this);

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;

        JTextField emailField = new JTextField(20);
        emailField.setText(residentEmail != null ? residentEmail : "");
        emailField.setEnabled(false); // Pre-fill and disable for resident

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
        formPanel.add(new JLabel("Aktualne hasło:"), gbc);
        gbc.gridx = 1;
        formPanel.add(currentPasswordField, gbc);

        // New password field
        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Nowe hasło:"), gbc);
        gbc.gridx = 1;
        formPanel.add(newPasswordField, gbc);

        // Confirm password field
        gbc.gridx = 0; gbc.gridy = 3;
        formPanel.add(new JLabel("Powtórz nowe hasło:"), gbc);
        gbc.gridx = 1;
        formPanel.add(confirmPasswordField, gbc);

        // Buttons panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton changeButton = new JButton("Zmień hasło");
        JButton cancelButton = new JButton("Anuluj");

        changeButton.addActionListener(e -> {
            String email = emailField.getText().trim();
            String currentPassword = new String(currentPasswordField.getPassword());
            String newPassword = new String(newPasswordField.getPassword());
            String confirmPassword = new String(confirmPasswordField.getPassword());

            // Validation
            if (email.isEmpty() || currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Proszę wypełnić wszystkie pola.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                JOptionPane.showMessageDialog(dialog, "Nowe hasła nie są takie same.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (newPassword.length() < 6) {
                JOptionPane.showMessageDialog(dialog, "Nowe hasło musi składać się przynajmniej z 6 znaków.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Verify current password and update
            if (changePassword(email, currentPassword, newPassword)) {
                JOptionPane.showMessageDialog(dialog, "Hasło pomyślnie zmienione!", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog, "Nieprawidłowy email lub aktualne hasło", "Błąd", JOptionPane.ERROR_MESSAGE);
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

    private void showDefectDetails(String defectName, String location) {
        if (currentResident == null || defectName == null) {
            return;
        }

        // Find the room ID based on location
        Room selectedRoom = null;
        for (int i = 0; i < roomComboBox.getItemCount(); i++) {
            Room room = roomComboBox.getItemAt(i);
            if (room.toString().equals(location)) {
                selectedRoom = room;
                break;
            }
        }

        if (selectedRoom == null) return;

        try(PreparedStatement stmt = connection.prepareStatement(
                "SELECT r.date, r.description, r.image_url, res.first_name, res.name, room.room_name FROM registrations r " +
                        " JOIN residents res ON r.user_id = res.user_id" +
                        " JOIN rooms room ON room.room_id = r.room_id" +
                        " WHERE r.defect_name = ? AND r.room_id = ? AND r.user_id = ? ORDER BY r.date DESC LIMIT 1"))
        {

            stmt.setString(1, defectName);
            stmt.setInt(2, selectedRoom.getId());
            stmt.setInt(3, currentResident.userId);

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
                JLabel defectNameLabel = new JLabel("Nazwa usterki: " + defectName);
                contentPanel.add(defectNameLabel);
                contentPanel.add(Box.createVerticalStrut(5));

                // Creating date label and adding it to window
                JLabel dateLabel = new JLabel("Data zgłoszenia: " + date.toString());
                contentPanel.add(dateLabel);
                contentPanel.add(Box.createVerticalStrut(5));

                // Creating resident label and adding it to window
                JLabel residentLabel = new JLabel("Zgłaszający: " + firstName + " " + name);
                contentPanel.add(residentLabel);
                contentPanel.add(Box.createVerticalStrut(5));

                // Creating room label and adding it to window
                JLabel roomLabel = new JLabel("Miejsce: " + roomName);
                contentPanel.add(roomLabel);
                contentPanel.add(Box.createVerticalStrut(5));

                // Prevents cutting text in labels
                residentLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, residentLabel.getPreferredSize().height));
                roomLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, roomLabel.getPreferredSize().height));
                dateLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, dateLabel.getPreferredSize().height));
                defectNameLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, defectNameLabel.getPreferredSize().height));

                // Creating description text area
                JTextArea descriptionTextArea = new JTextArea(description != null ? description : "Brak opisu");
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
                        imageLabel.setText("Nie znaleziono zdjęcia");
                    }
                } else{
                    imageLabel.setText("Brak zdjęcia");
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
            JOptionPane.showMessageDialog(this, "Błąd: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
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
        if (currentResident == null) {
            JOptionPane.showMessageDialog(this, "Resident information not loaded.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Dodaj usterkę", true);
        dialog.setSize(400, 400);
        dialog.setLayout(new BoxLayout(dialog.getContentPane(), BoxLayout.Y_AXIS));
        dialog.setLocationRelativeTo(this);

        JPanel formPanel = new JPanel(new GridLayout(0, 1));
        JComboBox<Room> locationComboBox = new JComboBox<>();
        JComboBox<String> defectComboBox = new JComboBox<>();
        JTextArea descriptionArea = new JTextArea(4, 20);
        JButton uploadImageButton = new JButton("Wybierz zdjęcie");
        JLabel selectedImageLabel = new JLabel("Nie wybrano zdjęcia");
        final String[] selectedImagePath = {null};

        // Load available locations for this resident
        for (int i = 0; i < roomComboBox.getItemCount(); i++) {
            locationComboBox.addItem(roomComboBox.getItemAt(i));
        }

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
                selectedImageLabel.setText("Wybierz: " + fileChooser.getSelectedFile().getName());
            }
        });

        JButton submitButton = new JButton("Dodaj usterkę");

        submitButton.addActionListener(ev -> {
            Room selectedLocation = (Room) locationComboBox.getSelectedItem();
            String selectedDefect = (String) defectComboBox.getSelectedItem();
            String description = descriptionArea.getText();
            String imagePath = selectedImagePath[0]; // May be null

            if (selectedDefect != null && selectedLocation != null) {
                try (PreparedStatement stmt = connection.prepareStatement(
                        "INSERT INTO registrations (defect_name, room_id, user_id, date, description, image_url) " +
                                "VALUES (?, ?, ?, ?, ?, ?)")) {

                    stmt.setString(1, selectedDefect);
                    stmt.setInt(2, selectedLocation.getId());
                    stmt.setInt(3, currentResident.userId);
                    stmt.setDate(4, new java.sql.Date(System.currentTimeMillis()));
                    stmt.setString(5, description.isEmpty() ? null : description);
                    stmt.setString(6, imagePath);

                    stmt.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Pomyślnie zgłoszono usterkę!", "Success", JOptionPane.INFORMATION_MESSAGE);
                    dialog.dispose();
                    updateDefectTable();

                } catch (SQLException ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Błąd podczas zgłaszania usterki", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(dialog, "Proszę wybrać miejsce i nazwę usterki.");
            }
        });

        formPanel.add(new JLabel("Wybierz miejsce usterki:"));
        formPanel.add(locationComboBox);
        formPanel.add(new JLabel("Wybierz usterkę:"));
        formPanel.add(defectComboBox);
        formPanel.add(new JLabel("Opis:"));
        formPanel.add(new JScrollPane(descriptionArea));
        formPanel.add(uploadImageButton);
        formPanel.add(selectedImageLabel);
        formPanel.add(submitButton);

        dialog.add(formPanel);
        dialog.setVisible(true);
    }

    private void updateDefectTable() {
        if (currentResident == null) return;

        Room selectedRoom = (Room) roomComboBox.getSelectedItem();
        String selectedCategory = (String) categoryFilterComboBox.getSelectedItem();

        String query = "SELECT r.date, r.defect_name, d.worker_func, r.completed, rm.room_name " +
                "FROM registrations r " +
                "JOIN defects d ON r.defect_name = d.defect_name " +
                "JOIN rooms rm ON r.room_id = rm.room_id " +
                "WHERE r.user_id = ?";

        if (selectedRoom != null) {
            query += " AND r.room_id = ?";
        }

        if (selectedCategory != null && !"Wszystkie usterki".equals(selectedCategory)) {
            query += " AND d.worker_func = ?";
        }

        query += " ORDER BY r.date DESC";

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            int paramIndex = 1;
            stmt.setInt(paramIndex++, currentResident.userId);

            if (selectedRoom != null) {
                stmt.setInt(paramIndex++, selectedRoom.getId());
            }

            if (selectedCategory != null && !"Wszystkie usterki".equals(selectedCategory)) {
                stmt.setString(paramIndex, selectedCategory);
            }

            ResultSet rs = stmt.executeQuery();
            defectTableModel.setRowCount(0); // Clear table

            while (rs.next()) {
                Date date = rs.getDate("date");
                String defectName = rs.getString("defect_name");
                String category = rs.getString("worker_func");
                boolean completed = rs.getBoolean("completed");
                String roomName = rs.getString("room_name");

                String status = completed ? "Naprawione" : "Zgłoszone";

                defectTableModel.addRow(new Object[]{date.toString(), defectName, category, status, roomName});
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
        private String type; // "Your Room", "Segment Area", "Kitchen"

        public Room(int id, String name, String segment, int floor, String type) {
            this.id = id;
            this.name = name;
            this.segment = segment;
            this.floor = floor;
            this.type = type;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return name + " (" + type + ")";
        }
    }

    private static class ResidentInfo {
        private int userId;
        private String firstName;
        private String lastName;
        private int roomId;
        private String roomName;
        private String segmentName;
        private int floorNumber;

        public ResidentInfo(int userId, String firstName, String lastName, int roomId,
                            String roomName, String segmentName, int floorNumber) {
            this.userId = userId;
            this.firstName = firstName;
            this.lastName = lastName;
            this.roomId = roomId;
            this.roomName = roomName;
            this.segmentName = segmentName;
            this.floorNumber = floorNumber;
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