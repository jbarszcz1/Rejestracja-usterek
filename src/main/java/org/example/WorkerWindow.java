package org.example;
import javax.swing.*;
import java.sql.Connection;

public class WorkerWindow extends JFrame {
    public WorkerWindow(Connection conn) {
        setTitle("Worker Panel");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        // add components for worker
        setVisible(true);
    }
}