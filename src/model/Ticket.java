package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Printable proof of a paid booking. A snapshot, so it never changes after issue. */
public class Ticket {
    private final String ticketId;
    private final String bookingId;
    private final String movieTitle;
    private final String hallName;
    private final LocalDateTime showTime;
    private final String seatNumber;
    private final BigDecimal price;

    public Ticket(String ticketId, String bookingId, String movieTitle, String hallName,
                  LocalDateTime showTime, String seatNumber, BigDecimal price) {
        this.ticketId = ticketId;
        this.bookingId = bookingId;
        this.movieTitle = movieTitle;
        this.hallName = hallName;
        this.showTime = showTime;
        this.seatNumber = seatNumber;
        this.price = price;
    }

    public String getTicketId() { return ticketId; }
    public String getBookingId() { return bookingId; }
    public String getMovieTitle() { return movieTitle; }
    public String getHallName() { return hallName; }
    public LocalDateTime getShowTime() { return showTime; }
    public String getSeatNumber() { return seatNumber; }
    public BigDecimal getPrice() { return price; }
}
