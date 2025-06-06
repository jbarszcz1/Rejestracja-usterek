package org.example.Windows;

import org.example.Models.Account;
import org.example.DAO.AccountDAO;
import org.example.Models.Worker;
import org.example.Windows.AdminWindow.AdminWindow;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.Connection;
import java.sql.SQLException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;


public class LoginScreen extends JFrame {
    private JTextField emailField;
    private JPasswordField passwordField;
    private JLabel statusLabel;
    private Connection connection;
    private AccountDAO accountDAO;




    public LoginScreen(Connection conn) {
        this.connection = conn;
        this.accountDAO = new AccountDAO(conn);
        setTitle("Logowanie");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setResizable(false); // Zablokuj zmianę rozmiaru okna

        // Tło
        ImageIcon originalIcon = new ImageIcon("tlo.png");
        Image scaledImage = originalIcon.getImage().getScaledInstance(800, 600, Image.SCALE_SMOOTH);
        JLabel backgroundLabel = new JLabel(new ImageIcon(scaledImage));
        backgroundLabel.setLayout(null); // Wyłącz menedżer układu

        // Ręczne pozycjonowanie komponentów
        JLabel logLabel = new JLabel("Logowanie");
        logLabel.setBounds(500, 100, 200, 40);
        logLabel.setForeground(Color.BLACK);
        logLabel.setFont(new Font("Georgia", Font.PLAIN, 35));

        JLabel emailLabel = new JLabel("Email:");
        emailLabel.setBounds(450, 180, 100, 25); // x, y, width, height
        emailLabel.setForeground(Color.BLACK);
        emailLabel.setFont(new Font("Georgia", Font.PLAIN, 25));

        emailField = new JTextField();
        emailField.setBounds(540, 180, 180, 30);

        JLabel passwordLabel = new JLabel("Hasło:");
        passwordLabel.setBounds(450, 230, 100, 25);
        passwordLabel.setForeground(Color.BLACK);
        passwordLabel.setFont(new Font("Georgia", Font.PLAIN, 25));

        passwordField = new JPasswordField();
        passwordField.setBounds(540, 230, 180, 30);

        JButton loginButton = new JButton("Zaloguj");
        loginButton.setBounds(465, 350, 250, 35);
        loginButton.setForeground(Color.BLACK);
        loginButton.setFont(new Font("Georgia", Font.PLAIN, 25));

        // Przezroczystość i brak niebieskiego tła
        loginButton.setContentAreaFilled(false);
        loginButton.setOpaque(false);
        //loginButton.setBorderPainted(false); // opcjonalnie: bez ramki

        loginButton.addActionListener((ActionEvent e) -> performLogin());

        // Add Enter key support for login
        passwordField.addActionListener((ActionEvent e) -> performLogin());

        statusLabel = new JLabel("");
        statusLabel.setBounds(450, 400, 250, 20);
        statusLabel.setForeground(Color.RED);

        // Dodawanie komponentów do tła
        backgroundLabel.add(emailLabel);
        backgroundLabel.add(emailField);
        backgroundLabel.add(passwordLabel);
        backgroundLabel.add(passwordField);
        backgroundLabel.add(loginButton);
        backgroundLabel.add(statusLabel);
        backgroundLabel.add(logLabel);

        setContentPane(backgroundLabel);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void performLogin() {
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());

        // Basic validation
        if (email.isEmpty() || password.isEmpty()) {
            statusLabel.setText("❌ Proszę wypełnić wszystkie pola");
            return;
        }

        else if(email.length() == 1 && !email.equals("r") && !email.equals("w") && !email.equals("a") ||
                email.length()>1 && !email.split("@")[1].equals("pw.edu.pl")
                        && !email.equals("marek.zielony@kapiekapie.com") && !email.equals("anna.kowalska@zwarcie.com")
                        && !email.equals("piotr.nowak@drzazga.com") ) {
            statusLabel.setText("Nieprawidłowy format email!");
            return;
        }

        Account.UserType userType = getUserTypeIfMatch(email, password);

        if (userType != null) {
            dispose();

            switch (userType) {
                case ADMIN -> {
                    AdminWindow adminWindow= new AdminWindow(connection);
                    adminWindow.setVisible(true);
                }
                case RESIDENT -> new AppWindow(connection, email); // Pass email to AppWindow
                case WORKER -> {
                    int workerId = Worker.fetchIdByEmail(connection, email);
                    new WorkerWindow(connection, workerId);
                }
            }
        } else {
            statusLabel.setText("❌ Błędny email lub hasło");
        }
    }

    private Account.UserType getUserTypeIfMatch(String email, String password) {

        try {
            Account account = accountDAO.getAccountByEmail(email);


            if (account != null) {
                String storedPassword = account.getPassword();
                String userTypeStr = account.getUserType().name();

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

            accountDAO.updatePassword(email, hashedPassword);


        } catch (SQLException e) {
            e.printStackTrace();
            // Don't show error to user, just log it - login still succeeded
        }
    }
}