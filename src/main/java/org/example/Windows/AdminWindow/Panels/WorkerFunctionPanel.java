package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.WorkerFunctionDAO;
import org.example.Models.WorkerFunction;

import javax.swing.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class WorkerFunctionPanel extends AbstractPanel<WorkerFunction> {

    private final WorkerFunctionDAO functionDAO;

    public WorkerFunctionPanel(Connection connection) {
        super(new String[]{"Nazwa funkcji"});
        this.functionDAO = new WorkerFunctionDAO(connection);

        setupActions();
        refreshData();
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> showFunctionForm(null));

        deleteButton.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz funkcję do usunięcia.");
                return;
            }
            String funcName = (String) model.getValueAt(row, 0);
            int confirm = JOptionPane.showConfirmDialog(this, "Czy na pewno usunąć funkcję: " + funcName + "?", "Potwierdzenie", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    functionDAO.deleteByName(funcName);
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
                    String funcName = (String) model.getValueAt(row, 0);
                    showFunctionForm(new WorkerFunction(funcName));
                }
            }
        });
    }

    private void showFunctionForm(WorkerFunction existing) {
        JTextField nameField = new JTextField();

        if (existing != null) {
            nameField.setText(existing.funcName());
            nameField.setEditable(false);
        }

        JPanel panel = createStyledForm(
                new String[]{"Nazwa funkcji"},
                new JComponent[]{nameField}
        );

        int result = JOptionPane.showConfirmDialog(this, panel,
                existing == null ? "Dodaj funkcję" : "Edytuj funkcję",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                WorkerFunction function = new WorkerFunction(nameField.getText().trim());
                if (existing == null) {
                    functionDAO.insert(function);
                } else {
                    // Edycja jest zablokowana przez brak możliwości zmiany klucza głównego
                    JOptionPane.showMessageDialog(this, "Edycja istniejącej funkcji nie jest możliwa.");
                    return;
                }
                refreshData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Błąd zapisu: " + ex.getMessage());
            }
        }
    }

    @Override
    protected void refreshData() {
        model.setRowCount(0);
        try {
            List<WorkerFunction> functions = functionDAO.getAllFunctions();
            for (WorkerFunction f : functions) {
                model.addRow(new Object[]{f.funcName()});
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd ładowania funkcji: " + e.getMessage());
        }
    }
}