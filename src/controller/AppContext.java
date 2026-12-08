package controller;

import java.time.Clock;
import storage.DataStore;

/** Wires the services together; the views receive only this object. */
public class AppContext {
    public final DataStore store;
    public final AuthManager auth;
    public final CinemaManager cinema;
    public final ShowScheduler scheduler;
    public final BookingManager booking;
    public final ReportGenerator reports;

    public AppContext(DataStore store, Clock clock) {
        this.store = store;
        auth = new AuthManager(store);
        cinema = new CinemaManager(store, auth);
        scheduler = new ShowScheduler(store, auth, clock);
        booking = new BookingManager(store, auth, clock);
        reports = new ReportGenerator(store, auth);
    }
}
