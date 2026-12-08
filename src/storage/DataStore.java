package storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import model.*;
import util.Json;

/**
 * Holds all objects in memory and persists them to a single JSON file.
 * Saving writes a temporary file first, so a crash cannot leave half a file.
 */
public class DataStore implements AutoCloseable {
    private final Map<String, User> users = new LinkedHashMap<>();
    private final Map<String, Movie> movies = new LinkedHashMap<>();
    private final Map<String, Hall> halls = new LinkedHashMap<>();
    private final Map<String, Show> shows = new LinkedHashMap<>();
    private final Map<String, Booking> bookings = new LinkedHashMap<>();
    private final Map<String, Payment> payments = new LinkedHashMap<>();
    private final Map<String, Ticket> tickets = new LinkedHashMap<>();
    private final Path file;
    private final FileChannel lockChannel;
    private long sequence = 1000;

    /** Opens (or creates) the store inside the given folder. Only one program instance may use it. */
    public DataStore(Path folder) {
        file = folder.resolve("cinema.json");
        try {
            Files.createDirectories(folder);
            lockChannel = FileChannel.open(folder.resolve("cinema.lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            FileLock lock;
            try {
                lock = lockChannel.tryLock();
            } catch (OverlappingFileLockException e) {
                lock = null;
            }
            if (lock == null) {
                lockChannel.close();
                throw new IllegalStateException("The application is already running on this data folder.");
            }
            if (Files.exists(file)) {
                load();
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot open the data folder: " + folder, e);
        }
    }

    public boolean isEmpty() { return users.isEmpty(); }
    public Map<String, User> users() { return users; }
    public Map<String, Movie> movies() { return movies; }
    public Map<String, Hall> halls() { return halls; }
    public Map<String, Show> shows() { return shows; }
    public Map<String, Booking> bookings() { return bookings; }
    public Map<String, Payment> payments() { return payments; }
    public Map<String, Ticket> tickets() { return tickets; }

    /** Returns a unique id such as "B-1042". */
    public String nextId(String prefix) {
        return prefix + "-" + (++sequence);
    }

    public void save() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("sequence", sequence);
        root.put("users", rows(users, u -> row("id", u.getId(), "role", u.getRole(),
                "username", u.getUsername(), "name", u.getName(), "email", u.getEmail(),
                "passwordHash", u.getPasswordHash())));
        root.put("movies", rows(movies, m -> row("id", m.getId(), "title", m.getTitle(),
                "duration", m.getDuration(), "genre", m.getGenre())));
        root.put("halls", rows(halls, h -> row("id", h.getId(), "name", h.getName(),
                "seats", encodeGrid(h.getSeatGrid()))));
        root.put("shows", rows(shows, s -> row("id", s.getId(), "movieId", s.getMovie().getId(),
                "hallId", s.getHall().getId(), "dateTime", s.getDateTime(), "price", s.getPrice().toPlainString())));
        root.put("bookings", rows(bookings, b -> row("id", b.getBookingId(), "showId", b.getShow().getId(),
                "customerId", b.getCustomer().getId(), "seat", b.getSeatNumber(), "status", b.getStatus(),
                "createdAt", b.getCreatedAt(), "price", b.getPrice().toPlainString())));
        root.put("payments", rows(payments, p -> row("id", p.getPaymentId(), "bookingId", p.getBookingId(),
                "amount", p.getAmount().toPlainString(), "status", p.getStatus(), "date", p.getDate(),
                "method", p.getMethod())));
        root.put("tickets", rows(tickets, t -> row("id", t.getTicketId(), "bookingId", t.getBookingId(),
                "movie", t.getMovieTitle(), "hall", t.getHallName(), "showTime", t.getShowTime(),
                "seat", t.getSeatNumber(), "price", t.getPrice().toPlainString())));
        try {
            Path temp = file.resolveSibling("cinema.json.tmp");
            Files.write(temp, Json.write(root).getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save data to " + file, e);
        }
    }

    /** A damaged file raises an error instead of being silently overwritten. */
    private void load() throws IOException {
        Map<?, ?> root = (Map<?, ?>) Json.parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
        sequence = (Long) root.get("sequence");
        for (Map<?, ?> r : list(root, "users")) {
            String id = str(r, "id");
            users.put(id, Role.valueOf(str(r, "role")) == Role.ADMIN
                    ? new Admin(id, str(r, "username"), str(r, "name"), str(r, "email"), str(r, "passwordHash"))
                    : new Customer(id, str(r, "username"), str(r, "name"), str(r, "email"), str(r, "passwordHash")));
        }
        for (Map<?, ?> r : list(root, "movies")) {
            movies.put(str(r, "id"), new Movie(str(r, "id"), str(r, "title"),
                    ((Long) r.get("duration")).intValue(), str(r, "genre")));
        }
        for (Map<?, ?> r : list(root, "halls")) {
            halls.put(str(r, "id"), new Hall(str(r, "id"), str(r, "name"), decodeGrid((List<?>) r.get("seats"))));
        }
        for (Map<?, ?> r : list(root, "shows")) {
            shows.put(str(r, "id"), new Show(str(r, "id"), movies.get(str(r, "movieId")),
                    halls.get(str(r, "hallId")), time(r, "dateTime"), money(r, "price")));
        }
        for (Map<?, ?> r : list(root, "bookings")) {
            bookings.put(str(r, "id"), new Booking(str(r, "id"), shows.get(str(r, "showId")),
                    (Customer) users.get(str(r, "customerId")), str(r, "seat"),
                    BookingStatus.valueOf(str(r, "status")), time(r, "createdAt"), money(r, "price")));
        }
        for (Map<?, ?> r : list(root, "payments")) {
            payments.put(str(r, "id"), new Payment(str(r, "id"), str(r, "bookingId"), money(r, "amount"),
                    PaymentStatus.valueOf(str(r, "status")), time(r, "date"), str(r, "method")));
        }
        for (Map<?, ?> r : list(root, "tickets")) {
            tickets.put(str(r, "id"), new Ticket(str(r, "id"), str(r, "bookingId"), str(r, "movie"),
                    str(r, "hall"), time(r, "showTime"), str(r, "seat"), money(r, "price")));
        }
    }

    /** Each hall row is stored as a string: 'S' = seat, '_' = gap. */
    private static List<String> encodeGrid(boolean[][] grid) {
        List<String> rows = new ArrayList<>();
        for (boolean[] row : grid) {
            StringBuilder text = new StringBuilder();
            for (boolean seat : row) {
                text.append(seat ? 'S' : '_');
            }
            rows.add(text.toString());
        }
        return rows;
    }

    private static boolean[][] decodeGrid(List<?> rows) {
        boolean[][] grid = new boolean[rows.size()][];
        for (int r = 0; r < grid.length; r++) {
            String text = (String) rows.get(r);
            grid[r] = new boolean[text.length()];
            for (int c = 0; c < text.length(); c++) {
                grid[r][c] = text.charAt(c) == 'S';
            }
        }
        return grid;
    }

    private static <T> List<Object> rows(Map<String, T> items, Function<T, Map<String, Object>> mapper) {
        List<Object> result = new ArrayList<>();
        items.values().forEach(item -> result.add(mapper.apply(item)));
        return result;
    }

    private static Map<String, Object> row(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], pairs[i + 1]);
        }
        return map;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<?, ?>> list(Map<?, ?> root, String key) {
        return (List<Map<?, ?>>) root.get(key);
    }

    private static String str(Map<?, ?> row, String key) { return (String) row.get(key); }
    private static LocalDateTime time(Map<?, ?> row, String key) { return LocalDateTime.parse(str(row, key)); }
    private static BigDecimal money(Map<?, ?> row, String key) { return new BigDecimal(str(row, key)); }

    @Override
    public void close() {
        try {
            lockChannel.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
