package org.example;

import java.sql.*;
import javax.swing.SwingUtilities;
import javax.xml.crypto.Data;

public class Main {
    public static void main(String[] args) {
        Connection connection = DatabaseManager.getConnection();

        if (connection != null) {

//            DatabaseManager.clearTables(connection);
            if (DatabaseManager.checkIfBaseEmpty(connection)) {
                DatabaseManager.createTables(connection);
                DataSeeder.seed(connection);
            }
            SwingUtilities.invokeLater(() -> {
                Runnable onLoginSuccess = () -> {
                    AppWindow window = new AppWindow(connection);
                    window.addWindowListener(new java.awt.event.WindowAdapter() {
                        @Override
                        public void windowClosing(java.awt.event.WindowEvent e) {
                            DatabaseManager.closeConnection(connection);
                            System.exit(0);
                        }
                    });
                };

                new LoginScreen(connection, onLoginSuccess);
            });
        } else {
            System.err.println("Failed to connect to database!");
        }
    }
}
