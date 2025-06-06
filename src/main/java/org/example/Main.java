package org.example;

import org.example.Windows.LoginScreen;

import java.sql.Connection;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        Connection connection = DatabaseManager.getConnection();

        if (connection != null) {
            if (DatabaseManager.checkIfBaseEmpty(connection)) {
                DatabaseManager.createTables(connection);
                DataSeeder.seed(connection);
            }

            SwingUtilities.invokeLater(() -> {
                new LoginScreen(connection);
            });
        } else {
            System.err.println("Failed to connect to database!");
        }
    }
}
