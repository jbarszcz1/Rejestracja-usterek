package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.DefectDAO;
import org.example.Models.Defect;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class DefectPanel extends AbstractPanel<Defect> {

    private final DefectDAO defectDAO;

    private static final Color CARD_BACKGROUND = new Color(245, 245, 245);
    private static final Color PRIMARY_COLOR = new Color(33, 150, 243);
    private static final Color TEXT_SECONDARY = new Color(117, 117, 117);
    private static final Color ERROR_COLOR = new Color(211, 47, 47);
    private static final Color SUCCESS_COLOR = new Color(76, 175, 80);

    public DefectPanel(Connection connection) {
        super(new String[]{"Nazwa usterki", "Funkcja pracownika"});
        this.defectDAO = new DefectDAO(connection);
        setupActions();
        refreshData();
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> onAdd());

        editButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                showError("Zaznacz usterkę do edycji.");
                return;
            }

            Defect selectedDefect = getSelectedItem(selectedRow);
            if (selectedDefect != null) {
                showEditDialog(selectedDefect);
            }
        });

        deleteButton.addActionListener(e -> onDeleteAction());
        refreshButton.addActionListener(e -> refreshData());
    }

    private void onAdd() {
        Defect defect = showDefectDialog(null);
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
        if (selected == -1) {
            showError("Zaznacz usterkę do usunięcia.");
            return;
        }

        Defect selectedDefect = getSelectedItem(selected);
        if (selectedDefect != null) {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Czy na pewno usunąć usterkę?",
                    "Potwierdzenie", JOptionPane.YES_NO_OPTION);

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

    private void showEditDialog(Defect existing) {
        Defect updatedDefect = showDefectDialog(existing);
        if (updatedDefect != null) {
            try {
                // Możesz rozważyć update zamiast delete+insert, jeśli DAO na to pozwala
                defectDAO.deleteByName(existing.defectName());
                defectDAO.insert(updatedDefect);
                refreshData();
            } catch (SQLException e) {
                showError("Błąd edycji usterki: " + e.getMessage());
            }
        }
    }

    private Defect showDefectDialog(Defect existing) {
        JDialog dialog = createModernDialog(
                existing == null ? "Dodaj usterkę" : "Edytuj usterkę",
                350, 230
        );

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(CARD_BACKGROUND);
        formPanel.setBorder(new EmptyBorder(15, 25, 15, 25));

        JTextField nameField = createStyledTextField();
        JTextField funcField = createStyledTextField();

        if (existing != null) {
            nameField.setText(existing.defectName());
            funcField.setText(existing.funcName());
            nameField.setEditable(false);
        }

        formPanel.add(createLabeledField("Nazwa usterki:", nameField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createLabeledField("Funkcja pracownika:", funcField));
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

        submitButton.addActionListener(e -> {
            String name = nameField.getText().trim();
            String func = funcField.getText().trim();

            if (name.isEmpty() || func.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Pola nie mogą być puste.", "Walidacja", JOptionPane.WARNING_MESSAGE);
                return;
            }
            confirmed[0] = true;
            dialog.dispose();
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.pack();
        dialog.setMinimumSize(new Dimension(350, 230));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        if (!confirmed[0]) return null;

        return new Defect(nameField.getText().trim(), funcField.getText().trim());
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
