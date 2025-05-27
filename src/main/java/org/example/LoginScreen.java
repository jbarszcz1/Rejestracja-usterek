package org.example;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class LoginScreen extends JFrame {
    private JTextField emailField;
    private JPasswordField passwordField;
    private JLabel statusLabel;
    private Connection connection;

    public LoginScreen(Connection conn) {
        this.connection = conn;
        setTitle("Logowanie");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        ImageIcon originalIcon = new ImageIcon("tlo.png");
        Image scaledImage = originalIcon.getImage().getScaledInstance(800, 600, Image.SCALE_SMOOTH);
        ImageIcon backgroundIcon = new ImageIcon(scaledImage);

        JLabel backgroundLabel = new JLabel(backgroundIcon);
        backgroundLabel.setLayout(new GridLayout(4, 2, 5, 5));
        setContentPane(backgroundLabel); // <- ustawiamy jako tło

        add(new JLabel("Email:"));
        emailField = new JTextField();
        add(emailField);

        add(new JLabel("Hasło:"));
        passwordField = new JPasswordField();
        add(passwordField);

        JButton loginButton = new JButton("Zaloguj");
        loginButton.addActionListener((ActionEvent e) -> {
            String email = emailField.getText();
            String password = new String(passwordField.getPassword());

            Account.UserType userType = getUserTypeIfMatch(email, password);

            if (userType != null) {
                dispose(); // close login screen

                switch (userType) {
                    case ADMIN -> new AdminWindow(connection);
                    case RESIDENT -> new AppWindow(connection);
                    case WORKER -> {
                        int workerId = Worker.fetchIdByEmail(connection, email);
                        new WorkerWindow(connection, workerId);
                    }
                }

            } else {
                statusLabel.setText("❌ Błędny email lub hasło");
            }
        });
        add(loginButton);

        statusLabel = new JLabel("");
        statusLabel.setForeground(Color.RED);
        add(statusLabel);

        setLocationRelativeTo(null);
        setVisible(true);
    }

    private Account.UserType getUserTypeIfMatch(String email, String password) {
        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT password, user_type FROM accounts WHERE email = ?")) {

            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String storedPassword = rs.getString("password");
                String userTypeStr = rs.getString("user_type");

                // Verify password using the new hashing system
                if (verifyPassword(password, storedPassword)) {
                    // If password was in old format (plain text), update it to hashed format
                    if (!storedPassword.contains(":")) {
                        updatePasswordToHashed(email, password);
                    }

                    // Return the user type
                    return Account.UserType.valueOf(userTypeStr.toUpperCase());
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Błąd bazy danych: " + e.getMessage(),
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }

        return null;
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

    private void updatePasswordToHashed(String email, String plainTextPassword) {
        try {
            String hashedPassword = hashPassword(plainTextPassword);

            try (PreparedStatement updateStmt = connection.prepareStatement(
                    "UPDATE accounts SET password = ? WHERE email = ?")) {

                updateStmt.setString(1, hashedPassword);
                updateStmt.setString(2, email);
                updateStmt.executeUpdate();

            }
        } catch (SQLException e) {
            e.printStackTrace();
            // Don't show error to user, just log it - login still succeeded
        }
    }
}