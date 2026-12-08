package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One seat of one show held by one customer. */
public class Booking {
    private final String bookingId;
    private final Show show;
    private final Customer customer;
    private String seatNumber;
    private BookingStatus status;
    private final LocalDateTime createdAt;
    private final BigDecimal price;   // locked at reservation time

    public Booking(String bookingId, Show show, Customer customer, String seatNumber,
                   BookingStatus status, LocalDateTime createdAt, BigDecimal price) {
        this.bookingId = bookingId;
        this.show = show;
        this.customer = customer;
        this.seatNumber = seatNumber;
        this.status = status;
        this.createdAt = createdAt;
        this.price = price;
    }

    public String getBookingId() { return bookingId; }
    public Show getShow() { return show; }
    public Customer getCustomer() { return customer; }
    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public BigDecimal getPrice() { return price; }
}
