package view.customer;

import view.common.BookingsPanel;
import view.common.DashboardFrame;
import view.common.ProfilePanel;
import view.common.Refreshable;
import view.common.Ui;
import controller.AppContext;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import model.Show;
import util.Formats;

/** Customer home: browse shows, manage bookings and edit the profile. */
public final class CustomerDashboard extends DashboardFrame {
    public CustomerDashboard(AppContext app) {
        super(app, "Customer Dashboard");
        tabs.addTab("Now Showing", new ShowsTab(app));
        tabs.addTab("My Bookings", new BookingsPanel(app));
        tabs.addTab("Profile", new ProfilePanel(app));
    }

    private class ShowsTab extends JPanel implements Refreshable {
        private final JTable table = Ui.table("Movie", "Genre", "Duration", "Date & time", "Hall", "Price", "Seats left");
        private final JTextField search = new JTextField(20);
        private List<Show> shows = new ArrayList<>();

        ShowsTab(AppContext app) {
            super(new BorderLayout(8, 8));
            search.addActionListener(e -> refresh());
            add(Ui.row(new JLabel("Search movie/genre"), search, Ui.button("Search", this::refresh)),
                    BorderLayout.NORTH);
            add(new JScrollPane(table), BorderLayout.CENTER);
            add(Ui.row(Ui.button("Select seats", () -> {
                Ui.run(this, () -> new SeatSelectionView(CustomerDashboard.this, app,
                        Ui.requireSelected(table, shows)).setVisible(true));
                refresh();
            })), BorderLayout.SOUTH);
            refresh();
        }

        @Override
        public void refresh() {
            app.booking.releaseExpired();
            String q = search.getText().trim().toLowerCase(Locale.ROOT);
            shows = app.scheduler.upcomingShows();
            shows.removeIf(s -> !(s.getMovie().getTitle() + " " + s.getMovie().getGenre())
                    .toLowerCase(Locale.ROOT).contains(q));
            Ui.fill(table, shows, s -> new Object[] {s.getMovie().getTitle(), s.getMovie().getGenre(),
                    s.getMovie().getDuration() + " min", Formats.dateTime(s.getDateTime()),
                    s.getHall().getName(), Formats.money(s.getPrice()), s.getAvailableSeats()});
        }
    }
}
