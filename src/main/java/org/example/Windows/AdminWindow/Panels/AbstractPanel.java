package org.example.Windows.AdminWindow.Panels;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public abstract class AbstractPanel<T> extends JPanel {

    protected JTable table;
    protected DefaultTableModel model;
    protected JButton addButton;
    protected JButton deleteButton;
    protected JButton refreshButton;

    // Kolory i fonty zgodne z AppWindow
    private static final Color PRIMARY_COLOR = new Color(74, 144, 226);
    private static final Color SUCCESS_COLOR = new Color(76, 175, 80);
    private static final Color WARNING_COLOR = new Color(255, 152, 0);
    private static final Color DANGER_COLOR = new Color(244, 67, 54);
    private static final Color LIGHT_GREEN = new Color(210, 232, 209);
    private static final Color CARD_BACKGROUND = Color.WHITE;
    private static final Color TEXT_PRIMARY = new Color(33, 37, 41);
    private static final Color TEXT_SECONDARY = new Color(108, 117, 125);
    private static final Color BORDER_COLOR = new Color(222, 226, 230);

    private static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 18);
    private static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);

    public AbstractPanel(String[] columnNames) {
        setLayout(new BorderLayout());
        setBackground(LIGHT_GREEN);
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // Tytuł
        JLabel headerLabel = new JLabel("Panel Administratora");
        headerLabel.setFont(FONT_HEADER);
        headerLabel.setForeground(TEXT_PRIMARY);
        headerLabel.setBorder(new EmptyBorder(0, 0, 15, 0));
        add(headerLabel, BorderLayout.NORTH);

        // Model i tabela
        model = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // wszystkie komórki tylko do odczytu
            }
        };

        table = new JTable(model);
        table.setFont(FONT_REGULAR);
        table.setRowHeight(45);  // większe niż wcześniej, jak w AppWindow
        table.setFillsViewportHeight(true);
        table.setForeground(TEXT_PRIMARY);
        table.setGridColor(BORDER_COLOR);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(new Color(PRIMARY_COLOR.getRed(), PRIMARY_COLOR.getGreen(), PRIMARY_COLOR.getBlue(), 20));
        table.setSelectionForeground(TEXT_PRIMARY);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_BOLD);
        header.setBackground(LIGHT_GREEN);
        header.setForeground(TEXT_PRIMARY);
        header.setBorder(new EmptyBorder(10, 10, 10, 10));
        header.setReorderingAllowed(false);

        // Stylowanie wierszy z naprzemiennym kolorem i czcionką
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component comp = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                comp.setFont(FONT_REGULAR);
                if (isSelected) {
                    comp.setBackground(tbl.getSelectionBackground());
                    comp.setForeground(tbl.getSelectionForeground());
                } else {
                    comp.setBackground(row % 2 == 0 ? CARD_BACKGROUND : LIGHT_GREEN);
                    comp.setForeground(TEXT_PRIMARY);
                }
                setBorder(new EmptyBorder(8, 12, 8, 12));
                return comp;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(null);
        scrollPane.setBackground(CARD_BACKGROUND);
        scrollPane.getViewport().setBackground(CARD_BACKGROUND);
        add(scrollPane, BorderLayout.CENTER);

        // Panel przycisków
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        buttonPanel.setBackground(LIGHT_GREEN);

        addButton = createModernButton("Dodaj", SUCCESS_COLOR);
        deleteButton = createModernButton("Usuń", DANGER_COLOR);
        refreshButton = createModernButton("Odśwież", PRIMARY_COLOR);

        buttonPanel.add(addButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(refreshButton);

        add(buttonPanel, BorderLayout.SOUTH);
    }

    protected JPanel createStyledForm(String[] labels, JComponent[] fields) {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new GridBagLayout());
        formPanel.setBackground(CARD_BACKGROUND);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            JLabel lbl = new JLabel(labels[i] + ":");
            lbl.setFont(FONT_REGULAR);
            lbl.setForeground(TEXT_SECONDARY);
            formPanel.add(lbl, gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            fields[i].setFont(FONT_REGULAR);
            formPanel.add(fields[i], gbc);
            gbc.weightx = 0;
        }

        return formPanel;
    }

    private JButton createModernButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(FONT_BOLD);
        button.setForeground(Color.WHITE);
        button.setBackground(bgColor);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setPreferredSize(new Dimension(150, 40));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Zaokrąglone rogi przez pusty border (można też dodać custom painting dla pełnego round)
        button.setBorder(new EmptyBorder(10, 20, 10, 20));

        // Efekt hover - przyciemnienie tła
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

        return button;
    }

    protected abstract void setupActions();
    protected abstract void refreshData();
}
