package model;

/** Abstract base class of every account (abstraction + inheritance). The id never changes. */
public abstract class User {
    private final String id;
    private final String username;
    private String name;
    private String email;
    private String passwordHash;
    private boolean loggedIn;

    protected User(String id, String username, String name, String email, String passwordHash) {
        this.id = id;
        this.username = username;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public abstract Role getRole();

    /** Polymorphic access rule: each role decides what it may do. */
    public abstract boolean hasPermission(Permission permission);

    public void login() {
        loggedIn = true;
    }

    public void logout() {
        loggedIn = false;
    }

    public boolean isLoggedIn() { return loggedIn; }
    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
}
