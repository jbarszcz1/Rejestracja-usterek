package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.DefectDAO;
import org.example.Models.Defect;

import javax.swing.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class DefectPanel extends AbstractPanel<Defect> {
    private final DefectDAO defectDAO;
    private final Connection connection;

    public DefectPanel(Connection connection) {
        super(new String[]{"Nazwa usterki", "Funkcja pracownika"});
        this.connection = connection;
        this.defectDAO = new DefectDAO(connection);
        setupActions();
        refreshData();
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> onAdd());
        deleteButton.addActionListener(e -> onDeleteAction());
        refreshButton.addActionListener(e -> refreshData());

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2 && table.getSelectedRow() != -1) {
                    Defect selectedDefect = getSelectedItem(table.getSelectedRow());
                    if (selectedDefect != null) showEditDialog(selectedDefect);
                }
            }
        });
    }

    private void onAdd() {
        Defect defect = showDefectForm(null);
        if (defect != null) {
            try {
                defectDAO.insert(defect);
                refreshData();
            } catch (SQLException e) {
                showError("Błąd dodawania usterki: " + e.getMessage());
            }
        }
    }

    private void onDeleteAction() {
        int selected = table.getSelectedRow();
        if (selected != -1) {
            Defect selectedDefect = getSelectedItem(selected);
            if (selectedDefect != null) {
                int confirm = JOptionPane.showConfirmDialog(this, "Czy na pewno usunąć usterkę?", "Potwierdzenie", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        defectDAO.deleteByName(selectedDefect.defectName());
                        refreshData();
                    } catch (SQLException e) {
                        showError("Błąd usuwania usterki: " + e.getMessage());
                    }
                }
            }
        }
    }

    private void showEditDialog(Defect existing) {
        Defect updatedDefect = showDefectForm(existing);
        if (updatedDefect != null) {
            try {
                defectDAO.deleteByName(existing.defectName());
                defectDAO.insert(updatedDefect);
                refreshData();
            } catch (SQLException e) {
                showError("Błąd edycji usterki: " + e.getMessage());
            }
        }
    }

    private Defect showDefectForm(Defect existing) {
        JTextField nameField = new JTextField(existing != null ? existing.defectName() : "", 20);
        JTextField funcField = new JTextField(existing != null ? existing.funcName() : "", 20);

        JPanel form = createStyledForm(
                new String[]{"Nazwa usterki", "Funkcja pracownika"},
                new JComponent[]{nameField, funcField}
        );

        int result = JOptionPane.showConfirmDialog(this, form, existing == null ? "Dodaj usterkę" : "Edytuj usterkę",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String name = nameField.getText().trim();
            String func = funcField.getText().trim();
            if (!name.isEmpty() && !func.isEmpty()) {
                return new Defect(name, func);
            } else {
                showError("Pola nie mogą być puste.");
            }
        }
        return null;
    }

    private Defect getSelectedItem(int rowIndex) {
        String name = (String) model.getValueAt(rowIndex, 0);
        String func = (String) model.getValueAt(rowIndex, 1);
        return new Defect(name, func);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Błąd", JOptionPane.ERROR_MESSAGE);
    }

    @Override
    protected void refreshData() {
        model.setRowCount(0);
        try {
            List<Defect> defects = defectDAO.getAllDefects();
            for (Defect d : defects) {
                model.addRow(new Object[]{
                        d.defectName(),
                        d.funcName()
                });
            }
        } catch (SQLException e) {
            showError("Błąd ładowania usterek: " + e.getMessage());
        }
    }
}
