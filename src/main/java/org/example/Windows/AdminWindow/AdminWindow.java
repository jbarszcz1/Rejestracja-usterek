package org.example.Windows.AdminWindow;

import org.example.Windows.AdminWindow.Panels.*;
import java.awt.*;
import javax.swing.*;
import java.sql.Connection;

public class AdminWindow extends JFrame {
    private final Connection connection;

    public AdminWindow(Connection connection) {
        this.connection = connection;

        setTitle("Panel administratora");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1400, 700);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 20));


        // Dodaj zakładki z panelami
        tabbedPane.addTab("Mieszkańcy", new ResidentPanel(connection));
        tabbedPane.addTab("Pracownicy", new WorkerPanel(connection));
        tabbedPane.addTab("Funkcje Pracowników", new WorkerFunctionPanel(connection));
        tabbedPane.addTab("Pokoje", new RoomPanel(connection));
        tabbedPane.addTab("Kategorie usterek", new DefectPanel(connection));
        tabbedPane.addTab("Zgłoszenia", new RegistrationPanel(connection));

        add(tabbedPane, BorderLayout.CENTER);
    }


    public void showWindow() {
        setVisible(true);
    }
}
