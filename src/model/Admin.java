package model;

/** Cinema staff. The methods mirror the class diagram and answer "may this user do it?". */
public class Admin extends User {
    public Admin(String id, String username, String name, String email, String passwordHash) {
        super(id, username, name, email, passwordHash);
    }

    @Override
    public Role getRole() { return Role.ADMIN; }

    @Override
    public boolean hasPermission(Permission permission) {
        return permission != Permission.BOOK_TICKETS;
    }

    public boolean manageMovies() { return hasPermission(Permission.MANAGE_MOVIES); }
    public boolean manageHalls() { return hasPermission(Permission.MANAGE_HALLS); }
    public boolean scheduleShows() { return hasPermission(Permission.SCHEDULE_SHOWS); }
    public boolean viewReports() { return hasPermission(Permission.VIEW_REPORTS); }
}
