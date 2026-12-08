package view.admin;

import view.common.BookingsPanel;
import view.common.DashboardFrame;
import view.common.ProfilePanel;
import controller.AppContext;
import model.Admin;

/** Admin home: each tab appears only if the role permits it. */
public final class AdminDashboard extends DashboardFrame {
    public AdminDashboard(AppContext app) {
        super(app, "Admin Dashboard");
        Admin admin = (Admin) app.auth.getCurrentUser();
        if (admin.manageMovies()) {
            tabs.addTab("Movies", new MoviePanel(app));
        }
        if (admin.manageHalls()) {
            tabs.addTab("Halls & Seats", new HallPanel(app));
        }
        if (admin.scheduleShows()) {
            tabs.addTab("Schedule Shows", new ShowPanel(app));
        }
        tabs.addTab("Bookings & Check-in", new BookingsPanel(app));
        if (admin.viewReports()) {
            tabs.addTab("Reports", new ReportsView(app));
        }
        tabs.addTab("Profile", new ProfilePanel(app));
    }
}
