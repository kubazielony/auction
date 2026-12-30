package model;

public class Category implements Model {
    private String name;

    public Category(String name) {
        this.name = name;
    }

    public Category() {
        this("");
    }

    @Override
    public int fieldCount() {
        return 1;
    }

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

    @Override
    public String toString() {
        return "CATEGORY|" + name;
    }

    @Override
    public boolean isValid() {
        return true;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
