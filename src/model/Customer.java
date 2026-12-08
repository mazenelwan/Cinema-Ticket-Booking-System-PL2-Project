package model;

/** A cinema visitor who books and pays for seats. */
public class Customer extends User {
    public Customer(String id, String username, String name, String email, String passwordHash) {
        super(id, username, name, email, passwordHash);
    }

    @Override
    public Role getRole() { return Role.CUSTOMER; }

    @Override
    public boolean hasPermission(Permission permission) {
        return permission == Permission.BOOK_TICKETS;
    }

    public boolean bookTicket() { return hasPermission(Permission.BOOK_TICKETS); }
    public boolean cancelBooking() { return hasPermission(Permission.BOOK_TICKETS); }

    public String viewProfile() {
        return getName() + " <" + getEmail() + ">";
    }
}
