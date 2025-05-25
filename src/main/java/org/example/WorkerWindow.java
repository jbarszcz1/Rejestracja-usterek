package org.example;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class WorkerWindow extends JFrame {
    private final Connection connection;
    private final int workerId;
    private final DefaultTableModel tableModel;
    private final JTable table;

    public WorkerWindow(Connection connection, int workerId) {
        this.connection = connection;
        this.workerId = workerId;

        setTitle("Panel Pracownika");
        setSize(800, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        tableModel = new DefaultTableModel(new Object[]{
                "Data", "Usterka", "Opis", "Pokój", "Zgłaszający", "Status"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(table);

        JButton completeButton = new JButton("Oznacz jako zakończone");
        completeButton.addActionListener(this::handleMarkCompleted);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.add(completeButton);

        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        loadRegistrations();
        setVisible(true);
    }

    private void loadRegistrations() {
        tableModel.setRowCount(0);

        String sql = "SELECT r.registration_id, r.date, r.defect_name, r.description, rm.room_name, res.first_name, res.name, r.completed " +
                "FROM registrations r " +
                "JOIN rooms rm ON r.room_id = rm.room_id " +
                "JOIN residents res ON r.user_id = res.user_id " +
                "WHERE r.worker_id = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, workerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int id = rs.getInt("registration_id"); // zapamiętamy ID do późniejszego użycia
                String date = rs.getDate("date").toString();
                String defect = rs.getString("defect_name");
                String desc = rs.getString("description");
                String room = rs.getString("room_name");
                String resident = rs.getString("first_name") + " " + rs.getString("name");
                boolean completed = rs.getBoolean("completed");
                String status = completed ? "Zakończone" : "W toku";

                // ID trzymamy jako ukryty obiekt w wierszu, nie dodajemy do widocznej tabeli
                tableModel.addRow(new Object[]{date, defect, desc, room, resident, status});
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas ładowania zgłoszeń: " + e.getMessage());
        }
    }

    private void handleMarkCompleted(ActionEvent e) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Wybierz zgłoszenie do oznaczenia.");
            return;
        }

        // ID musimy ponownie odczytać z bazy na podstawie pozostałych kolumn
        String date = (String) tableModel.getValueAt(selectedRow, 0);
        String defect = (String) tableModel.getValueAt(selectedRow, 1);
        String room = (String) tableModel.getValueAt(selectedRow, 3);

        // zapytanie do znalezienia odpowiedniego registration_id
        String findIdSql = "SELECT registration_id FROM registrations r " +
                "JOIN rooms rm ON r.room_id = rm.room_id " +
                "WHERE r.worker_id = ? AND r.defect_name = ? AND r.date = ? AND rm.room_name = ? LIMIT 1";

        try (PreparedStatement findStmt = connection.prepareStatement(findIdSql)) {
            findStmt.setInt(1, workerId);
            findStmt.setString(2, defect);
            findStmt.setDate(3, java.sql.Date.valueOf(date));
            findStmt.setString(4, room);

            ResultSet rs = findStmt.executeQuery();
            if (rs.next()) {
                int registrationId = rs.getInt("registration_id");

                String updateSql = "UPDATE registrations SET completed = TRUE WHERE registration_id = ?";
                try (PreparedStatement ps = connection.prepareStatement(updateSql)) {
                    ps.setInt(1, registrationId);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Zgłoszenie oznaczone jako zakończone.");
                    loadRegistrations();
                }
            } else {
                JOptionPane.showMessageDialog(this, "Nie udało się znaleźć zgłoszenia w bazie.");
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Błąd przy aktualizacji zgłoszenia: " + ex.getMessage());
        }
    }
}