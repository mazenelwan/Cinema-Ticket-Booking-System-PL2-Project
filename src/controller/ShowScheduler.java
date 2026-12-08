package controller;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import model.*;
import storage.DataStore;
import util.Check;

/** Creates, edits and prices screenings, preventing hall clashes. */
public class ShowScheduler {
    /** Minutes reserved after each show for cleaning the hall. */
    public static final int CLEANING_MINUTES = 15;

    private static final BigDecimal MAX_PRICE = new BigDecimal("100000");

    private final DataStore store;
    private final AuthManager auth;
    private final Clock clock;

    public ShowScheduler(DataStore store, AuthManager auth, Clock clock) {
        this.store = store;
        this.auth = auth;
        this.clock = clock;
    }

    public List<Show> allShows() {
        return store.shows().values().stream()
                .sorted(Comparator.comparing(Show::getDateTime))
                .collect(Collectors.toList());
    }

    /** Shows that have not started yet: the ones that can be booked. */
    public List<Show> upcomingShows() {
        LocalDateTime now = LocalDateTime.now(clock);
        return allShows().stream().filter(s -> s.getDateTime().isAfter(now)).collect(Collectors.toList());
    }

    public List<Show> showsOn(LocalDate date) {
        return allShows().stream()
                .filter(s -> s.getDateTime().toLocalDate().equals(date))
                .collect(Collectors.toList());
    }

    public Show schedule(Movie movie, Hall hall, LocalDateTime dateTime, BigDecimal price) {
        auth.require(Permission.SCHEDULE_SHOWS);
        validate(movie, hall, dateTime, price);
        Show show = new Show(store.nextId("S"), movie, hall, dateTime, price);
        checkClash(show, null);
        store.shows().put(show.getId(), show);
        store.save();
        return show;
    }

    /** Once seats are held only the price may change; existing bookings keep their old price. */
    public void update(Show show, Movie movie, Hall hall, LocalDateTime dateTime, BigDecimal price) {
        auth.require(Permission.SCHEDULE_SHOWS);
        Check.that(show.getDateTime().isAfter(LocalDateTime.now(clock)), "A started show cannot be edited.");
        validate(movie, hall, dateTime, price);
        boolean moved = show.getMovie() != movie || show.getHall() != hall || !show.getDateTime().equals(dateTime);
        boolean booked = store.bookings().values().stream()
                .anyMatch(b -> b.getShow() == show && b.getStatus().holdsSeat());
        boolean history = store.bookings().values().stream().anyMatch(b -> b.getShow() == show);
        Check.that(!moved || !booked, "This show has bookings: only the price can be changed.");
        Check.that(!history || show.getHall() == hall && show.getMovie() == movie,
                "This show has booking history: its movie and hall are fixed.");
        checkClash(new Show(show.getId(), movie, hall, dateTime, price), show);
        show.setMovie(movie);
        show.setHall(hall);
        show.setDateTime(dateTime);
        show.setPrice(price);
        if (!history) {
            show.setAvailableSeats(hall.getTotalSeats());
        }
        store.save();
    }

    public void delete(Show show) {
        auth.require(Permission.SCHEDULE_SHOWS);
        Check.that(store.bookings().values().stream().noneMatch(b -> b.getShow() == show),
                "This show has booking records and is kept for reports.");
        store.shows().remove(show.getId());
        store.save();
    }

    /** Two shows clash when they share a hall and their time slots (plus cleaning) intersect. */
    static boolean overlaps(Show a, Show b) {
        return a.getHall() == b.getHall()
                && a.getDateTime().isBefore(b.getEndTime().plusMinutes(CLEANING_MINUTES))
                && b.getDateTime().isBefore(a.getEndTime().plusMinutes(CLEANING_MINUTES));
    }

    private void validate(Movie movie, Hall hall, LocalDateTime dateTime, BigDecimal price) {
        Check.that(movie != null, "Choose a movie.");
        Check.that(hall != null, "Choose a hall.");
        Check.that(dateTime != null && dateTime.isAfter(LocalDateTime.now(clock)),
                "The show time must be in the future.");
        Check.that(price != null && price.signum() > 0 && price.compareTo(MAX_PRICE) <= 0,
                "Ticket price must be between 0.01 and " + MAX_PRICE + ".");
    }

    private void checkClash(Show candidate, Show replaced) {
        for (Show other : store.shows().values()) {
            Check.that(other == replaced || !overlaps(candidate, other), "Hall clash with: " + other);
        }
    }
}
