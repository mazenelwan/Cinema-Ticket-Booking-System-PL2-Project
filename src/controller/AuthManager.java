package controller;

import model.*;
import storage.DataStore;
import util.Check;
import util.Passwords;

/** Registration, login/logout, profile management and access control. */
public class AuthManager {
    private final DataStore store;
    private User currentUser;

    public AuthManager(DataStore store) {
        this.store = store;
    }

    public User login(String username, char[] password) {
        String wanted = username == null ? "" : username.trim();
        User user = store.users().values().stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(wanted))
                .findFirst().orElse(null);
        // One message for both cases, so usernames cannot be probed.
        Check.that(user != null && Passwords.matches(password, user.getPasswordHash()),
                "Wrong username or password.");
        user.login();
        currentUser = user;
        return user;
    }

    public void logout() {
        if (currentUser != null) {
            currentUser.logout();
            currentUser = null;
        }
    }

    /** Self-registration always creates a Customer; nobody can register as Admin. */
    public Customer register(String username, String name, String email, char[] password) {
        String login = Check.text(username, "Username");
        Check.that(login.matches("[A-Za-z0-9_.]{3,20}"),
                "Username: 3-20 letters, digits, dots or underscores.");
        Check.that(store.users().values().stream().noneMatch(u -> u.getUsername().equalsIgnoreCase(login)),
                "This username is already taken.");
        String fullName = Check.text(name, "Name");
        String mail = validEmail(email, null);
        checkPassword(password);
        Customer customer = new Customer(store.nextId("U"), login, fullName, mail, Passwords.hash(password));
        store.users().put(customer.getId(), customer);
        store.save();
        return customer;
    }

    /** Everything may change except the id (and the username used to sign in). */
    public void updateProfile(String name, String email, char[] oldPassword, char[] newPassword) {
        User user = requireLogin();
        String fullName = Check.text(name, "Name");
        String mail = validEmail(email, user);
        boolean changePassword = newPassword != null && newPassword.length > 0;
        if (changePassword) {
            Check.that(Passwords.matches(oldPassword, user.getPasswordHash()), "Current password is wrong.");
            checkPassword(newPassword);
        }
        user.setName(fullName);
        user.setEmail(mail);
        if (changePassword) {
            user.setPasswordHash(Passwords.hash(newPassword));
        }
        store.save();
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public User requireLogin() {
        Check.that(currentUser != null, "Please log in first.");
        return currentUser;
    }

    /** Role-based access control: every protected service method calls this. */
    public User require(Permission permission) {
        User user = requireLogin();
        Check.that(user.hasPermission(permission), "Access denied for role " + user.getRole() + ".");
        return user;
    }

    private String validEmail(String email, User owner) {
        String mail = Check.text(email, "Email");
        Check.that(mail.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"), "Enter a valid email address.");
        Check.that(store.users().values().stream()
                        .noneMatch(u -> u != owner && u.getEmail().equalsIgnoreCase(mail)),
                "This email is already registered.");
        return mail;
    }

    private void checkPassword(char[] password) {
        Check.that(password != null && password.length >= 6, "Password must be at least 6 characters.");
    }
}
