package org.example;
import javax.swing.*;
import java.sql.Connection;

public class AdminWindow extends JFrame {
    public AdminWindow(Connection conn) {
        setTitle("Admin Panel");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        // add components for admin
        setVisible(true);
    }
}