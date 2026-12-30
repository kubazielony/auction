package model;

/**
 * Reprezentuje użytkownika systemu aukcyjnego (zwykłego lub administratora).
 */
public class User implements Model {
    private String login;
    private String password;
    private String firstName;
    private String lastName;
    private boolean admin;
    private boolean blocked;

    /**
     * Tworzy użytkownika ze wszystkimi polami.
     *
     * @param login     unikalny login użytkownika
     * @param password  hasło użytkownika
     * @param firstName imię użytkownika
     * @param lastName  nazwisko użytkownika
     * @param admin     czy użytkownik posiada uprawnienia administratora
     * @param blocked   czy konto użytkownika jest zablokowane
     */
    public User(String login, String password, String firstName, String lastName, boolean admin, boolean blocked) {
        this.login = login;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
        this.admin = admin;
        this.blocked = blocked;
    }

    /**
     * Tworzy aktywnego (niezablokowanego) użytkownika.
     *
     * @param login     unikalny login użytkownika
     * @param password  hasło użytkownika
     * @param firstName imię użytkownika
     * @param lastName  nazwisko użytkownika
     * @param admin     czy użytkownik posiada uprawnienia administratora
     */
    public User(String login, String password, String firstName, String lastName, boolean admin) {
        this(login, password, firstName, lastName, admin, false);
    }

    /**
     * Tworzy pusty obiekt użytkownika na potrzeby deserializacji.
     */
    public User() {
        this("", "", "", "", false, false);
    }

    /** {@inheritDoc} */
    @Override
    public int fieldCount() {
        return 6;
    }

    /** {@inheritDoc} */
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

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "USER|" + login + "|" + password + "|" + firstName + "|" + lastName + "|" + admin + "|" + blocked;
    }

    /**
     * Zwraca reprezentację tekstową użytkownika z zamaskowanym hasłem, bezpieczną do wysyłki przez sieć.
     *
     * @return zserializowany obiekt użytkownika bez jawnego hasła
     */
    public String toStringSafe() {
        return "USER|" + login + "|***|" + firstName + "|" + lastName + "|" + admin + "|" + blocked;
    }

    /** Zwraca login użytkownika. @return login użytkownika */
    public String getLogin() {
        return login;
    }

    /** Ustawia login użytkownika. @param login nowy login użytkownika */
    public void setLogin(String login) {
        this.login = login;
    }

    /** Zwraca hasło użytkownika. @return hasło użytkownika */
    public String getPassword() {
        return password;
    }

    /** Ustawia hasło użytkownika. @param password nowe hasło użytkownika */
    public void setPassword(String password) {
        this.password = password;
    }

    /** Zwraca imię użytkownika. @return imię użytkownika */
    public String getFirstName() {
        return firstName;
    }

    /** Ustawia imię użytkownika. @param firstName nowe imię użytkownika */
    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    /** Zwraca nazwisko użytkownika. @return nazwisko użytkownika */
    public String getLastName() {
        return lastName;
    }

    /** Ustawia nazwisko użytkownika. @param lastName nowe nazwisko użytkownika */
    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    /** Sprawdza, czy użytkownik jest administratorem. @return {@code true}, jeśli użytkownik jest administratorem */
    public boolean isAdmin() {
        return admin;
    }

    /** Ustawia uprawnienia administratora. @param admin flaga uprawnień administratora */
    public void setAdmin(boolean admin) {
        this.admin = admin;
    }

    /** Sprawdza, czy konto jest zablokowane. @return {@code true}, jeśli konto jest zablokowane */
    public boolean isBlocked() {
        return blocked;
    }

    /** Ustawia stan blokady konta. @param blocked flaga blokady konta */
    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }
}
