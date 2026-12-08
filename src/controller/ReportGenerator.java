package controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import model.*;
import storage.DataStore;
import util.Check;
import util.Formats;

/**
 * Admin analytics. A period filters by PAYMENT date; only completed (not refunded)
 * payments of PAID or USED bookings count as sales.
 */
public class ReportGenerator {
    public enum GroupBy { MOVIE, SHOW, DATE }

    /** One report line. */
    public static final class Row {
        public final String label;
        public int tickets;
        public BigDecimal revenue = BigDecimal.ZERO;

        Row(String label) {
            this.label = label;
        }
    }

    private final DataStore store;
    private final AuthManager auth;

    public ReportGenerator(DataStore store, AuthManager auth) {
        this.store = store;
        this.auth = auth;
    }

    /** Sales grouped by movie, show or date. */
    public List<Row> salesReport(GroupBy groupBy, LocalDate from, LocalDate to) {
        switch (groupBy) {
            case MOVIE:
                return group(from, to, p -> show(p).getMovie().getId(), p -> show(p).getMovie().getTitle());
            case SHOW:
                return group(from, to, p -> show(p).getId(), p -> show(p).toString());
            default:
                // Keys are ISO dates, so the TreeMap keeps them chronological.
                return group(from, to, p -> p.getDate().toLocalDate().toString(),
                        p -> p.getDate().toLocalDate().toString());
        }
    }

    /** Movies ordered by tickets sold, best first. */
    public List<Row> popularMovies(LocalDate from, LocalDate to) {
        List<Row> rows = salesReport(GroupBy.MOVIE, from, to);
        rows.sort(Comparator.<Row>comparingInt(r -> r.tickets).reversed().thenComparing(r -> r.label));
        return rows;
    }

    public BigDecimal revenue(LocalDate from, LocalDate to) {
        return salesReport(GroupBy.DATE, from, to).stream()
                .map(r -> r.revenue).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Booking counts per status, for bookings created in the period. */
    public Map<BookingStatus, Integer> statusCounts(LocalDate from, LocalDate to) {
        auth.require(Permission.VIEW_REPORTS);
        Map<BookingStatus, Integer> counts = new LinkedHashMap<>();
        for (BookingStatus status : BookingStatus.values()) {
            counts.put(status, 0);
        }
        store.bookings().values().stream()
                .filter(b -> inPeriod(b.getCreatedAt().toLocalDate(), from, to))
                .forEach(b -> counts.merge(b.getStatus(), 1, Integer::sum));
        return counts;
    }

    /** Text version of a report line, used by the CSV export. */
    public static String csvLine(Row row) {
        String label = row.label;
        // Stop spreadsheet programs from running a title as a formula.
        if (!label.isEmpty() && "=+-@".indexOf(label.charAt(0)) >= 0) {
            label = "'" + label;
        }
        return "\"" + label.replace("\"", "\"\"") + "\"," + row.tickets + ",\"" + Formats.money(row.revenue) + "\"";
    }

    private List<Row> group(LocalDate from, LocalDate to, Function<Payment, String> key,
                            Function<Payment, String> label) {
        auth.require(Permission.VIEW_REPORTS);
        Check.that(from == null || to == null || !from.isAfter(to), "'From' date must not be after 'To' date.");
        Map<String, Row> rows = new TreeMap<>();
        for (Payment payment : store.payments().values()) {
            Booking booking = store.bookings().get(payment.getBookingId());
            if (payment.getStatus() != PaymentStatus.COMPLETED || !booking.getStatus().isSold()
                    || !inPeriod(payment.getDate().toLocalDate(), from, to)) {
                continue;
            }
            Row row = rows.computeIfAbsent(key.apply(payment), k -> new Row(label.apply(payment)));
            row.tickets++;
            row.revenue = row.revenue.add(payment.getAmount());
        }
        return new ArrayList<>(rows.values());
    }

    private Show show(Payment payment) {
        return store.bookings().get(payment.getBookingId()).getShow();
    }

    private static boolean inPeriod(LocalDate date, LocalDate from, LocalDate to) {
        return (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
    }
}
