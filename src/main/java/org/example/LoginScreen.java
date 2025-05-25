package org.example;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.Connection;

public class LoginScreen extends JFrame {
    private JTextField emailField;
    private JPasswordField passwordField;
    private JLabel statusLabel;

    public LoginScreen(Connection conn) {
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

            Account.UserType userType = Account.getUserTypeIfMatch(conn, email, password);

            if (userType != null) {
                dispose(); // close login screen

                switch (userType) {
                    case ADMIN -> new AdminWindow(conn);
                    case RESIDENT -> new AppWindow(conn);
                    case WORKER -> {
                        int workerId = Worker.fetchIdByEmail(conn, email);
                        new WorkerWindow(conn, workerId);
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

}
