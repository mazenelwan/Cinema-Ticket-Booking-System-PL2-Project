package view.admin;

import view.common.Refreshable;
import view.common.Ui;
import controller.AppContext;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import model.Movie;
import util.Formats;

/** Movie CRUD and search. */
public final class MoviePanel extends JPanel implements Refreshable {
    private final AppContext app;
    private final JTable table = Ui.table("ID", "Title", "Duration (min)", "Genre");
    private final JTextField search = new JTextField(20);
    private final JTextField title = new JTextField(22);
    private final JTextField duration = new JTextField(22);
    private final JTextField genre = new JTextField(22);
    private List<Movie> movies = new ArrayList<>();

    MoviePanel(AppContext app) {
        super(new BorderLayout(8, 8));
        this.app = app;
        search.addActionListener(e -> refresh());
        add(Ui.row(new JLabel("Search title/genre"), search, Ui.button("Search", this::refresh),
                Ui.button("List all", () -> { search.setText(""); refresh(); })), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            Movie movie = Ui.selected(table, movies);
            if (movie != null) {
                title.setText(movie.getTitle());
                duration.setText(String.valueOf(movie.getDuration()));
                genre.setText(movie.getGenre());
            }
        });

        JPanel south = new JPanel(new BorderLayout());
        south.add(Ui.form("Title", title, "Duration (minutes)", duration, "Genre", genre), BorderLayout.WEST);
        south.add(Ui.row(
                Ui.button("Add", () -> change(() -> app.cinema.addMovie(
                        title.getText(), minutes(), genre.getText()))),
                Ui.button("Update", () -> change(() -> app.cinema.updateMovie(
                        Ui.requireSelected(table, movies), title.getText(), minutes(), genre.getText()))),
                Ui.button("Delete", this::delete)), BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);
        refresh();
    }

    private int minutes() {
        return Formats.parseInt(duration.getText(), "Duration");
    }

    private void delete() {
        Ui.run(this, () -> {
            Movie movie = Ui.requireSelected(table, movies);
            if (Ui.confirm(this, "Delete \"" + movie.getTitle() + "\"?")) {
                app.cinema.deleteMovie(movie);
                refresh();
            }
        });
    }

    private void change(Runnable action) {
        if (Ui.run(this, action)) {
            title.setText("");
            duration.setText("");
            genre.setText("");
            refresh();
        }
    }

    @Override
    public void refresh() {
        movies = app.cinema.searchMovies(search.getText());
        Ui.fill(table, movies, m -> new Object[] {m.getId(), m.getTitle(), m.getDuration(), m.getGenre()});
    }
}
