package view.common;

import view.customer.PaymentDialog;
import view.customer.SeatSelectionView;
import controller.AppContext;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import model.Booking;
import model.BookingStatus;
import model.Role;
import util.Formats;
import util.ValidationException;

/** Booking list. Customers pay, modify and view tickets; admins cancel and check in. */
public final class BookingsPanel extends JPanel implements Refreshable {
    private final AppContext app;
    private final JTable table = Ui.table("Booking", "Customer", "Movie", "Show time", "Hall", "Seat", "Price", "Status");
    private List<Booking> bookings = new ArrayList<>();

    public BookingsPanel(AppContext app) {
        super(new BorderLayout(8, 8));
        this.app = app;
        add(new JScrollPane(table), BorderLayout.CENTER);
        boolean admin = app.auth.requireLogin().getRole() == Role.ADMIN;

        JPanel actions = Ui.row(
                Ui.button("View ticket", () -> act(() -> {
                    Booking booking = Ui.requireSelected(table, bookings);
                    TicketDialog.show(owner(), List.of(app.booking.ticketFor(booking)));
                })),
                Ui.button("Cancel booking", () -> act(() -> {
                    Booking booking = Ui.requireSelected(table, bookings);
                    if (Ui.confirm(this, "Cancel " + booking.getBookingId() + "? Paid amounts are refunded.")) {
                        app.booking.cancel(booking);
                    }
                })));
        if (admin) {
            JTextField ticketId = new JTextField(10);
            actions.add(new JLabel("Ticket ID"));
            actions.add(ticketId);
            actions.add(Ui.button("Check in", () -> act(() -> {
                Booking used = app.booking.checkIn(ticketId.getText());
                ticketId.setText("");
                Ui.info(this, "Welcome " + used.getCustomer().getName() + ", seat " + used.getSeatNumber() + ".");
            })));
        } else {
            actions.add(Ui.button("Pay now", () -> act(this::pay)));
            actions.add(Ui.button("Change seat", () -> act(this::changeSeat)));
        }
        add(actions, BorderLayout.SOUTH);
        refresh();
    }

    private void pay() {
        Booking booking = Ui.requireSelected(table, bookings);
        if (booking.getStatus() != BookingStatus.RESERVED) {
            throw new ValidationException("Only RESERVED bookings can be paid.");
        }
        new PaymentDialog(owner(), app, List.of(booking)).setVisible(true);
    }

    private void changeSeat() {
        Booking booking = Ui.requireSelected(table, bookings);
        if (!booking.getStatus().holdsSeat() || booking.getStatus() == BookingStatus.USED) {
            throw new ValidationException("This booking cannot be changed.");
        }
        SeatSelectionView.changeSeat(owner(), app, booking);
    }

    private Window owner() {
        return SwingUtilities.getWindowAncestor(this);
    }

    /** Runs an action and always reloads, so the table never shows stale statuses. */
    private void act(Runnable action) {
        Ui.run(this, action);
        refresh();
    }

    @Override
    public void refresh() {
        bookings = app.booking.visibleBookings();
        Ui.fill(table, bookings, b -> new Object[] {b.getBookingId(), b.getCustomer().getName(),
                b.getShow().getMovie().getTitle(), Formats.dateTime(b.getShow().getDateTime()),
                b.getShow().getHall().getName(), b.getSeatNumber(), Formats.money(b.getPrice()),
                b.getStatus()});
    }
}
