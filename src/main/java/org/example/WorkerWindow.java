package org.example;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class WorkerWindow extends JFrame {
    private final Connection connection;
    private final int workerId;
    private DefaultTableModel tableModel;
    private JTable table;
    private final JPanel contentPanel;

    public WorkerWindow(Connection connection, int workerId) {
        this.connection = connection;
        this.workerId = workerId;

        setTitle("Panel Pracownika");
        setSize(900, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel menuPanel = new JPanel();
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        JButton defectsButton = new JButton("Usterki");
        JButton historyButton = new JButton("Historia");
        JButton accountButton = new JButton("Moje konto");

        menuPanel.add(defectsButton);
        menuPanel.add(Box.createVerticalStrut(10));
        menuPanel.add(historyButton);
        menuPanel.add(Box.createVerticalGlue());
        menuPanel.add(accountButton);

        contentPanel = new JPanel(new BorderLayout());
        add(contentPanel, BorderLayout.CENTER);
        add(menuPanel, BorderLayout.WEST);

        defectsButton.addActionListener(e -> showDefectsView());
        historyButton.addActionListener(e -> showHistoryView());
        accountButton.addActionListener(e -> showAccountView());

        showDefectsView();

        setVisible(true);
    }

    private void showDefectsView() {
        contentPanel.removeAll();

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

        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (col == 2 && row != -1) {
                    String fullDescription = (String) tableModel.getValueAt(row, col);
                    JOptionPane.showMessageDialog(
                            WorkerWindow.this,
                            fullDescription,
                            "Pełen opis usterki",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                }
            }
        });

        JButton completeButton = new JButton("Oznacz jako zakończone");
        completeButton.addActionListener(this::handleMarkCompleted);
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.add(completeButton);

        contentPanel.add(scrollPane, BorderLayout.CENTER);
        contentPanel.add(bottomPanel, BorderLayout.SOUTH);
        loadRegistrations(false);
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private void showHistoryView() {
        contentPanel.removeAll();

        DefaultTableModel historyModel = new DefaultTableModel(new Object[]{
                "Data", "Usterka", "Opis", "Pokój", "Zgłaszający"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable historyTable = new JTable(historyModel);
        JScrollPane scrollPane = new JScrollPane(historyTable);
        contentPanel.add(scrollPane, BorderLayout.CENTER);

        String sql = "SELECT r.date, r.defect_name, r.description, rm.room_name, res.first_name, res.name " +
                "FROM registrations r " +
                "JOIN rooms rm ON r.room_id = rm.room_id " +
                "JOIN residents res ON r.user_id = res.user_id " +
                "WHERE r.worker_id = ? AND r.completed = TRUE";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, workerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String date = rs.getDate("date").toString();
                String defect = rs.getString("defect_name");
                String desc = rs.getString("description");
                String room = rs.getString("room_name");
                String resident = rs.getString("first_name") + " " + rs.getString("name");

                historyModel.addRow(new Object[]{date, defect, desc, room, resident});
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas ładowania historii: " + e.getMessage());
        }

        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private void showAccountView() {
        contentPanel.removeAll();

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        String sql = "SELECT first_name, name, email, worker_func FROM workers WHERE worker_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, workerId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                panel.add(new JLabel("Imię: " + rs.getString("first_name")));
                panel.add(new JLabel("Nazwisko: " + rs.getString("name")));
                panel.add(new JLabel("Email: " + rs.getString("email")));
                panel.add(new JLabel("Specjalizacja: " + rs.getString("worker_func")));
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas ładowania konta: " + e.getMessage());
        }

        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        contentPanel.add(panel, BorderLayout.NORTH);
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private void loadRegistrations(boolean completedOnly) {
        tableModel.setRowCount(0);

        String sql = "SELECT r.registration_id, r.date, r.defect_name, r.description, rm.room_name, res.first_name, res.name, r.completed " +
                "FROM registrations r " +
                "JOIN rooms rm ON r.room_id = rm.room_id " +
                "JOIN residents res ON r.user_id = res.user_id " +
                "WHERE r.worker_id = ?" + (completedOnly ? " AND r.completed = TRUE" : " AND r.completed = FALSE");

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, workerId);
            ResultSet rs = ps.executeQuery();
            boolean hasResults = false;
            while (rs.next()) {
                hasResults = true;
                String date = rs.getDate("date").toString();
                String defect = rs.getString("defect_name");
                String desc = rs.getString("description");
                String room = rs.getString("room_name");
                String resident = rs.getString("first_name") + " " + rs.getString("name");
                boolean completed = rs.getBoolean("completed");
                String status = completed ? "Zakończone" : "W toku";

                tableModel.addRow(new Object[]{date, defect, desc, room, resident, status});
            }
            if (!hasResults && !completedOnly) {
                contentPanel.removeAll();
                JLabel label = new JLabel("Praca ukończona. Brak usterek do naprawy.");
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setFont(new Font("Arial", Font.BOLD, 18));
                contentPanel.add(label, BorderLayout.CENTER);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas ładowania zgłoszeń: " + e.getMessage());
        }

        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private void handleMarkCompleted(ActionEvent e) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Wybierz zgłoszenie do oznaczenia.");
            return;
        }

        String date = (String) tableModel.getValueAt(selectedRow, 0);
        String defect = (String) tableModel.getValueAt(selectedRow, 1);
        String room = (String) tableModel.getValueAt(selectedRow, 3);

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
                    showDefectsView();
                }
            } else {
                JOptionPane.showMessageDialog(this, "Nie udało się znaleźć zgłoszenia w bazie.");
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Błąd przy aktualizacji zgłoszenia: " + ex.getMessage());
        }
    }
}
