package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import util.Formats;

/** One screening of a movie in a hall. */
public class Show {
    private final String id;
    private Movie movie;
    private Hall hall;
    private LocalDateTime dateTime;
    private BigDecimal price;
    private int availableSeats;

    public Show(String id, Movie movie, Hall hall, LocalDateTime dateTime, BigDecimal price) {
        this.id = id;
        this.movie = movie;
        this.hall = hall;
        this.dateTime = dateTime;
        this.price = price;
        this.availableSeats = hall.getTotalSeats();
    }

    public LocalDateTime getEndTime() {
        return dateTime.plusMinutes(movie.getDuration());
    }

    public String getId() { return id; }
    public Movie getMovie() { return movie; }
    public void setMovie(Movie movie) { this.movie = movie; }
    public Hall getHall() { return hall; }
    public void setHall(Hall hall) { this.hall = hall; }
    public LocalDateTime getDateTime() { return dateTime; }
    public void setDateTime(LocalDateTime dateTime) { this.dateTime = dateTime; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public int getAvailableSeats() { return availableSeats; }
    public void setAvailableSeats(int availableSeats) { this.availableSeats = availableSeats; }

    @Override
    public String toString() {
        return movie.getTitle() + " | " + Formats.dateTime(dateTime) + " | " + hall.getName();
    }
}
