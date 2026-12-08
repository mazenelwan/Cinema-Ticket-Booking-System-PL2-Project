package view.admin;

import view.common.Refreshable;
import view.common.Ui;
import controller.AppContext;
import controller.CinemaManager;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import model.Hall;
import util.Check;

/** Hall setup: size the 2D seat array and click cells to create aisles. */
public final class HallPanel extends JPanel implements Refreshable {
    private final AppContext app;
    private final JTable table = Ui.table("ID", "Name", "Rows", "Columns", "Capacity");
    private final JTextField name = new JTextField(12);
    private final JSpinner rows = new JSpinner(new SpinnerNumberModel(8, 1, CinemaManager.MAX_ROWS, 1));
    private final JSpinner cols = new JSpinner(new SpinnerNumberModel(10, 1, CinemaManager.MAX_COLUMNS, 1));
    private final JPanel preview = new JPanel();
    private final JLabel capacity = new JLabel();
    private List<Hall> halls = new ArrayList<>();
    private boolean[][] grid = Hall.fullGrid(8, 10);

    HallPanel(AppContext app) {
        super(new BorderLayout(8, 8));
        this.app = app;
        JScrollPane list = new JScrollPane(table);
        list.setPreferredSize(new Dimension(380, 400));
        add(list, BorderLayout.WEST);

        JPanel editor = new JPanel(new BorderLayout());
        editor.add(Ui.row(new JLabel("Name"), name, new JLabel("Rows"), rows, new JLabel("Columns"), cols,
                Ui.button("Build grid", this::buildGrid)), BorderLayout.NORTH);
        editor.add(new JScrollPane(preview), BorderLayout.CENTER);
        editor.add(Ui.row(capacity,
                Ui.button("Add hall", () -> change(() -> app.cinema.addHall(name.getText(), grid))),
                Ui.button("Update", () -> change(() -> app.cinema.updateHall(
                        Ui.requireSelected(table, halls), name.getText(), grid))),
                Ui.button("Delete", this::delete)), BorderLayout.SOUTH);
        add(editor, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            Hall hall = Ui.selected(table, halls);
            if (hall != null) {
                name.setText(hall.getName());
                rows.setValue(hall.getRows());
                cols.setValue(hall.getColumns());
                grid = hall.getSeatGrid();
                drawGrid();
            }
        });
        drawGrid();
        refresh();
    }

    private void buildGrid() {
        Ui.run(this, () -> {
            try {
                rows.commitEdit();
                cols.commitEdit();
            } catch (java.text.ParseException e) {
                Check.that(false, "Rows and columns must be whole numbers.");
            }
            grid = Hall.fullGrid((Integer) rows.getValue(), (Integer) cols.getValue());
            drawGrid();
        });
    }

    private void drawGrid() {
        preview.removeAll();
        JPanel cells = new JPanel(new GridLayout(grid.length, grid[0].length));
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < grid[r].length; c++) {
                final int row = r;
                final int col = c;
                JButton cell = new JButton(Hall.seatLabel(r, c));
                Ui.paintSeat(cell, grid[r][c] ? Ui.GREEN : Ui.GREY);
                cell.addActionListener(e -> {
                    grid[row][col] = !grid[row][col];
                    Ui.paintSeat(cell, grid[row][col] ? Ui.GREEN : Ui.GREY);
                    updateCapacity();
                });
                cells.add(cell);
            }
        }
        preview.add(cells);
        updateCapacity();
        preview.revalidate();
        preview.repaint();
    }

    private void updateCapacity() {
        int count = 0;
        for (boolean[] row : grid) {
            for (boolean seat : row) {
                count += seat ? 1 : 0;
            }
        }
        capacity.setText("Capacity: " + count + " (click a cell to toggle a seat)");
    }

    private void delete() {
        Ui.run(this, () -> {
            Hall hall = Ui.requireSelected(table, halls);
            if (Ui.confirm(this, "Delete " + hall.getName() + "?")) {
                app.cinema.deleteHall(hall);
                refresh();
            }
        });
    }

    private void change(Runnable action) {
        if (Ui.run(this, action)) {
            name.setText("");
            refresh();
        }
    }

    @Override
    public void refresh() {
        halls = app.cinema.halls();
        Ui.fill(table, halls, h -> new Object[] {
                h.getId(), h.getName(), h.getRows(), h.getColumns(), h.getTotalSeats()});
    }
}
