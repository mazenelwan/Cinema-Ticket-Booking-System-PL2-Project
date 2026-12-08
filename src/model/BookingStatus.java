package model;

/** Life cycle: RESERVED -> PAID -> USED, with CANCELLED reachable from RESERVED or PAID. */
public enum BookingStatus {
    RESERVED, PAID, CANCELLED, USED;

    /** True while the booking still occupies its seat. */
    public boolean holdsSeat() {
        return this != CANCELLED;
    }

    /** True when money has been collected and not refunded. */
    public boolean isSold() {
        return this == PAID || this == USED;
    }
}
