package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.WorkerFunctionDAO;
import org.example.Models.WorkerFunction;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class WorkerFunctionPanel extends AbstractPanel<WorkerFunction> {

    private final WorkerFunctionDAO workerFunctionDAO;

    private static final Color CARD_BACKGROUND = new Color(245, 245, 245);
    private static final Color PRIMARY_COLOR = new Color(33, 150, 243);
    private static final Color TEXT_SECONDARY = new Color(117, 117, 117);
    private static final Color SUCCESS_COLOR = new Color(76, 175, 80);

    public WorkerFunctionPanel(Connection connection) {
        super(new String[]{"Nazwa funkcji"});
        this.workerFunctionDAO = new WorkerFunctionDAO(connection);

        setupActions();
        refreshData();
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> showFunctionForm(null));

        editButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz funkcję do edycji.");
                return;
            }

            WorkerFunction selected = new WorkerFunction(
                    (String) model.getValueAt(selectedRow, 0)
            );
            showFunctionForm(selected);
        });

        deleteButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz funkcję do usunięcia.");
                return;
            }
            String funcName = (String) model.getValueAt(selectedRow, 0);
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Czy na pewno chcesz usunąć funkcję: " + funcName + "?",
                    "Potwierdź", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    workerFunctionDAO.deleteByName(funcName);
                    refreshData();
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Błąd usuwania: " + ex.getMessage());
                }
            }
        });

        refreshButton.addActionListener(e -> refreshData());
    }

    private void showFunctionForm(WorkerFunction existing) {
        JDialog dialog = createModernDialog(
                existing == null ? "Dodaj funkcję" : "Edytuj funkcję",
                350, 180
        );

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(CARD_BACKGROUND);
        formPanel.setBorder(new EmptyBorder(20, 30, 20, 30));

        JTextField funcNameField = createStyledTextField();

        if (existing != null) {
            funcNameField.setText(existing.funcName());
            funcNameField.setEditable(false); // Nie pozwalamy na edycję nazwy, albo możesz zmienić na true, jeśli chcesz
        }

        formPanel.add(createLabeledField("Nazwa funkcji:", funcNameField));
        formPanel.add(Box.createVerticalStrut(20));

        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(CARD_BACKGROUND);
        JButton submitButton = createModernButton(existing == null ? "Dodaj" : "Zapisz", SUCCESS_COLOR);
        JButton cancelButton = createModernButton("Anuluj", TEXT_SECONDARY);
        buttonPanel.add(submitButton);
        buttonPanel.add(cancelButton);

        dialog.setLayout(new BorderLayout());
        dialog.add(formPanel, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        final boolean[] confirmed = {false};

        submitButton.addActionListener(ev -> {
            String funcName = funcNameField.getText().trim();
            if (funcName.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Nazwa funkcji nie może być pusta.", "Walidacja", JOptionPane.WARNING_MESSAGE);
                return;
            }
            confirmed[0] = true;
            dialog.dispose();
        });

        cancelButton.addActionListener(ev -> dialog.dispose());

        dialog.pack();
        dialog.setMinimumSize(new Dimension(350, 180));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        if (!confirmed[0]) return;

        WorkerFunction function = new WorkerFunction(funcNameField.getText().trim());

        try {
            if (existing == null) {
                // Możesz dodać sprawdzenie czy taka funkcja już istnieje, jeśli chcesz
                workerFunctionDAO.insert(function);
            } else {
                // Jeśli chcesz pozwolić na zmianę nazwy, dostosuj kod i metodę update w DAO
                // Tutaj tylko wywołujemy update z tą samą nazwą, więc nic się nie zmieni
                // Możesz dodać dodatkowy formularz, jeśli chcesz edytować
            }
            refreshData();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Błąd zapisu: " + ex.getMessage());
        }
    }

    private JPanel createLabeledField(String labelText, JComponent field) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CARD_BACKGROUND);
        JLabel label = new JLabel(labelText);
        label.setForeground(TEXT_SECONDARY);
        panel.add(label, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private JTextField createStyledTextField() {
        JTextField tf = new JTextField();
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tf.setBackground(Color.WHITE);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARY_COLOR),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)
        ));
        return tf;
    }

    private JButton createModernButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        btn.setForeground(Color.WHITE);
        btn.setBackground(color);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        return btn;
    }

    private JDialog createModernDialog(String title, int width, int height) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), title, true);
        dialog.setSize(width, height);
        dialog.setResizable(false);
        dialog.getContentPane().setBackground(CARD_BACKGROUND);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        return dialog;
    }

    @Override
    protected void refreshData() {
        model.setRowCount(0);
        try {
            List<WorkerFunction> functions = workerFunctionDAO.getAllFunctions();
            for (WorkerFunction f : functions) {
                model.addRow(new Object[]{
                        f.funcName()
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd wczytywania funkcji: " + e.getMessage());
        }
    }
}
