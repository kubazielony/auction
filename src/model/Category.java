package model;

/**
 * Reprezentuje kategorię przypisywaną do aukcji.
 */
public class Category implements Model {
    private String name;

    /**
     * Tworzy kategorię o podanej nazwie.
     *
     * @param name nazwa kategorii
     */
    public Category(String name) {
        this.name = name;
    }

    /**
     * Tworzy pusty obiekt kategorii na potrzeby deserializacji.
     */
    public Category() {
        this("");
    }

    /** {@inheritDoc} */
    @Override
    public int fieldCount() {
        return 1;
    }

    /** {@inheritDoc} */
    @Override
    public Category toObject(String message) {
        if (message == null) {
            return new Category();
        }
        String[] m = message.split("\\|", -1);
        for (int i = 0; i < m.length; i++) {
            if (m[i].equals("CATEGORY")) {
                String value = (i + 1 < m.length) ? m[i + 1] : "";
                return new Category(value);
            }
        }
        return new Category();
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "CATEGORY|" + name;
    }

    /** Zwraca nazwę kategorii. @return nazwa kategorii */
    public String getName() {
        return name;
    }

    /** Ustawia nazwę kategorii. @param name nowa nazwa kategorii */
    public void setName(String name) {
        this.name = name;
    }
}
