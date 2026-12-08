package view.customer;

import view.common.Ui;
import controller.AppContext;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.swing.*;
import model.Booking;
import model.Hall;
import model.Show;
import util.Check;
import util.Formats;

/** Interactive JButton seat matrix: green = available, red = reserved, blue = selected. */
public final class SeatSelectionView extends JDialog {
    private final AppContext app;
    private final Show show;
    private final Booking changing;   // null when making a new booking
    private final Set<String> selected = new LinkedHashSet<>();
    private final JPanel gridHolder = new JPanel(new GridBagLayout());
    private final JLabel summary = new JLabel();

    public SeatSelectionView(Window owner, AppContext app, Show show) {
        this(owner, app, show, null);
    }

    public static void changeSeat(Window owner, AppContext app, Booking booking) {
        new SeatSelectionView(owner, app, booking.getShow(), booking).setVisible(true);
    }

    private SeatSelectionView(Window owner, AppContext app, Show show, Booking changing) {
        super(owner, changing == null ? "Seat Selection" : "Change seat " + changing.getSeatNumber(),
                ModalityType.APPLICATION_MODAL);
        this.app = app;
        this.show = show;
        this.changing = changing;

        add(Ui.header(show.toString()), BorderLayout.NORTH);
        JPanel center = new JPanel(new BorderLayout());
        JLabel screen = new JLabel("S C R E E N", SwingConstants.CENTER);
        screen.setBorder(BorderFactory.createMatteBorder(0, 0, 4, 0, Ui.NAVY));
        center.add(screen, BorderLayout.NORTH);
        center.add(new JScrollPane(gridHolder), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout());
        south.add(Ui.row(legend("Available", Ui.GREEN), legend("Reserved", Ui.RED), legend("Selected", Ui.BLUE)),
                BorderLayout.NORTH);
        south.add(summary, BorderLayout.CENTER);
        south.add(Ui.row(Ui.button(changing == null ? "Reserve selected" : "Move to this seat", this::confirm),
                Ui.button("Close", this::dispose)), BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);

        buildGrid();
        pack();
        setSize(Math.min(Math.max(getWidth(), 560), 1000), Math.min(getHeight() + 20, 700));
        setLocationRelativeTo(owner);
    }

    private void buildGrid() {
        gridHolder.removeAll();
        boolean[][] seats = show.getHall().getSeatGrid();
        Set<String> taken = app.booking.takenSeats(show);
        selected.removeAll(taken);
        JPanel grid = new JPanel(new GridLayout(seats.length, seats[0].length));
        for (int r = 0; r < seats.length; r++) {
            for (int c = 0; c < seats[r].length; c++) {
                if (!seats[r][c]) {
                    grid.add(new JLabel());
                    continue;
                }
                String label = Hall.seatLabel(r, c);
                JButton seat = new JButton(label);
                if (taken.contains(label)) {
                    Ui.paintSeat(seat, Ui.RED);
                    seat.setToolTipText("Reserved");
                    seat.addActionListener(e -> Ui.info(this, "Seat " + label + " is already reserved."));
                } else {
                    Ui.paintSeat(seat, selected.contains(label) ? Ui.BLUE : Ui.GREEN);
                    seat.addActionListener(e -> toggle(seat, label));
                }
                grid.add(seat);
            }
        }
        gridHolder.add(grid);
        updateSummary();
        gridHolder.revalidate();
        gridHolder.repaint();
    }

    private void toggle(JButton seat, String label) {
        if (changing != null) {
            selected.clear();
            selected.add(label);
            buildGrid();
            return;
        }
        if (!selected.remove(label)) {
            selected.add(label);
        }
        Ui.paintSeat(seat, selected.contains(label) ? Ui.BLUE : Ui.GREEN);
        updateSummary();
    }

    private void updateSummary() {
        BigDecimal total = show.getPrice().multiply(BigDecimal.valueOf(selected.size()));
        summary.setText("  Selected: " + (selected.isEmpty() ? "none" : String.join(", ", selected))
                + (changing == null ? "    Total: " + Formats.money(total) : ""));
    }

    private void confirm() {
        List<Booking> created = new ArrayList<>();
        boolean ok = Ui.run(this, () -> {
            if (changing == null) {
                created.addAll(app.booking.reserve(show, new ArrayList<>(selected)));
            } else {
                Check.that(!selected.isEmpty(), "Select the new seat first.");
                app.booking.changeSeat(changing, selected.iterator().next());
            }
        });
        if (!ok) {
            buildGrid();
            return;
        }
        Window owner = getOwner();
        dispose();
        if (changing == null) {
            new PaymentDialog(owner, app, created).setVisible(true);
        } else {
            Ui.info(owner, "Seat changed.");
        }
    }

    private static JLabel legend(String text, Color color) {
        JLabel label = new JLabel(" " + text + " ");
        label.setOpaque(true);
        label.setBackground(color);
        label.setForeground(Color.WHITE);
        return label;
    }
}
