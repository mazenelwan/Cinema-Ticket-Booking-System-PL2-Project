package view.admin;

import view.common.Refreshable;
import view.common.Ui;
import controller.AppContext;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import model.Hall;
import model.Movie;
import model.Show;
import util.Formats;

/** Show scheduler: calendar, form and management table. */
public final class ShowPanel extends JPanel implements Refreshable {
    private final AppContext app;
    private final JTable table = Ui.table("Movie", "Hall", "Date & time", "Price", "Available");
    private final JComboBox<Movie> movie = new JComboBox<>();
    private final JComboBox<Hall> hall = new JComboBox<>();
    private final JTextField dateTime = new JTextField(16);
    private final JTextField price = new JTextField(16);
    private final CalendarPanel calendar;
    private List<Show> shows = new ArrayList<>();
    private LocalDate filter;

    ShowPanel(AppContext app) {
        super(new BorderLayout(8, 8));
        this.app = app;
        calendar = new CalendarPanel(date -> app.scheduler.showsOn(date).size(), date -> {
            filter = date;
            dateTime.setText(date + " 18:00");
            loadTable();
        });
        add(calendar, BorderLayout.WEST);
        add(new JScrollPane(table), BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            Show show = Ui.selected(table, shows);
            if (show != null) {
                movie.setSelectedItem(show.getMovie());
                hall.setSelectedItem(show.getHall());
                dateTime.setText(Formats.dateTime(show.getDateTime()));
                price.setText(show.getPrice().toPlainString());
            }
        });

        JPanel south = new JPanel(new BorderLayout());
        south.add(Ui.form("Movie", movie, "Hall", hall, "Date & time (yyyy-MM-dd HH:mm)", dateTime,
                "Ticket price (EGP)", price), BorderLayout.WEST);
        south.add(Ui.row(
                Ui.button("Schedule", () -> change(() -> app.scheduler.schedule(
                        (Movie) movie.getSelectedItem(), (Hall) hall.getSelectedItem(),
                        Formats.parseDateTime(dateTime.getText()), Formats.parseMoney(price.getText())))),
                Ui.button("Update", () -> change(() -> app.scheduler.update(
                        Ui.requireSelected(table, shows),
                        (Movie) movie.getSelectedItem(), (Hall) hall.getSelectedItem(),
                        Formats.parseDateTime(dateTime.getText()), Formats.parseMoney(price.getText())))),
                Ui.button("Delete", this::delete),
                Ui.button("Show all dates", () -> {
                    filter = null;
                    calendar.clearSelection();
                    loadTable();
                })), BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);
        refresh();
    }

    private void delete() {
        Ui.run(this, () -> {
            Show show = Ui.requireSelected(table, shows);
            if (Ui.confirm(this, "Delete this show?")) {
                app.scheduler.delete(show);
                refresh();
            }
        });
    }

    private void change(Runnable action) {
        if (Ui.run(this, action)) {
            refresh();
        }
    }

    private void loadTable() {
        shows = filter == null ? app.scheduler.allShows() : app.scheduler.showsOn(filter);
        Ui.fill(table, shows, s -> new Object[] {s.getMovie().getTitle(), s.getHall().getName(),
                Formats.dateTime(s.getDateTime()), Formats.money(s.getPrice()),
                s.getAvailableSeats() + " / " + s.getHall().getTotalSeats()});
    }

    @Override
    public void refresh() {
        app.booking.releaseExpired();
        movie.removeAllItems();
        app.cinema.searchMovies("").forEach(movie::addItem);
        hall.removeAllItems();
        app.cinema.halls().forEach(hall::addItem);
        loadTable();
        calendar.redraw();
    }
}
