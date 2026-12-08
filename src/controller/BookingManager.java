package controller;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import model.*;
import storage.DataStore;
import util.Check;

/**
 * Seat reservation, payment, ticket generation, cancellation and check-in.
 * Mutating methods are synchronized so that check-then-reserve is atomic.
 */
public final class BookingManager {
    /** Cancelling or changing a seat closes this long before the show starts. */
    public static final Duration CHANGE_CUTOFF = Duration.ofHours(1);
    /** Ticket check-in opens this long before the show starts. */
    public static final Duration CHECK_IN_OPENS = Duration.ofHours(1);

    private final DataStore store;
    private final AuthManager auth;
    private final Clock clock;

    public BookingManager(DataStore store, AuthManager auth, Clock clock) {
        this.store = store;
        this.auth = auth;
        this.clock = clock;
        releaseExpired();
    }

    public Set<String> takenSeats(Show show) {
        return store.bookings().values().stream()
                .filter(b -> b.getShow() == show && b.getStatus().holdsSeat())
                .map(Booking::getSeatNumber)
                .collect(Collectors.toSet());
    }

    /** All-or-nothing: if any seat is invalid or taken, nothing is reserved. */
    public synchronized List<Booking> reserve(Show show, List<String> seats) {
        Customer customer = (Customer) auth.require(Permission.BOOK_TICKETS);
        releaseExpired();
        Check.that(show != null && store.shows().get(show.getId()) == show, "This show no longer exists.");
        Check.that(show.getDateTime().isAfter(now()), "This show has already started.");
        Check.that(seats != null && !seats.isEmpty(), "Select at least one seat.");
        Set<String> wanted = new LinkedHashSet<>(seats);
        Set<String> taken = takenSeats(show);
        for (String seat : wanted) {
            Check.that(show.getHall().hasSeat(seat), "Seat " + seat + " does not exist in this hall.");
            Check.that(!taken.contains(seat), "Seat " + seat + " is already reserved.");
        }
        List<Booking> created = new ArrayList<>();
        for (String seat : wanted) {
            Booking booking = new Booking(store.nextId("B"), show, customer, seat, BookingStatus.RESERVED, now(),
                    show.getPrice());
            store.bookings().put(booking.getBookingId(), booking);
            created.add(booking);
        }
        updateAvailability();
        store.save();
        return created;
    }

    /** Records one payment per booking and issues the tickets. All bookings are checked first. */
    public synchronized List<Ticket> pay(List<Booking> bookings, PaymentMethod method) {
        auth.require(Permission.BOOK_TICKETS);
        releaseExpired();
        Check.that(bookings != null && !bookings.isEmpty(), "Nothing to pay.");
        Check.that(method != null, "Choose a payment method.");
        method.validate();
        Set<Booking> unique = new LinkedHashSet<>(bookings);
        for (Booking booking : unique) {
            checkOwner(booking);
            Check.that(booking.getStatus() == BookingStatus.RESERVED,
                    "Booking " + booking.getBookingId() + " is " + booking.getStatus() + " and cannot be paid.");
        }
        List<Ticket> issued = new ArrayList<>();
        for (Booking booking : unique) {
            Payment payment = new Payment(store.nextId("P"), booking.getBookingId(), booking.getPrice(),
                    PaymentStatus.COMPLETED, now(), method.describe());
            store.payments().put(payment.getPaymentId(), payment);
            booking.setStatus(BookingStatus.PAID);
            issued.add(issueTicket(booking, payment));
        }
        store.save();
        return issued;
    }

    /** Frees the seat; a paid booking is refunded and its ticket becomes invalid. */
    public synchronized void cancel(Booking booking) {
        checkChangeable(booking);
        paymentFor(booking).ifPresent(p -> p.setStatus(PaymentStatus.REFUNDED));
        booking.setStatus(BookingStatus.CANCELLED);
        updateAvailability();
        store.save();
    }

    /** Moves a booking to another free seat of the same show, at the same price. */
    public synchronized void changeSeat(Booking booking, String newSeat) {
        checkChangeable(booking);
        Show show = booking.getShow();
        Check.that(show.getHall().hasSeat(newSeat), "Seat " + newSeat + " does not exist in this hall.");
        Check.that(!takenSeats(show).contains(newSeat), "Seat " + newSeat + " is already reserved.");
        booking.setSeatNumber(newSeat);
        if (booking.getStatus() == BookingStatus.PAID) {
            // The old ticket is removed so only the new seat can be used.
            store.tickets().values().removeIf(t -> t.getBookingId().equals(booking.getBookingId()));
            paymentFor(booking).ifPresent(p -> issueTicket(booking, p));
        }
        store.save();
    }

    /** Admin marks a paid ticket as USED at the door. */
    public synchronized Booking checkIn(String ticketId) {
        auth.require(Permission.CHECK_IN_TICKETS);
        Ticket ticket = store.tickets().get(ticketId == null ? "" : ticketId.trim().toUpperCase(java.util.Locale.ROOT));
        Check.that(ticket != null, "No ticket with this id.");
        Booking booking = store.bookings().get(ticket.getBookingId());
        Check.that(booking.getStatus() == BookingStatus.PAID, "Ticket is not valid: booking is " + booking.getStatus() + ".");
        Show show = booking.getShow();
        Check.that(!now().isBefore(show.getDateTime().minus(CHECK_IN_OPENS)) && now().isBefore(show.getEndTime()),
                "Check-in is open from 1 hour before the show until it ends.");
        booking.setStatus(BookingStatus.USED);
        store.save();
        return booking;
    }

    /** Customers see their own bookings; admins see all of them. */
    public List<Booking> visibleBookings() {
        User user = auth.requireLogin();
        releaseExpired();
        return store.bookings().values().stream()
                .filter(b -> user.getRole() == Role.ADMIN || b.getCustomer() == user)
                .sorted(Comparator.comparing(Booking::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    public Ticket ticketFor(Booking booking) {
        checkOwner(booking);
        Check.that(booking.getStatus().isSold(), "A ticket exists only for paid bookings.");
        return store.tickets().values().stream()
                .filter(t -> t.getBookingId().equals(booking.getBookingId()))
                .findFirst().orElseThrow(() -> new util.ValidationException("Ticket not found."));
    }

    /** Unpaid reservations are released when their show starts. */
    public synchronized void releaseExpired() {
        boolean changed = false;
        for (Booking booking : store.bookings().values()) {
            if (booking.getStatus() == BookingStatus.RESERVED && !booking.getShow().getDateTime().isAfter(now())) {
                booking.setStatus(BookingStatus.CANCELLED);
                changed = true;
            }
        }
        updateAvailability();
        if (changed) {
            store.save();
        }
    }

    private void updateAvailability() {
        for (Show show : store.shows().values()) {
            show.setAvailableSeats(show.getHall().getTotalSeats() - takenSeats(show).size());
        }
    }

    private Ticket issueTicket(Booking booking, Payment payment) {
        Show show = booking.getShow();
        Ticket ticket = new Ticket(store.nextId("T"), booking.getBookingId(), show.getMovie().getTitle(),
                show.getHall().getName(), show.getDateTime(), booking.getSeatNumber(), payment.getAmount());
        store.tickets().put(ticket.getTicketId(), ticket);
        return ticket;
    }

    private java.util.Optional<Payment> paymentFor(Booking booking) {
        return store.payments().values().stream()
                .filter(p -> p.getBookingId().equals(booking.getBookingId())).findFirst();
    }

    private void checkOwner(Booking booking) {
        User user = auth.requireLogin();
        Check.that(booking != null, "Select a booking.");
        Check.that(user.getRole() == Role.ADMIN || booking.getCustomer() == user,
                "This booking belongs to another customer.");
    }

    private void checkChangeable(Booking booking) {
        checkOwner(booking);
        releaseExpired();
        Check.that(booking.getStatus() == BookingStatus.RESERVED || booking.getStatus() == BookingStatus.PAID,
                "A " + booking.getStatus() + " booking cannot be changed.");
        Check.that(now().isBefore(booking.getShow().getDateTime().minus(CHANGE_CUTOFF)),
                "Changes close 1 hour before the show.");
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
