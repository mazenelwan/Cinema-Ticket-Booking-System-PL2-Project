package view.customer;

import view.common.TicketDialog;
import view.common.Ui;
import controller.AppContext;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import model.*;
import util.Formats;

/** Records payment for reserved bookings, then shows the tickets. */
public final class PaymentDialog extends JDialog {
    public PaymentDialog(Window owner, AppContext app, List<Booking> bookings) {
        super(owner, "Payment", ModalityType.APPLICATION_MODAL);
        Show show = bookings.get(0).getShow();
        StringBuilder seats = new StringBuilder();
        BigDecimal total = BigDecimal.ZERO;
        for (Booking booking : bookings) {
            seats.append(seats.length() == 0 ? "" : ", ").append(booking.getSeatNumber());
            total = total.add(booking.getPrice());
        }

        JComboBox<String> method = new JComboBox<>(new String[] {"Cash", "Card"});
        JTextField card = new JTextField(18);
        card.setEnabled(false);
        method.addActionListener(e -> card.setEnabled(method.getSelectedIndex() == 1));

        add(Ui.header("Total: " + Formats.money(total)), BorderLayout.NORTH);
        add(Ui.form("Movie", new JLabel(show.getMovie().getTitle()),
                "Show time", new JLabel(Formats.dateTime(show.getDateTime())),
                "Seats", new JLabel("<html><body style='width:220px'>" + seats + "</body></html>"),
                "Method", method, "Card number (demo only)", card), BorderLayout.CENTER);

        JButton pay = Ui.button("Confirm payment", () -> {
            PaymentMethod chosen = method.getSelectedIndex() == 1
                    ? new CardPayment(card.getText()) : new CashPayment();
            List<Ticket> tickets = new ArrayList<>();
            if (Ui.run(this, () -> tickets.addAll(app.booking.pay(bookings, chosen)))) {
                dispose();
                TicketDialog.show(owner, tickets);
            }
        });
        add(Ui.row(pay, Ui.button("Pay later", () -> {
            Ui.info(this, "Seats stay RESERVED. Pay from 'My Bookings' before the show starts.");
            dispose();
        })), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }
}
