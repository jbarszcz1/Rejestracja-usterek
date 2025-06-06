package org.example.Windows;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.table.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.Date;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class AppWindow extends JFrame {

    private JComboBox<Object> roomComboBox;
    private JComboBox<Object> categoryFilterComboBox;
    private JTable defectTable;
    private DefaultTableModel defectTableModel;
    private JLabel welcomeLabel;
    private JLabel roomInfoLabel;
    private JLabel floorInfoLabel;

    private Connection connection;
    private String residentEmail;
    private ResidentInfo currentResident;

    // Modern color scheme
    private static final Color PRIMARY_COLOR = new Color(74, 144, 226);
    private static final Color SUCCESS_COLOR = new Color(76, 175, 80);
    private static final Color WARNING_COLOR = new Color(255, 152, 0);
    private static final Color DANGER_COLOR = new Color(244, 67, 54);
    private static final Color LIGHT_GREEN = new Color(210, 232, 209);
    private static final Color CARD_BACKGROUND = Color.WHITE;
    private static final Color TEXT_PRIMARY = new Color(33, 37, 41);
    private static final Color TEXT_SECONDARY = new Color(108, 117, 125);
    private static final Color BORDER_COLOR = new Color(222, 226, 230);

    public AppWindow(Connection connection) {
        this(connection, null);
    }

    public AppWindow(Connection connection, String residentEmail) {
        this.connection = connection;
        this.residentEmail = residentEmail;

        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception ex) {
            System.err.println("Failed to initialize LaF");
        }

        loadCurrentResidentInfo();
        initializeUI();
        setupEventHandlers();
        loadData();
        setVisible(true);
    }

    private void initializeUI() {
        setTitle("Panel Mieszkańca - Rejestracja Usterek");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        setBackground(LIGHT_GREEN);

        // Main container with modern padding
        JPanel mainContainer = new JPanel(new BorderLayout());
        mainContainer.setBackground(LIGHT_GREEN);
        mainContainer.setBorder(new EmptyBorder(20, 20, 20, 20));

        // Create header panel
        JPanel headerPanel = createHeaderPanel();

        // Create control panel
        JPanel controlPanel = createControlPanel();

        // Create table panel
        JPanel tablePanel = createTablePanel();

        // Combine top panels
        JPanel topContainer = new JPanel(new BorderLayout());
        topContainer.setBackground(LIGHT_GREEN);
        topContainer.add(headerPanel, BorderLayout.NORTH);
        topContainer.add(controlPanel, BorderLayout.CENTER);

        mainContainer.add(topContainer, BorderLayout.NORTH);
        mainContainer.add(tablePanel, BorderLayout.CENTER);

        setContentPane(mainContainer);
    }

    private JPanel createHeaderPanel() {
        // Outer panel with horizontal layout
        JPanel outerPanel = new JPanel();
        outerPanel.setLayout(new BoxLayout(outerPanel, BoxLayout.X_AXIS));
        outerPanel.setBackground(CARD_BACKGROUND);
        outerPanel.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(25, 30, 25, 30)
        ));

        // Inner panel with vertical layout (text only)
        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false); // Let outer panel's background show through

        // Title
        JLabel titleLabel = new JLabel("Panel Mieszkańca");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        titleLabel.setForeground(TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Info labels
        welcomeLabel = new JLabel();
        floorInfoLabel = new JLabel();
        roomInfoLabel = new JLabel();

        Font infoFont = new Font("Segoe UI", Font.PLAIN, 16);
        welcomeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        floorInfoLabel.setFont(infoFont);
        roomInfoLabel.setFont(infoFont);

        welcomeLabel.setForeground(TEXT_PRIMARY);
        floorInfoLabel.setForeground(TEXT_SECONDARY);
        roomInfoLabel.setForeground(TEXT_SECONDARY);

        // Add components to text panel
        textPanel.add(titleLabel);
        textPanel.add(Box.createVerticalStrut(15));
        textPanel.add(welcomeLabel);
        textPanel.add(Box.createVerticalStrut(8));
        textPanel.add(floorInfoLabel);
        textPanel.add(Box.createVerticalStrut(5));
        textPanel.add(roomInfoLabel);

        // Icon label
        ImageIcon icon = new ImageIcon("path/to/your/icon.png"); // Replace with actual path
        JLabel iconLabel = new JLabel(icon);
        iconLabel.setAlignmentY(Component.TOP_ALIGNMENT); // Align top with text panel

        // Add both to the outer panel
        // Create a panel for right-side content (icon + button)
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));
        rightPanel.setOpaque(false);

// Change Password button
        JButton changePasswordButton = createModernButton("Zmień hasło", WARNING_COLOR);
        changePasswordButton.setAlignmentX(Component.RIGHT_ALIGNMENT);
        rightPanel.add(changePasswordButton);
        rightPanel.add(Box.createVerticalStrut(10));
        rightPanel.add(iconLabel);

// Add both to the outer panel
        outerPanel.add(textPanel);
        outerPanel.add(Box.createHorizontalGlue());
        outerPanel.add(rightPanel);

// Register button event
        changePasswordButton.addActionListener(e -> openChangePasswordDialog());


        return outerPanel;
    }

    private JPanel createControlPanel() {
        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new BoxLayout(controlPanel, BoxLayout.Y_AXIS));
        controlPanel.setBackground(LIGHT_GREEN);
        controlPanel.setBorder(new EmptyBorder(20, 0, 20, 0));

        // Filters section
        JPanel filtersCard = createCard();
        filtersCard.setLayout(new FlowLayout(FlowLayout.LEFT, 20, 15));

        JLabel filtersTitle = new JLabel("Filtry i Akcje");
        filtersTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        filtersTitle.setForeground(TEXT_PRIMARY);

        roomComboBox = createStyledComboBox();
        categoryFilterComboBox = createStyledComboBox();
        categoryFilterComboBox.addItem("Wszystkie usterki");

        // Styled buttons
        JButton refreshButton = createModernButton("Odśwież", PRIMARY_COLOR);
        JButton addDefectButton = createModernButton("Dodaj usterkę", SUCCESS_COLOR);

        // Add components to filters panel
        JPanel filtersContent = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        filtersContent.setBackground(CARD_BACKGROUND);

        filtersContent.add(createFieldGroup("Miejsce:", roomComboBox));
        filtersContent.add(createFieldGroup("Kategoria:", categoryFilterComboBox));
        filtersContent.add(refreshButton);
        filtersContent.add(addDefectButton);

        filtersCard.setLayout(new BorderLayout());
        filtersCard.add(createSectionTitle("Filtry i Akcje"), BorderLayout.NORTH);
        filtersCard.add(filtersContent, BorderLayout.CENTER);

        controlPanel.add(filtersCard);
        return controlPanel;
    }

    private JPanel createTablePanel() {
        JPanel tableCard = createCard();
        tableCard.setLayout(new BorderLayout());

        // Table title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        titlePanel.setBackground(CARD_BACKGROUND);
        titlePanel.add(createSectionTitle("Zgłoszone Usterki"));

        // Create table
        defectTableModel = new DefaultTableModel(
                new String[]{"Data", "Nazwa usterki", "Kategoria", "Status", "Miejsce"}, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        defectTable = new JTable(defectTableModel);
        defectTable.setAutoCreateRowSorter(true);
        defectTable.setRowHeight(45);
        defectTable.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        defectTable.setForeground(TEXT_PRIMARY);
        defectTable.setSelectionBackground(new Color(PRIMARY_COLOR.getRed(), PRIMARY_COLOR.getGreen(), PRIMARY_COLOR.getBlue(), 20));
        defectTable.setSelectionForeground(TEXT_PRIMARY);
        defectTable.setGridColor(BORDER_COLOR);
        defectTable.setShowHorizontalLines(true);
        defectTable.setShowVerticalLines(false);

        // Style table header
        JTableHeader header = defectTable.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 14));
        header.setBackground(LIGHT_GREEN);
        header.setForeground(TEXT_PRIMARY);
        header.setBorder(new EmptyBorder(10, 10, 10, 10));
        header.setReorderingAllowed(false);

        // Custom cell renderer for alternating rows and status colors
        defectTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

                if (isSelected) {
                    c.setBackground(table.getSelectionBackground());
                    c.setForeground(table.getSelectionForeground());
                } else {
                    c.setBackground(row % 2 == 0 ? CARD_BACKGROUND : LIGHT_GREEN);
                    c.setForeground(TEXT_PRIMARY);
                }

                // Color status column
                if (column == 3 && value != null) { // Status column
                    if ("Naprawione".equals(value.toString())) {
                        c.setForeground(SUCCESS_COLOR);
                        setFont(getFont().deriveFont(Font.BOLD));
                    } else if ("Zgłoszone".equals(value.toString())) {
                        c.setForeground(WARNING_COLOR);
                        setFont(getFont().deriveFont(Font.BOLD));
                    }
                }

                setBorder(new EmptyBorder(8, 12, 8, 12));
                return c;
            }
        });

        // Add double-click handler for details
        defectTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = defectTable.getSelectedRow();
                    if (row >= 0) {
                        String defectName = (String) defectTable.getValueAt(row, 1);
                        String location = (String) defectTable.getValueAt(row, 4);
                        showDefectDetails(defectName, location);
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(defectTable);
        scrollPane.setBorder(null);
        scrollPane.setBackground(CARD_BACKGROUND);
        scrollPane.getViewport().setBackground(CARD_BACKGROUND);

        tableCard.add(titlePanel, BorderLayout.NORTH);
        tableCard.add(scrollPane, BorderLayout.CENTER);

        return tableCard;
    }

    private JPanel createCard() {
        JPanel card = new JPanel();
        card.setBackground(CARD_BACKGROUND);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(20, 25, 20, 25)
        ));
        return card;
    }

    private JLabel createSectionTitle(String text) {
        JLabel title = new JLabel(text);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_PRIMARY);
        title.setBorder(new EmptyBorder(0, 0, 15, 0));
        return title;
    }

    private JPanel createFieldGroup(String label, JComponent component) {
        JPanel group = new JPanel();
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.setBackground(CARD_BACKGROUND);

        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        fieldLabel.setForeground(TEXT_SECONDARY);
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        component.setAlignmentX(Component.LEFT_ALIGNMENT);

        group.add(fieldLabel);
        group.add(Box.createVerticalStrut(5));
        group.add(component);

        return group;
    }

    private JComboBox<Object> createStyledComboBox() {
        JComboBox<Object> comboBox = new JComboBox<>();
        comboBox.setPreferredSize(new Dimension(200, 35));
        comboBox.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        comboBox.setBackground(CARD_BACKGROUND);
        comboBox.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(5, 10, 5, 10)
        ));
        return comboBox;
    }

    private JButton createModernButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(bgColor);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setPreferredSize(new Dimension(150, 40));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Add hover effect
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(bgColor.darker());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(bgColor);
            }
        });

        // Rounded corners effect
        button.setBorder(new EmptyBorder(10, 20, 10, 20));

        return button;
    }

    private void setupEventHandlers() {
        // Find buttons and add event handlers
        findButtonByText("Zmień hasło").addActionListener(e -> openChangePasswordDialog());
        findButtonByText("Odśwież").addActionListener(e -> updateDefectTable());
        findButtonByText("Dodaj usterkę").addActionListener(e -> openAddDefectDialog());

        roomComboBox.addActionListener(e -> updateDefectTable());
        categoryFilterComboBox.addActionListener(e -> updateDefectTable());
    }

    private JButton findButtonByText(String text) {
        return findButtonInContainer(getContentPane(), text);
    }

    private JButton findButtonInContainer(Container container, String text) {
        for (Component component : container.getComponents()) {
            if (component instanceof JButton && ((JButton) component).getText().equals(text)) {
                return (JButton) component;
            } else if (component instanceof Container) {
                JButton found = findButtonInContainer((Container) component, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private void loadData() {
        updateWelcomeInfo();
        loadAvailableRoomsForResident();
        loadCategories();
        updateDefectTable();
    }

    private void loadCurrentResidentInfo() {
        if (residentEmail == null) return;

        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT r.user_id, r.first_name, r.name, r.room_id, rm.room_name, rm.segment_name, rm.floor_number " +
                        "FROM residents r " +
                        "JOIN rooms rm ON r.room_id = rm.room_id " +
                        "WHERE r.email = ?")) {

            stmt.setString(1, residentEmail);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                currentResident = new ResidentInfo(
                        rs.getInt("user_id"),
                        rs.getString("first_name"),
                        rs.getString("name"),
                        rs.getInt("room_id"),
                        rs.getString("room_name"),
                        rs.getString("segment_name"),
                        rs.getInt("floor_number")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showErrorDialog("Błąd ładowania danych mieszkańca: " + e.getMessage());
        }
    }

    private void updateWelcomeInfo() {
        if (currentResident != null) {
            welcomeLabel.setText("Witaj, " + currentResident.firstName + " " + currentResident.lastName);
            floorInfoLabel.setText("Piętro: " + currentResident.floorNumber);
            roomInfoLabel.setText("Pokój: " + currentResident.roomName);
        }
    }

    private void loadAvailableRoomsForResident() {
        if (currentResident == null) return;

        roomComboBox.removeAllItems();

        // Add resident's own room
        roomComboBox.addItem(new Room(currentResident.roomId, currentResident.roomName,
                currentResident.segmentName, currentResident.floorNumber, "Twój pokój"));

        // Add kitchen on the same floor
        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT room_id, room_name, segment_name, floor_number FROM rooms " +
                        "WHERE floor_number = ? AND room_name ILIKE '%Kuchnia%'")) {

            stmt.setInt(1, currentResident.floorNumber);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                roomComboBox.addItem(new Room(rs.getInt("room_id"), rs.getString("room_name"),
                        rs.getString("segment_name"), rs.getInt("floor_number"), "Twoje piętro"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadCategories() {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT func_name FROM worker_functions")) {

            while (rs.next()) {
                String category = rs.getString("func_name");
                categoryFilterComboBox.addItem(category);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showErrorDialog("Błąd ładowania kategorii: " + e.getMessage());
        }
    }

    private void updateDefectTable() {
        if (currentResident == null) return;

        Room selectedRoom = (Room) roomComboBox.getSelectedItem();
        String selectedCategory = (String) categoryFilterComboBox.getSelectedItem();

        String query = "SELECT r.date, r.defect_name, d.worker_func, r.completed, rm.room_name " +
                "FROM registrations r " +
                "JOIN defects d ON r.defect_name = d.defect_name " +
                "JOIN rooms rm ON r.room_id = rm.room_id " +
                "WHERE r.user_id = ?";

        if (selectedRoom != null) {
            query += " AND r.room_id = ?";
        }

        if (selectedCategory != null && !"Wszystkie usterki".equals(selectedCategory)) {
            query += " AND d.worker_func = ?";
        }

        query += " ORDER BY r.date DESC";

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            int paramIndex = 1;
            stmt.setInt(paramIndex++, currentResident.userId);

            if (selectedRoom != null) {
                stmt.setInt(paramIndex++, selectedRoom.getId());
            }

            if (selectedCategory != null && !"Wszystkie usterki".equals(selectedCategory)) {
                stmt.setString(paramIndex, selectedCategory);
            }

            ResultSet rs = stmt.executeQuery();
            defectTableModel.setRowCount(0);

            while (rs.next()) {
                Date date = rs.getDate("date");
                String defectName = rs.getString("defect_name");
                String category = rs.getString("worker_func");
                boolean completed = rs.getBoolean("completed");
                String roomName = rs.getString("room_name");

                String status = completed ? "Naprawione" : "Zgłoszone";

                defectTableModel.addRow(new Object[]{date.toString(), defectName, category, status, roomName});
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showErrorDialog("Błąd ładowania usterek: " + e.getMessage());
        }
    }

    private void openChangePasswordDialog() {
        JDialog dialog = createModernDialog("Zmień hasło", 450, 400);

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(CARD_BACKGROUND);
        formPanel.setBorder(new EmptyBorder(30, 30, 30, 30));

        // Form fields
        JTextField emailField = createStyledTextField();
        emailField.setText(residentEmail != null ? residentEmail : "");
        emailField.setEnabled(false);

        JPasswordField currentPasswordField = createStyledPasswordField();
        JPasswordField newPasswordField = createStyledPasswordField();
        JPasswordField confirmPasswordField = createStyledPasswordField();

        formPanel.add(createFieldGroup("Email:", emailField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createFieldGroup("Aktualne hasło:", currentPasswordField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createFieldGroup("Nowe hasło:", newPasswordField));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createFieldGroup("Powtórz nowe hasło:", confirmPasswordField));
        formPanel.add(Box.createVerticalStrut(25));

        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setBackground(CARD_BACKGROUND);

        JButton changeButton = createModernButton("Zmień hasło", SUCCESS_COLOR);
        JButton cancelButton = createModernButton("Anuluj", TEXT_SECONDARY);

        changeButton.addActionListener(e -> {
            String email = emailField.getText().trim();
            String currentPassword = new String(currentPasswordField.getPassword());
            String newPassword = new String(newPasswordField.getPassword());
            String confirmPassword = new String(confirmPasswordField.getPassword());

            if (email.isEmpty() || currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
                showErrorDialog("Proszę wypełnić wszystkie pola.");
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                showErrorDialog("Nowe hasła nie są takie same.");
                return;
            }

            if (newPassword.length() < 6) {
                showErrorDialog("Nowe hasło musi składać się przynajmniej z 6 znaków.");
                return;
            }

            if (changePassword(email, currentPassword, newPassword)) {
                showSuccessDialog("Hasło pomyślnie zmienione!");
                dialog.dispose();
            } else {
                showErrorDialog("Nieprawidłowy email lub aktualne hasło");
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        buttonPanel.add(changeButton);
        buttonPanel.add(cancelButton);
        formPanel.add(buttonPanel);

        dialog.add(formPanel);
        dialog.setVisible(true);
    }

    private void openAddDefectDialog() {
        if (currentResident == null) {
            showErrorDialog("Nie załadowano informacji o mieszkańcu.");
            return;
        }

        JDialog dialog = createModernDialog("Dodaj usterkę", 500, 550);

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(CARD_BACKGROUND);
        formPanel.setBorder(new EmptyBorder(30, 30, 30, 30));

        JComboBox<Object> locationComboBox = createStyledComboBox();
        JComboBox<Object> defectComboBox = createStyledComboBox();
        JTextArea descriptionArea = createStyledTextArea();
        JButton uploadImageButton = createModernButton("Wybierz zdjęcie", PRIMARY_COLOR);
        JLabel selectedImageLabel = new JLabel("Nie wybrano zdjęcia");
        selectedImageLabel.setForeground(TEXT_SECONDARY);
        final String[] selectedImagePath = {null};

        // Load available locations
        for (int i = 0; i < roomComboBox.getItemCount(); i++) {
            locationComboBox.addItem(roomComboBox.getItemAt(i));
        }

        // Load defects
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT defect_name FROM defects")) {
            while (rs.next()) {
                defectComboBox.addItem(rs.getString("defect_name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showErrorDialog("Błąd ładowania usterek: " + e.getMessage());
            return;
        }

        uploadImageButton.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                    "Pliki obrazów", "jpg", "jpeg", "png", "gif"));
            int result = fileChooser.showOpenDialog(dialog);
            if (result == JFileChooser.APPROVE_OPTION) {
                selectedImagePath[0] = fileChooser.getSelectedFile().getAbsolutePath();
                selectedImageLabel.setText("📷 " + fileChooser.getSelectedFile().getName());
                selectedImageLabel.setForeground(SUCCESS_COLOR);
            }
        });

        JButton submitButton = createModernButton("Dodaj usterkę", SUCCESS_COLOR);
        JButton cancelButton = createModernButton("Anuluj", TEXT_SECONDARY);

        submitButton.addActionListener(ev -> {
            Room selectedLocation = (Room) locationComboBox.getSelectedItem();
            String selectedDefect = (String) defectComboBox.getSelectedItem();
            String description = descriptionArea.getText();
            String imagePath = selectedImagePath[0];

            if (selectedDefect != null && selectedLocation != null) {
                try (PreparedStatement stmt = connection.prepareStatement(
                        "INSERT INTO registrations (defect_name, room_id, user_id, date, description, image_url) " +
                                "VALUES (?, ?, ?, ?, ?, ?)")) {

                    stmt.setString(1, selectedDefect);
                    stmt.setInt(2, selectedLocation.getId());
                    stmt.setInt(3, currentResident.userId);
                    stmt.setDate(4, new java.sql.Date(System.currentTimeMillis()));
                    stmt.setString(5, description.isEmpty() ? null : description);
                    stmt.setString(6, imagePath);

                    stmt.executeUpdate();
                    showSuccessDialog("Pomyślnie zgłoszono usterkę!");
                    dialog.dispose();
                    updateDefectTable();

                } catch (SQLException ex) {
                    ex.printStackTrace();
                    showErrorDialog("Błąd podczas zgłaszania usterki: " + ex.getMessage());
                }
            } else {
                showErrorDialog("Proszę wybrać miejsce i nazwę usterki.");
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        // Add components
        formPanel.add(createFieldGroup("Miejsce usterki:", locationComboBox));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createFieldGroup("Rodzaj usterki:", defectComboBox));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(createFieldGroup("Opis problemu:", new JScrollPane(descriptionArea)));
        formPanel.add(Box.createVerticalStrut(15));
        formPanel.add(uploadImageButton);
        formPanel.add(Box.createVerticalStrut(5));
        formPanel.add(selectedImageLabel);
        formPanel.add(Box.createVerticalStrut(25));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setBackground(CARD_BACKGROUND);
        buttonPanel.add(submitButton);
        buttonPanel.add(cancelButton);
        formPanel.add(buttonPanel);

        dialog.add(formPanel);
        dialog.setVisible(true);
    }

    private JDialog createModernDialog(String title, int width, int height) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setSize(width, height);
        dialog.setLocationRelativeTo(this);
        dialog.setBackground(CARD_BACKGROUND);
        return dialog;
    }

    private JTextField createStyledTextField() {
        JTextField field = new JTextField();
        field.setPreferredSize(new Dimension(300, 35));
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        return field;
    }

    private JPasswordField createStyledPasswordField() {
        JPasswordField field = new JPasswordField();
        field.setPreferredSize(new Dimension(300, 35));
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        return field;
    }
    private JTextArea createStyledTextArea() {
        JTextArea area = new JTextArea(4, 25);
        area.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        return area;
    }

    private boolean changePassword(String email, String currentPassword, String newPassword) {
        try {
            // First verify current password
            PreparedStatement verifyStmt = connection.prepareStatement(
                    "SELECT password_hash, salt FROM residents WHERE email = ?");
            verifyStmt.setString(1, email);
            ResultSet rs = verifyStmt.executeQuery();

            if (!rs.next()) {
                return false;
            }

            String storedHash = rs.getString("password_hash");
            String salt = rs.getString("salt");

            // Verify current password
            String currentHash = hashPassword(currentPassword, salt);
            if (!storedHash.equals(currentHash)) {
                return false;
            }

            // Generate new salt and hash for new password
            String newSalt = generateSalt();
            String newHash = hashPassword(newPassword, newSalt);

            // Update password
            PreparedStatement updateStmt = connection.prepareStatement(
                    "UPDATE residents SET password_hash = ?, salt = ? WHERE email = ?");
            updateStmt.setString(1, newHash);
            updateStmt.setString(2, newSalt);
            updateStmt.setString(3, email);

            int rowsUpdated = updateStmt.executeUpdate();
            return rowsUpdated > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt.getBytes());
            byte[] hashedPassword = md.digest(password.getBytes());
            return Base64.getEncoder().encodeToString(hashedPassword);
        } catch (Exception e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }

    private String generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    private void showDefectDetails(String defectName, String location) {
        JDialog dialog = createModernDialog("Szczegóły usterki", 600, 800);

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(CARD_BACKGROUND);
        contentPanel.setBorder(new EmptyBorder(30, 30, 30, 30));

        // Title
        JLabel titleLabel = new JLabel("Szczegóły usterki");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        titleLabel.setForeground(TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        contentPanel.add(titleLabel);
        contentPanel.add(Box.createVerticalStrut(20));

        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT r.date, r.description, r.image_url, r.completed, d.worker_func " +
                        "FROM registrations r " +
                        "JOIN defects d ON r.defect_name = d.defect_name " +
                        "JOIN rooms rm ON r.room_id = rm.room_id " +
                        "WHERE r.defect_name = ? AND rm.room_name = ? AND r.user_id = ?")) {

            stmt.setString(1, defectName);
            stmt.setString(2, location);
            stmt.setInt(3, currentResident.userId);

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Date date = rs.getDate("date");
                String description = rs.getString("description");
                String imageUrl = rs.getString("image_url");
                boolean completed = rs.getBoolean("completed");
                String category = rs.getString("worker_func");

                // Details
                contentPanel.add(createDetailRow("Nazwa usterki:", defectName));
                contentPanel.add(createDetailRow("Miejsce:", location));
                contentPanel.add(createDetailRow("Kategoria:", category));
                contentPanel.add(createDetailRow("Data zgłoszenia:", date.toString()));
                contentPanel.add(createDetailRow("Status:", completed ? "Naprawione" : "Zgłoszone"));

                if (description != null && !description.trim().isEmpty()) {
                    contentPanel.add(Box.createVerticalStrut(15));
                    JLabel descLabel = new JLabel("Opis:");
                    descLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
                    descLabel.setForeground(TEXT_PRIMARY);
                    contentPanel.add(descLabel);

                    JTextArea descArea = new JTextArea(description);
                    descArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                    descArea.setEditable(false);
                    descArea.setBackground(LIGHT_GREEN);
                    descArea.setLineWrap(true);
                    descArea.setWrapStyleWord(true);
                    descArea.setBorder(new EmptyBorder(10, 10, 10, 10));

                    JScrollPane descScroll = new JScrollPane(descArea);
                    descScroll.setPreferredSize(new Dimension(400, 80));
                    contentPanel.add(descScroll);
                }

                if (imageUrl != null && !imageUrl.trim().isEmpty()) {
                    contentPanel.add(Box.createVerticalStrut(15));

                    JLabel imageLabel = new JLabel();
                    imageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

                    try {
                        ImageIcon icon = new ImageIcon(imageUrl);
                        Image image = icon.getImage();

                        int maxWidth = 400;
                        int maxHeight = 300;

                        int width = image.getWidth(null);
                        int height = image.getHeight(null);

                        if (width > 0 && height > 0) {
                            double scale = Math.min((double) maxWidth / width, (double) maxHeight / height);
                            int scaledWidth = (int) (width * scale);
                            int scaledHeight = (int) (height * scale);

                            Image scaledImage = image.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH);
                            imageLabel.setIcon(new ImageIcon(scaledImage));
                        } else {
                            imageLabel.setText("Nie można załadować obrazu");
                        }

                    } catch (Exception e) {
                        imageLabel.setText("Błąd ładowania obrazu");
                        e.printStackTrace();
                    }

                    contentPanel.add(imageLabel);
                }

            }

        } catch (SQLException e) {
            e.printStackTrace();
            showErrorDialog("Błąd ładowania szczegółów: " + e.getMessage());
        }

        contentPanel.add(Box.createVerticalStrut(25));
        JButton closeButton = createModernButton("Zamknij", PRIMARY_COLOR);
        closeButton.addActionListener(e -> dialog.dispose());
        closeButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        contentPanel.add(closeButton);

        dialog.add(contentPanel);
        dialog.setVisible(true);
    }

    private JPanel createDetailRow(String label, String value) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 5));
        row.setBackground(CARD_BACKGROUND);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        JLabel labelComp = new JLabel(label);
        labelComp.setFont(new Font("Segoe UI", Font.BOLD, 14));
        labelComp.setForeground(TEXT_PRIMARY);
        labelComp.setPreferredSize(new Dimension(120, 20));

        JLabel valueComp = new JLabel(value);
        valueComp.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        valueComp.setForeground(TEXT_SECONDARY);

        row.add(labelComp);
        row.add(valueComp);
        return row;
    }

    private void showErrorDialog(String message) {
        JOptionPane.showMessageDialog(this, message, "Błąd", JOptionPane.ERROR_MESSAGE);
    }

    private void showSuccessDialog(String message) {
        JOptionPane.showMessageDialog(this, message, "Sukces", JOptionPane.INFORMATION_MESSAGE);
    }

    // Helper classes
    private static class ResidentInfo {
        final int userId;
        final String firstName;
        final String lastName;
        final int roomId;
        final String roomName;
        final String segmentName;
        final int floorNumber;

        public ResidentInfo(int userId, String firstName, String lastName, int roomId,
                            String roomName, String segmentName, int floorNumber) {
            this.userId = userId;
            this.firstName = firstName;
            this.lastName = lastName;
            this.roomId = roomId;
            this.roomName = roomName;
            this.segmentName = segmentName;
            this.floorNumber = floorNumber;
        }
    }

    private static class Room {
        private final int id;
        private final String name;
        private final String segment;
        private final int floor;
        private final String description;

        public Room(int id, String name, String segment, int floor, String description) {
            this.id = id;
            this.name = name;
            this.segment = segment;
            this.floor = floor;
            this.description = description;
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public String getSegment() { return segment; }
        public int getFloor() { return floor; }
        public String getDescription() { return description; }

        @Override
        public String toString() {
            return name + " (" + description + ")";
        }
    }
}