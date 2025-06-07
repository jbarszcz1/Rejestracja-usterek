package org.example.Windows.AdminWindow.Panels;

import org.example.DAO.WorkerDAO;
import org.example.DAO.WorkerFunctionDAO;
import org.example.Models.Worker;
import org.example.Models.WorkerFunction;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class WorkerPanel extends AbstractPanel<Worker> {

    private final WorkerDAO workerDAO;
    private final WorkerFunctionDAO workerFunctionDAO;

    private static final String ALLOWED_EMAIL_DOMAIN = "@pw.edu.pl";

    // Przykładowe specjalizacje — dostosuj do swojego źródła danych
    private static final String[] SPECIALIZATIONS = {
            "", "Elektronika", "Informatyka", "Mechanika", "Biotechnologia"
    };

    // Kolory do stylizacji — możesz dopasować do residentPanel
    private static final Color CARD_BACKGROUND = new Color(245, 245, 245);
    private static final Color PRIMARY_COLOR = new Color(33, 150, 243);
    private static final Color TEXT_SECONDARY = new Color(117, 117, 117);
    private static final Color SUCCESS_COLOR = new Color(76, 175, 80);

    public WorkerPanel(Connection connection) {
        super(new String[]{"Email", "Imię", "Nazwisko", "Specjalizacja"});
        this.workerDAO = new WorkerDAO(connection);
        this.workerFunctionDAO = new WorkerFunctionDAO(connection);

        setupActions();
        refreshData();
    }

    @Override
    protected void setupActions() {
        addButton.addActionListener(e -> showWorkerForm(null));

        editButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(this, "Zaznacz pracownika do edycji.");
                return;
            }

            Worker selected = new Worker(
                    (String) model.getValueAt(selectedRow, 0),
                    (String) model.getValueAt(selectedRow, 1),
                    (String) model.getValueAt(selectedRow, 2),
                    (String) model.getValueAt(selectedRow, 3)
            );
            showWorkerForm(selected);
        });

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
    }

    private void showWorkerForm(Worker existing) {
        JDialog dialog = createModernDialog(
                existing == null ? "Dodaj pracownika" : "Edytuj pracownika",
                350, 400
        );

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(CARD_BACKGROUND);
        formPanel.setBorder(new EmptyBorder(20, 30, 20, 30));

        JTextField emailField = createStyledTextField();
        JTextField firstNameField = createStyledTextField();
        JTextField lastNameField = createStyledTextField();

        JComboBox<String> specializationComboBox = new JComboBox<>();
        specializationComboBox.addItem(""); // pusta opcja

        try {
            List<WorkerFunction> functions = workerFunctionDAO.getAllFunctions();
            for (WorkerFunction f : functions) {
                specializationComboBox.addItem(f.funcName());
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Błąd wczytywania specjalizacji: " + e.getMessage());
        }

        if (existing != null) {
            emailField.setText(existing.getEmail());
            firstNameField.setText(existing.getFirstName());
            lastNameField.setText(existing.getLastName());
            emailField.setEditable(false);

            if (existing.getFuncName() != null && !existing.getFuncName().isEmpty()) {
                specializationComboBox.setSelectedItem(existing.getFuncName());
            }
        }

        formPanel.add(createLabeledField("Email:", emailField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createLabeledField("Imię:", firstNameField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createLabeledField("Nazwisko:", lastNameField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createLabeledField("Specjalizacja:", specializationComboBox));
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
            String email = emailField.getText().trim();
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String specialization = (String) specializationComboBox.getSelectedItem();

            if (email.isEmpty() || firstName.isEmpty() || lastName.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Proszę wypełnić wszystkie pola.", "Walidacja", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (existing == null && !email.endsWith(ALLOWED_EMAIL_DOMAIN)) {
                JOptionPane.showMessageDialog(dialog, "Email musi kończyć się na " + ALLOWED_EMAIL_DOMAIN, "Nieprawidłowy email", JOptionPane.WARNING_MESSAGE);
                return;
            }

            confirmed[0] = true;
            dialog.dispose();
        });

        cancelButton.addActionListener(ev -> dialog.dispose());

        dialog.pack();
        dialog.setMinimumSize(new Dimension(350, 400));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        if (!confirmed[0]) return;

        Worker worker = new Worker(
                emailField.getText().trim(),
                firstNameField.getText().trim(),
                lastNameField.getText().trim(),
                (String) specializationComboBox.getSelectedItem()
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


    // Pomocnicza metoda do tworzenia pola z etykietą (jak w ResidentPanel)
    private JPanel createLabeledField(String labelText, JComponent field) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CARD_BACKGROUND);
        JLabel label = new JLabel(labelText);
        label.setForeground(TEXT_SECONDARY);
        panel.add(label, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    // Stylizowany JTextField (jak w ResidentPanel)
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

    // Stylizowany JButton (jak w ResidentPanel)
    private JButton createModernButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        btn.setForeground(Color.WHITE);
        btn.setBackground(color);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        return btn;
    }

    // Nowoczesny dialog (jak w ResidentPanel)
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
