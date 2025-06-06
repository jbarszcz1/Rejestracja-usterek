package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.WorkerDAO;
import org.example.Models.Worker;

import javax.swing.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class WorkerPanel extends AbstractPanel<Worker> {

    private final WorkerDAO workerDAO;

    public WorkerPanel(Connection connection) {
        super(new String[]{"Email", "Imię", "Nazwisko", "Specjalizacja"});
        this.workerDAO = new WorkerDAO(connection);

        setupActions();
        refreshData();
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> showWorkerForm(null));

        deleteButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz pracownika do usunięcia.");
                return;
            }
            String email = (String) model.getValueAt(selectedRow, 0);
            int confirm = JOptionPane.showConfirmDialog(this, "Czy na pewno chcesz usunąć pracownika o emailu: " + email + "?", "Potwierdź", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    workerDAO.deleteByEmail(email);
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
                    Worker selected = new Worker(
                            (String) model.getValueAt(row, 0),
                            (String) model.getValueAt(row, 1),
                            (String) model.getValueAt(row, 2),
                            (String) model.getValueAt(row, 3)
                    );
                    showWorkerForm(selected);
                }
            }
        });
    }

    private void showWorkerForm(Worker existing) {
        JTextField emailField = new JTextField();
        JTextField firstNameField = new JTextField();
        JTextField lastNameField = new JTextField();
        JTextField specializationField = new JTextField();

        if (existing != null) {
            emailField.setText(existing.getEmail());
            firstNameField.setText(existing.getFirstName());
            lastNameField.setText(existing.getLastName());
            specializationField.setText(existing.getFuncName());
            emailField.setEditable(false);
        }

        JPanel panel = createStyledForm(
                new String[]{"Email", "Imię", "Nazwisko", "Specjalizacja"},
                new JComponent[]{emailField, firstNameField, lastNameField, specializationField}
        );

        int result = JOptionPane.showConfirmDialog(this, panel,
                existing == null ? "Dodaj pracownika" : "Edytuj pracownika",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            Worker worker = new Worker(
                    emailField.getText().trim(),
                    firstNameField.getText().trim(),
                    lastNameField.getText().trim(),
                    specializationField.getText().trim()
            );

            try {
                if (existing == null) {
                    if (workerDAO.existsByEmail(worker.getEmail())) {
                        JOptionPane.showMessageDialog(this, "Email już istnieje.");
                        return;
                    }
                    workerDAO.insert(worker);
                } else {
                    workerDAO.update(worker);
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
            List<Worker> workers = workerDAO.getAllWorkers();
            for (Worker w : workers) {
                model.addRow(new Object[]{
                        w.getEmail(),
                        w.getFirstName(),
                        w.getLastName(),
                        w.getFuncName()
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd wczytywania pracowników: " + e.getMessage());
        }
    }
}
