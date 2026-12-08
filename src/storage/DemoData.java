package storage;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import model.*;
import util.Passwords;

/** Sample accounts, movies, shows and sales so every screen has content on first run. */
public final class DemoData {
    private DemoData() { }

    public static void seed(DataStore store, LocalDateTime now) {
        addUser(store, new Admin(store.nextId("U"), "admin", "System Admin", "admin@cinema.test",
                Passwords.hash("admin123".toCharArray())));
        Customer sara = new Customer(store.nextId("U"), "sara", "Sara Ahmed", "sara@cinema.test",
                Passwords.hash("sara123".toCharArray()));
        addUser(store, sara);

        Movie space = movie(store, "Beyond the Stars", 140, "Sci-Fi");
        Movie comedy = movie(store, "Cairo Nights", 105, "Comedy");
        Movie action = movie(store, "Last Mission", 120, "Action");

        Hall one = hall(store, "Hall 1", 8, 10);
        Hall two = hall(store, "VIP Hall", 5, 8);

        LocalDateTime today = now.truncatedTo(ChronoUnit.DAYS);
        // Starts soon: lets you try ticket check-in immediately.
        show(store, comedy, two, now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(45), "150");
        show(store, space, one, today.plusDays(1).withHour(18), "120");
        show(store, action, one, today.plusDays(1).withHour(21).withMinute(30), "100");
        show(store, comedy, two, today.plusDays(2).withHour(20), "150");
        show(store, space, one, today.plusDays(4).withHour(19), "120");

        // Past screenings with sales, for the reports.
        Show pastSpace = show(store, space, one, today.minusDays(3).withHour(18), "120");
        Show pastAction = show(store, action, one, today.minusDays(2).withHour(18), "100");
        Show pastComedy = show(store, comedy, two, today.minusDays(1).withHour(20), "150");
        sell(store, pastSpace, sara, "C4", "C5", "C6", "D4", "D5");
        sell(store, pastAction, sara, "B2", "B3");
        sell(store, pastComedy, sara, "A1", "A2", "A3");
        store.save();
    }

    private static void addUser(DataStore store, User user) {
        store.users().put(user.getId(), user);
    }

    private static Movie movie(DataStore store, String title, int minutes, String genre) {
        Movie movie = new Movie(store.nextId("M"), title, minutes, genre);
        store.movies().put(movie.getId(), movie);
        return movie;
    }

    private static Hall hall(DataStore store, String name, int rows, int cols) {
        Hall hall = new Hall(store.nextId("H"), name, Hall.fullGrid(rows, cols));
        store.halls().put(hall.getId(), hall);
        return hall;
    }

    private static Show show(DataStore store, Movie movie, Hall hall, LocalDateTime at, String price) {
        Show show = new Show(store.nextId("S"), movie, hall, at, new BigDecimal(price));
        store.shows().put(show.getId(), show);
        return show;
    }

    private static void sell(DataStore store, Show show, Customer customer, String... seats) {
        LocalDateTime paidAt = show.getDateTime().minusHours(3);
        for (String seat : seats) {
            Booking booking = new Booking(store.nextId("B"), show, customer, seat, BookingStatus.USED, paidAt,
                    show.getPrice());
            store.bookings().put(booking.getBookingId(), booking);
            Payment payment = new Payment(store.nextId("P"), booking.getBookingId(), show.getPrice(),
                    PaymentStatus.COMPLETED, paidAt, "Cash");
            store.payments().put(payment.getPaymentId(), payment);
            Ticket ticket = new Ticket(store.nextId("T"), booking.getBookingId(), show.getMovie().getTitle(),
                    show.getHall().getName(), show.getDateTime(), seat, show.getPrice());
            store.tickets().put(ticket.getTicketId(), ticket);
        }
    }
}
