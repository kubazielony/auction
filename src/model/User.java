package model;

public class User implements Model {
    private String login;
    private String password;
    private String firstName;
    private String lastName;
    private boolean admin;
    private boolean blocked;

    public User(String login, String password, String firstName, String lastName, boolean admin, boolean blocked) {
        this.login = login;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
        this.admin = admin;
        this.blocked = blocked;
    }

    public User(String login, String password, String firstName, String lastName, boolean admin) {
        this(login, password, firstName, lastName, admin, false);
    }

    public User() {
        this("", "", "", "", false, false);
    }

    @Override
    public int fieldCount() {
        return 6;
    }

    @Override
    public User toObject(String message) {
        if (message == null) {
            return new User();
        }
        String[] m = message.split("\\|", -1);
        int start = -1;
        for (int i = 0; i < m.length; i++) {
            if (m[i].equals("USER")) {
                start = i + 1;
                break;
            }
        }
        if (start == -1) {
            return new User();
        }
        String[] data = new String[fieldCount()];
        for (int i = 0; i < data.length; i++) {
            data[i] = (start + i < m.length) ? m[start + i] : "";
        }
        return new User(data[0], data[1], data[2], data[3], Boolean.parseBoolean(data[4]), Boolean.parseBoolean(data[5]));
    }

    @Override
    public String toString() {
        return "USER|" + login + "|" + password + "|" + firstName + "|" + lastName + "|" + admin + "|" + blocked;
    }

    public String toStringSafe() {
        return "USER|" + login + "|***|" + firstName + "|" + lastName + "|" + admin + "|" + blocked;
    }

    @Override
    public boolean isValid() {
        return true;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public boolean isAdmin() {
        return admin;
    }

    public void setAdmin(boolean admin) {
        this.admin = admin;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }
}
