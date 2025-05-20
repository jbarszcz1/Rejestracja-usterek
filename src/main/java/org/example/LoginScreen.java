package org.example;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.Connection;

public class LoginScreen extends JFrame {
    private JTextField emailField;
    private JPasswordField passwordField;
    private JLabel statusLabel;

    public LoginScreen(Connection conn, Runnable onLoginSuccess) {
        setTitle("Logowanie");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(300, 180);
        setLayout(new GridLayout(4, 2, 5, 5));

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

            // Użycie Accounts.match zamiast Resident.match
            if (Account.match(conn, email, password)) {
                dispose(); // zamknij okno logowania
                onLoginSuccess.run(); // otwórz AppWindow
            } else {
                statusLabel.setText("❌ Błędny email lub hasło");
            }
        });
        add(loginButton);

        statusLabel = new JLabel("");
        statusLabel.setForeground(Color.RED);
        add(statusLabel);

        setLocationRelativeTo(null); // wyśrodkuj
        setVisible(true);
    }
}
