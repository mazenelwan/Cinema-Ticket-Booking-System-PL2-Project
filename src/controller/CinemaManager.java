package controller;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import model.*;
import storage.DataStore;
import util.Check;

/** Admin CRUD for the cinema inventory: movies and halls. */
public class CinemaManager {
    public static final int MAX_ROWS = 26;
    public static final int MAX_COLUMNS = 30;

    private final DataStore store;
    private final AuthManager auth;

    public CinemaManager(DataStore store, AuthManager auth) {
        this.store = store;
        this.auth = auth;
    }

    /** Lists movies whose title or genre contains the query (blank = all). */
    public List<Movie> searchMovies(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return store.movies().values().stream()
                .filter(m -> m.getTitle().toLowerCase(Locale.ROOT).contains(q)
                        || m.getGenre().toLowerCase(Locale.ROOT).contains(q))
                .collect(Collectors.toList());
    }

    public Movie addMovie(String title, int duration, String genre) {
        auth.require(Permission.MANAGE_MOVIES);
        checkDuration(duration);
        Movie movie = new Movie(store.nextId("M"), Check.text(title, "Title"), duration, Check.text(genre, "Genre"));
        store.movies().put(movie.getId(), movie);
        store.save();
        return movie;
    }

    public void updateMovie(Movie movie, String title, int duration, String genre) {
        auth.require(Permission.MANAGE_MOVIES);
        String newTitle = Check.text(title, "Title");
        String newGenre = Check.text(genre, "Genre");
        checkDuration(duration);
        // A longer running time must not make scheduled screenings collide.
        int oldDuration = movie.getDuration();
        movie.setDuration(duration);
        boolean collides = duration > oldDuration && store.shows().values().stream()
                .filter(s -> s.getMovie() == movie)
                .anyMatch(s -> store.shows().values().stream()
                        .anyMatch(other -> other != s && ShowScheduler.overlaps(s, other)));
        if (collides) {
            movie.setDuration(oldDuration);
            Check.that(false, "The new duration would overlap another show in the same hall.");
        }
        movie.setTitle(newTitle);
        movie.setGenre(newGenre);
        store.save();
    }

    public void deleteMovie(Movie movie) {
        auth.require(Permission.MANAGE_MOVIES);
        Check.that(store.shows().values().stream().noneMatch(s -> s.getMovie() == movie),
                "This movie has scheduled shows and cannot be deleted.");
        store.movies().remove(movie.getId());
        store.save();
    }

    public List<Hall> halls() {
        return store.halls().values().stream().collect(Collectors.toList());
    }

    public Hall addHall(String name, boolean[][] grid) {
        auth.require(Permission.MANAGE_HALLS);
        String hallName = validHallName(name, null);
        checkGrid(grid);
        Hall hall = new Hall(store.nextId("H"), hallName, grid);
        store.halls().put(hall.getId(), hall);
        store.save();
        return hall;
    }

    /** The seat layout is frozen once the hall has shows, to keep bookings valid. */
    public void updateHall(Hall hall, String name, boolean[][] grid) {
        auth.require(Permission.MANAGE_HALLS);
        String hallName = validHallName(name, hall);
        checkGrid(grid);
        Check.that(Arrays.deepEquals(hall.getSeatGrid(), grid)
                        || store.shows().values().stream().noneMatch(s -> s.getHall() == hall),
                "This hall has shows, so its seat layout cannot change (renaming is allowed).");
        hall.setName(hallName);
        hall.setSeatGrid(grid);
        store.save();
    }

    public void deleteHall(Hall hall) {
        auth.require(Permission.MANAGE_HALLS);
        Check.that(store.shows().values().stream().noneMatch(s -> s.getHall() == hall),
                "This hall has scheduled shows and cannot be deleted.");
        store.halls().remove(hall.getId());
        store.save();
    }

    private void checkDuration(int duration) {
        Check.that(duration > 0 && duration <= 600, "Duration must be between 1 and 600 minutes.");
    }

    private String validHallName(String name, Hall self) {
        String value = Check.text(name, "Hall name");
        Check.that(store.halls().values().stream()
                .noneMatch(h -> h != self && h.getName().equalsIgnoreCase(value)), "A hall with this name exists.");
        return value;
    }

    private void checkGrid(boolean[][] grid) {
        Check.that(grid != null && grid.length >= 1 && grid.length <= MAX_ROWS
                        && grid[0].length >= 1 && grid[0].length <= MAX_COLUMNS,
                "Hall size must be 1-" + MAX_ROWS + " rows by 1-" + MAX_COLUMNS + " columns.");
        boolean anySeat = false;
        for (boolean[] row : grid) {
            for (boolean seat : row) {
                anySeat |= seat;
            }
        }
        Check.that(anySeat, "A hall needs at least one seat.");
    }
}
