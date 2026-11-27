package model;

/** Blood bank staff member who can operate the system. */
public class Staff extends Person {
    private static final long serialVersionUID = 1L;

    private final String username;
    private final String password;

    public Staff(String id, String name, int age, String contact,
                 String username, String password) {
        super(id, name, age, contact);
        this.username = username;
        this.password = password;
    }

    public String getUsername() { return username; }

    public boolean authenticate(String user, String pass) {
        return username.equals(user) && password.equals(pass);
    }

    @Override
    public String getRole() { return "Staff"; }
}
