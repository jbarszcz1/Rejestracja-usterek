package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.ResidentDAO;
import org.example.Models.Resident;

import javax.swing.*;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class ResidentPanel extends AbstractPanel<Resident> {

    private final ResidentDAO residentDAO;
    private final Connection connection;

    public ResidentPanel(Connection connection) {
        super(new String[]{"Email", "Imi\u0119", "Nazwisko", "Pok\u00f3j"});
        this.connection = connection;
        this.residentDAO = new ResidentDAO(connection);

        setupActions();
        refreshData();
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> showResidentForm(null));

        deleteButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz mieszkańca do usunięcia.");
                return;
            }
            String email = (String) model.getValueAt(selectedRow, 0);
            int confirm = JOptionPane.showConfirmDialog(this, "Czy na pewno chcesz usunąć mieszkańca o emailu: " + email + "?", "Potwierdź", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    residentDAO.deleteByEmail(email);
                    refreshData();
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Błąd usuwania: " + ex.getMessage());
                }
            }
        });

        refreshButton.addActionListener(e -> refreshData());

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2 && table.getSelectedRow() != -1) {
                    int row = table.getSelectedRow();
                    Resident selected = new Resident(
                            (String) model.getValueAt(row, 0),
                            (String) model.getValueAt(row, 1),
                            (String) model.getValueAt(row, 2),
                            (Integer) model.getValueAt(row, 3)
                    );
                    showResidentForm(selected);
                }
            }
        });
    }

    private void showResidentForm(Resident existing) {
        JTextField emailField = new JTextField();
        JTextField firstNameField = new JTextField();
        JTextField lastNameField = new JTextField();
        JTextField roomIdField = new JTextField();

        if (existing != null) {
            emailField.setText(existing.getEmail());
            firstNameField.setText(existing.getFirstName());
            lastNameField.setText(existing.getLastName());
            roomIdField.setText(existing.getRoomId() != null ? existing.getRoomId().toString() : "");
            emailField.setEditable(false);
        }

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; panel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1; panel.add(emailField, gbc);
        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("Imię:"), gbc);
        gbc.gridx = 1; panel.add(firstNameField, gbc);
        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("Nazwisko:"), gbc);
        gbc.gridx = 1; panel.add(lastNameField, gbc);
        gbc.gridx = 0; gbc.gridy++; panel.add(new JLabel("ID pokoju:"), gbc);
        gbc.gridx = 1; panel.add(roomIdField, gbc);

        int result = JOptionPane.showConfirmDialog(this, panel,
                existing == null ? "Dodaj mieszkańca" : "Edytuj mieszkańca",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String email = emailField.getText().trim();
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            Integer roomId = roomIdField.getText().isEmpty() ? null : Integer.parseInt(roomIdField.getText().trim());

            Resident resident = new Resident(email, firstName, lastName, roomId);

            try {
                if (existing == null) {
                    if (residentDAO.existsByEmail(email)) {
                        JOptionPane.showMessageDialog(this, "Email już istnieje.");
                        return;
                    }
                    residentDAO.insert(resident);
                } else {
                    residentDAO.update(resident);
                }
                refreshData();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Błąd zapisu: " + ex.getMessage());
            }
        }
    }

    @Override
    protected void refreshData() {
        model.setRowCount(0);
        try {
            List<Resident> residents = residentDAO.getAllResidents();
            for (Resident r : residents) {
                model.addRow(new Object[]{
                        r.getEmail(),
                        r.getFirstName(),
                        r.getLastName(),
                        r.getRoomId()
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd wczytywania mieszkańców: " + e.getMessage());
        }
    }
}
