package org.example;

import java.sql.*;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        Connection connection = DatabaseManager.getConnection();

        if (connection != null) {
            DatabaseManager.createTables(connection);
            // DataSeeder.seed(connection); // Enable if needed

            SwingUtilities.invokeLater(() -> {
                AppWindow window = new AppWindow(connection);
                window.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowClosing(java.awt.event.WindowEvent e) {
                        DatabaseManager.closeConnection(connection);
                        System.exit(0);
                    }
                });
            });
        } else {
            System.err.println("Failed to connect to database!");
        }
    }
}