package view.common;

import java.awt.*;
import java.io.UncheckedIOException;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import util.ValidationException;

/** Shared look, widgets and error handling for all screens. */
public final class Ui {
    public static final Color NAVY = new Color(30, 52, 77);
    public static final Color BLUE = new Color(41, 105, 160);
    public static final Color GREEN = new Color(56, 155, 90);
    public static final Color RED = new Color(205, 70, 60);
    public static final Color GREY = new Color(210, 214, 220);

    private Ui() { }

    /** Runs a user action and turns errors into dialogs. Returns true on success. */
    public static boolean run(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (ValidationException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Cannot continue", JOptionPane.WARNING_MESSAGE);
        } catch (UncheckedIOException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage() + "\nPlease restart the application.",
                    "Storage error", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message);
    }

    public static boolean confirm(Component parent, String question) {
        return JOptionPane.showConfirmDialog(parent, question, "Confirm", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    public static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> action.run());
        return button;
    }

    /** A read-only, sortable table. */
    public static JTable table(String... columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    public static <T> void fill(JTable table, List<T> items, java.util.function.Function<T, Object[]> row) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        items.forEach(item -> model.addRow(row.apply(item)));
    }

    /** The item behind the selected row, or null. Works with sorted tables. */
    public static <T> T selected(JTable table, List<T> items) {
        int row = table.getSelectedRow();
        return row < 0 ? null : items.get(table.convertRowIndexToModel(row));
    }

    public static <T> T requireSelected(JTable table, List<T> items) {
        T item = selected(table, items);
        if (item == null) {
            throw new ValidationException("Select a row in the table first.");
        }
        return item;
    }

    public static JPanel row(JComponent... items) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        for (JComponent item : items) {
            panel.add(item);
        }
        return panel;
    }

    /** Two-column form: label on the left, field on the right. */
    public static JPanel form(Object... labelFieldPairs) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < labelFieldPairs.length; i += 2) {
            c.gridy = i / 2;
            c.gridx = 0;
            c.weightx = 0;
            panel.add(new JLabel((String) labelFieldPairs[i]), c);
            c.gridx = 1;
            c.weightx = 1;
            panel.add((Component) labelFieldPairs[i + 1], c);
        }
        return panel;
    }

    public static JPanel header(String title, JButton... actions) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JLabel label = new JLabel(title);
        label.setForeground(Color.WHITE);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 18f));
        header.add(label, BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        for (JButton action : actions) {
            right.add(action);
        }
        header.add(right, BorderLayout.EAST);
        return header;
    }

    /** A flat coloured button whose colour shows on every platform. */
    public static void paintSeat(AbstractButton button, Color color) {
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        button.setOpaque(true);
        button.setBackground(color);
        button.setForeground(color == GREY ? Color.DARK_GRAY : Color.WHITE);
        button.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(46, 34));
        button.setMargin(new Insets(0, 0, 0, 0));
    }
}
