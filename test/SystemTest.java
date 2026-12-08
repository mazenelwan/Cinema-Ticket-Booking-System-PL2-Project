import controller.AppContext;
import controller.ReportGenerator.GroupBy;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import model.*;
import storage.DataStore;
import storage.DemoData;
import util.ValidationException;

/** Business-rule and persistence tests with no external library. */
public class SystemTest {
    private static int passed;
    private static int failed;

    /** A clock the tests can move forward. */
    static final class TestClock extends Clock {
        Instant instant = Instant.parse("2026-12-08T12:00:00Z");

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instant; }
        void advance(Duration d) { instant = instant.plus(d); }
    }

    private static void check(boolean condition, String name) {
        if (condition) {
            passed++;
        } else {
            failed++;
        }
        System.out.println((condition ? "PASS  " : "FAIL  ") + name);
    }

    private static void rejected(Runnable action, String name) {
        try {
            action.run();
            check(false, name);
        } catch (ValidationException e) {
            check(true, name);
        }
    }

    public static void main(String[] args) throws IOException {
        Path folder = Files.createTempDirectory("cinema-test");
        try {
            run(folder);
        } finally {
            try (Stream<Path> files = Files.walk(folder)) {
                files.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
        }
        System.out.println("\n" + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void run(Path folder) throws IOException {
        TestClock clock = new TestClock();
        LocalDateTime now = LocalDateTime.now(clock);
        DataStore store = new DataStore(folder);
        DemoData.seed(store, now);
        AppContext app = new AppContext(store, clock);

        // Phase 1: authentication and roles
        rejected(() -> app.auth.login("admin", "wrong".toCharArray()), "wrong password rejected");
        rejected(() -> app.cinema.addMovie("X", 90, "Y"), "anonymous user cannot manage movies");
        app.auth.register("omar", "Omar", "omar@test.com", "secret1".toCharArray());
        rejected(() -> app.auth.register("OMAR", "O", "o2@test.com", "secret1".toCharArray()), "duplicate username");
        rejected(() -> app.auth.register("omar2", "O", "omar@test.com", "secret1".toCharArray()), "duplicate email");
        rejected(() -> app.auth.register("abc", "A", "bad-mail", "secret1".toCharArray()), "invalid email");
        rejected(() -> app.auth.register("abc", "A", "a@test.com", "123".toCharArray()), "short password");
        app.auth.login("omar", "secret1".toCharArray());
        String id = app.auth.getCurrentUser().getId();
        app.auth.updateProfile("Omar Ali", "omar.ali@test.com", new char[0], new char[0]);
        check(app.auth.getCurrentUser().getId().equals(id), "profile update keeps the ID");
        rejected(() -> app.auth.updateProfile("O", "o@test.com", "bad".toCharArray(), "newpass1".toCharArray()),
                "password change needs the current password");
        rejected(() -> app.cinema.addMovie("X", 90, "Y"), "customer cannot manage movies");
        rejected(() -> app.reports.revenue(null, null), "customer cannot view reports");
        app.auth.logout();

        // Phases 2 and 3: inventory and scheduling
        app.auth.login("admin", "admin123".toCharArray());
        Movie movie = app.cinema.addMovie("Test Film", 100, "Drama");
        check(app.cinema.searchMovies("test").contains(movie), "movie search");
        rejected(() -> app.cinema.addMovie(" ", 100, "Drama"), "blank title");
        rejected(() -> app.cinema.addMovie("A", 0, "Drama"), "zero duration");
        boolean[][] grid = Hall.fullGrid(3, 4);
        grid[0][0] = false;
        Hall hall = app.cinema.addHall("Test Hall", grid);
        check(hall.getTotalSeats() == 11 && !hall.hasSeat("A1"), "2D seat array capacity with a gap");
        rejected(() -> app.cinema.addHall("test hall", Hall.fullGrid(1, 1)), "duplicate hall name");
        rejected(() -> app.cinema.addHall("Empty", new boolean[2][2]), "hall without seats");

        LocalDateTime start = now.plusDays(10);
        BigDecimal price = new BigDecimal("80");
        Show show = app.scheduler.schedule(movie, hall, start, price);
        rejected(() -> app.scheduler.schedule(movie, hall, start.plusMinutes(60), price), "overlapping show");
        rejected(() -> app.scheduler.schedule(movie, hall, start.plusMinutes(114), price), "cleaning gap enforced");
        Show later = app.scheduler.schedule(movie, hall, start.plusMinutes(115), price);
        check(later != null, "show allowed right after cleaning gap");
        rejected(() -> app.cinema.updateMovie(movie, "Test Film", 200, "Drama"), "longer duration causing overlap");
        check(movie.getDuration() == 100, "rejected duration change is rolled back");
        rejected(() -> app.scheduler.schedule(movie, hall, now.minusHours(1), price), "show in the past");
        rejected(() -> app.scheduler.schedule(movie, hall, start.plusDays(1), BigDecimal.ZERO), "zero price");
        rejected(() -> app.scheduler.schedule(movie, hall, start.plusDays(1), new BigDecimal("1e999999")), "huge price");
        rejected(() -> app.cinema.deleteMovie(movie), "delete movie with shows");
        rejected(() -> app.cinema.deleteHall(hall), "delete hall with shows");
        rejected(() -> app.cinema.updateHall(hall, "Test Hall", Hall.fullGrid(2, 2)), "resize hall with shows");
        rejected(() -> app.booking.reserve(show, List.of("A2")), "admin cannot book");
        app.auth.logout();

        // Phases 4 and 5: booking, payment, tickets
        app.auth.login("omar", "secret1".toCharArray());
        List<Booking> mine = app.booking.reserve(show, List.of("A2", "A3"));
        check(mine.size() == 2 && show.getAvailableSeats() == 9, "reserve updates available seats");
        rejected(() -> app.booking.reserve(show, List.of("A2")), "DOUBLE BOOKING rejected");
        rejected(() -> app.booking.reserve(show, List.of("B1", "A3")), "mixed free/taken selection rejected");
        check(!app.booking.takenSeats(show).contains("B1"), "nothing reserved after a rejected selection");
        rejected(() -> app.booking.reserve(show, List.of("A1")), "gap cell is not a seat");
        rejected(() -> app.booking.reserve(show, List.of("Z9")), "unknown seat");
        rejected(() -> app.booking.reserve(show, List.of()), "empty selection");

        app.auth.logout();
        app.auth.login("sara", "sara123".toCharArray());
        rejected(() -> app.booking.reserve(show, List.of("A2")), "second customer cannot take the seat");
        rejected(() -> app.booking.cancel(mine.get(0)), "cannot cancel another customer's booking");
        rejected(() -> app.booking.pay(mine, new CashPayment()), "cannot pay another customer's booking");
        app.auth.logout();

        // Price change keeps the price of existing reservations
        app.auth.login("admin", "admin123".toCharArray());
        app.scheduler.update(show, movie, hall, start, new BigDecimal("200"));
        rejected(() -> app.scheduler.update(show, movie, hall, start.plusDays(1), price), "cannot move a booked show");
        app.auth.logout();

        app.auth.login("omar", "secret1".toCharArray());
        rejected(() -> app.booking.pay(mine, new CardPayment("123")), "invalid card");
        check(mine.get(0).getStatus() == BookingStatus.RESERVED, "failed payment keeps RESERVED");
        List<Ticket> tickets = app.booking.pay(mine, new CardPayment("4111 1111 1111 1111"));
        check(tickets.size() == 2 && !tickets.get(0).getTicketId().equals(tickets.get(1).getTicketId()),
                "unique ticket IDs");
        check(tickets.get(0).getPrice().compareTo(price) == 0, "price locked at reservation");
        rejected(() -> app.booking.pay(mine, new CashPayment()), "double payment rejected");
        Booking first = mine.get(0);
        app.booking.changeSeat(first, "C4");
        check(app.booking.ticketFor(first).getSeatNumber().equals("C4")
                && !app.booking.takenSeats(show).contains("A2"), "seat change reissues ticket and frees seat");
        rejected(() -> app.booking.changeSeat(first, "A3"), "cannot move onto a taken seat");
        app.booking.cancel(mine.get(1));
        check(!app.booking.takenSeats(show).contains("A3"), "cancel frees the seat");
        rejected(() -> app.booking.cancel(mine.get(1)), "double cancel rejected");
        rejected(() -> app.booking.ticketFor(mine.get(1)), "cancelled booking has no valid ticket");
        Booking unpaid = app.booking.reserve(show, List.of("B2")).get(0);
        String ticketId = app.booking.ticketFor(first).getTicketId();
        app.auth.logout();

        // Phase 6: reports (payments are dated today by the test clock)
        app.auth.login("admin", "admin123".toCharArray());
        check(app.reports.revenue(now.toLocalDate(), now.toLocalDate()).compareTo(price) == 0,
                "revenue excludes refunds and unpaid bookings");
        check(app.reports.revenue(null, null).compareTo(new BigDecimal("1330")) == 0, "all-time revenue");
        check(app.reports.popularMovies(null, null).get(0).label.equals("Beyond the Stars"), "popularity ranking");
        for (GroupBy g : GroupBy.values()) {
            check(!app.reports.salesReport(g, null, null).isEmpty(), "report grouped by " + g);
        }
        rejected(() -> app.reports.revenue(now.toLocalDate(), now.toLocalDate().minusDays(1)), "reversed period");
        rejected(() -> app.booking.checkIn(ticketId), "check-in too early");
        rejected(() -> app.booking.checkIn("T-0"), "unknown ticket");

        // Persistence: close, reopen and compare
        store.close();
        DataStore reopened = new DataStore(folder);
        AppContext again = new AppContext(reopened, clock);
        Booking restored = reopened.bookings().get(first.getBookingId());
        check(restored.getSeatNumber().equals("C4") && restored.getStatus() == BookingStatus.PAID
                && restored.getPrice().compareTo(price) == 0, "booking restored from JSON");
        check(reopened.shows().get(show.getId()).getAvailableSeats() == 9, "available seats restored");
        check(!reopened.halls().get(hall.getId()).hasSeat("A1"), "hall layout restored");
        check(reopened.tickets().containsKey(ticketId), "ticket restored");
        again.auth.login("omar", "secret1".toCharArray());
        Show restoredShow = reopened.shows().get(show.getId());
        rejected(() -> again.booking.reserve(restoredShow, List.of("C4")), "double booking blocked after restart");
        check(!reopened.nextId("B").equals(unpaid.getBookingId()), "id counter restored");
        boolean locked = false;
        try {
            new DataStore(folder);
        } catch (IllegalStateException e) {
            locked = true;
        }
        check(locked, "second instance is refused");
        again.auth.logout();

        // Time-based rules
        clock.advance(Duration.between(now, start.minusMinutes(30)));
        again.auth.login("omar", "secret1".toCharArray());
        rejected(() -> again.booking.cancel(restored), "cancel closed within 1 hour");
        again.auth.logout();
        again.auth.login("admin", "admin123".toCharArray());
        check(again.booking.checkIn(ticketId).getStatus() == BookingStatus.USED, "check-in marks USED");
        rejected(() -> again.booking.checkIn(ticketId), "ticket cannot be used twice");
        clock.advance(Duration.ofHours(1));
        again.booking.releaseExpired();
        check(reopened.bookings().get(unpaid.getBookingId()).getStatus() == BookingStatus.CANCELLED,
                "unpaid reservation expires at show time");
        again.auth.logout();
        again.auth.login("omar", "secret1".toCharArray());
        rejected(() -> again.booking.reserve(restoredShow, List.of("B3")), "cannot book a started show");
        reopened.close();

        String json = new String(Files.readAllBytes(folder.resolve("cinema.json")), "UTF-8");
        check(!json.contains("secret1") && !json.contains("4111111111111111"), "no plain password or card number saved");

        // A damaged file must not be overwritten
        Files.write(folder.resolve("cinema.json"), "{broken".getBytes("UTF-8"));
        boolean refused = false;
        try {
            new DataStore(folder);
        } catch (RuntimeException e) {
            refused = true;
        }
        check(refused && Files.size(folder.resolve("cinema.json")) == 7, "damaged file reported, not overwritten");
    }
}
