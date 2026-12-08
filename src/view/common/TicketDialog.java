package view.common;

import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.util.List;
import javax.swing.*;
import model.Ticket;
import util.Formats;

/** Digital ticket receipt with preview and printing. */
public final class TicketDialog {
    private TicketDialog() { }

    public static void show(Window owner, List<Ticket> tickets) {
        JDialog dialog = new JDialog(owner, "Ticket Receipt", Dialog.ModalityType.APPLICATION_MODAL);
        JTabbedPane pages = new JTabbedPane();
        tickets.forEach(t -> pages.addTab("Seat " + t.getSeatNumber(), new TicketView(t)));
        dialog.add(pages, BorderLayout.CENTER);
        dialog.add(Ui.row(
                Ui.button("Print", () -> print(dialog, (TicketView) pages.getSelectedComponent())),
                Ui.button("Close", dialog::dispose)), BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private static void print(Component parent, TicketView view) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable(view);
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException e) {
                JOptionPane.showMessageDialog(parent, "Printing failed: " + e.getMessage());
            }
        }
    }

    /** The same drawing code is used on screen and on paper. */
    static class TicketView extends JPanel implements Printable {
        private final Ticket ticket;

        TicketView(Ticket ticket) {
            this.ticket = ticket;
            setPreferredSize(new Dimension(380, 340));
            setBackground(Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            draw((Graphics2D) g.create());
        }

        private void draw(Graphics2D g) {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.BLACK);
            g.drawRect(10, 10, 360, 315);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
            g.drawString("CINEMA TICKET", 100, 42);
            g.drawLine(25, 56, 355, 56);
            String[][] lines = {
                {"Ticket ID", ticket.getTicketId()}, {"Booking ID", ticket.getBookingId()},
                {"Movie", ticket.getMovieTitle()}, {"Hall", ticket.getHallName()},
                {"Show time", Formats.dateTime(ticket.getShowTime())}, {"Seat", ticket.getSeatNumber()},
                {"Price", Formats.money(ticket.getPrice())}};
            int y = 82;
            for (String[] line : lines) {
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
                g.drawString(line[0], 30, y);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
                g.drawString(line[1], 130, y);
                y += 24;
            }
            // Decorative bars derived from the ticket id; not a scannable barcode.
            int x = 70;
            for (char c : (ticket.getTicketId() + ticket.getBookingId() + ticket.getTicketId()).toCharArray()) {
                int width = 1 + c % 4;
                if (x + width > 310) {
                    break;
                }
                g.fillRect(x, 255, width, 45);
                x += width + 3;
            }
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            g.drawString(ticket.getTicketId(), 165, 316);
            g.dispose();
        }

        @Override
        public int print(Graphics graphics, PageFormat format, int page) {
            if (page > 0) {
                return NO_SUCH_PAGE;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(format.getImageableX(), format.getImageableY());
            draw(g);
            return PAGE_EXISTS;
        }
    }
}
