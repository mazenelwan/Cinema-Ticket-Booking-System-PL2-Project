package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Record of money collected for one booking. */
public class Payment {
    private final String paymentId;
    private final String bookingId;
    private final BigDecimal amount;
    private PaymentStatus status;
    private final LocalDateTime date;
    private final String method;

    public Payment(String paymentId, String bookingId, BigDecimal amount, PaymentStatus status,
                   LocalDateTime date, String method) {
        this.paymentId = paymentId;
        this.bookingId = bookingId;
        this.amount = amount;
        this.status = status;
        this.date = date;
        this.method = method;
    }

    public String getPaymentId() { return paymentId; }
    public String getBookingId() { return bookingId; }
    public BigDecimal getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public LocalDateTime getDate() { return date; }
    public String getMethod() { return method; }
}
