package model;

public class Error implements Model {
    private String name;

    public Error(String name) {
        this.name = name;
    }

    public Error() {
        this("");
    }

    @Override
    public int fieldCount() {
        return 1;
    }

    @Override
    public Error toObject(String message) {
        if (message == null) {
            return new Error();
        }
        String[] m = message.split("\\|", -1);
        for (int i = 0; i < m.length; i++) {
            if (m[i].equals("ERROR")) {
                String value = (i + 1 < m.length) ? m[i + 1] : "";
                return new Error(value);
            }
        }
        return new Error();
    }

    @Override
    public String toString() {
        return "ERROR|" + name;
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
