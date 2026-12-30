package model;

/**
 * Reprezentuje komunikat błędu przesyłany w protokole w formacie {@code ERROR|<treść>}.
 */
public class ErrorMessage implements Model {
    private String name;

    /**
     * Tworzy komunikat błędu o podanej treści.
     *
     * @param name treść komunikatu błędu
     */
    public ErrorMessage(String name) {
        this.name = name;
    }

    /**
     * Tworzy pusty obiekt komunikatu błędu na potrzeby deserializacji.
     */
    public ErrorMessage() {
        this("");
    }

    /** {@inheritDoc} */
    @Override
    public int fieldCount() {
        return 1;
    }

    /** {@inheritDoc} */
    @Override
    public ErrorMessage toObject(String message) {
        if (message == null) {
            return new ErrorMessage();
        }
        String[] m = message.split("\\|", -1);
        for (int i = 0; i < m.length; i++) {
            if (m[i].equals("ERROR")) {
                String value = (i + 1 < m.length) ? m[i + 1] : "";
                return new ErrorMessage(value);
            }
        }
        return new ErrorMessage();
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "ERROR|" + name;
    }

    /** Zwraca treść komunikatu błędu. @return treść komunikatu błędu */
    public String getName() {
        return name;
    }

    /** Ustawia treść komunikatu błędu. @param name nowa treść komunikatu błędu */
    public void setName(String name) {
        this.name = name;
    }
}
