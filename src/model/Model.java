package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public interface Model {

    int fieldCount();
    Model toObject(String message);
    String toString();
    boolean isValid();

    static List<Model> toObjects(String message) {
        if (message == null || message.isEmpty()) {
            return new ArrayList<>();
        }
        String[] parts = message.split("\\|", -1);
        List<Model> result = new ArrayList<>();
        for (int i = 0; i < parts.length; i++) {
            Model template = null;
            if (parts[i].equals("USER")) {
                template = new User();
            }
            else if (parts[i].equals("CATEGORY")) {
                template = new Category();
            }
            else if (parts[i].equals("AUCTION")) {
                template = new Auction();
            }
            else if (parts[i].equals("BID")) {
                template = new Bid();
            }
            if (template != null) {
                int count = template.fieldCount();
                int end = Math.min(parts.length, i + 1 + count);
                String slice = String.join("|", Arrays.copyOfRange(parts, i, end));
                result.add(template.toObject(slice));
                i += count;
            }
        }
        return result;
    }

    static int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return 0;
        }
    }

    static Integer parseNullableInt(String value) {
        if (value == null || value.isEmpty() || value.equals("null")) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return null;
        }
    }

    static LocalDateTime parseDateTime(String value) {
        if (value == null || value.isEmpty() || value.equals("null")) {
            return null;
        }
        try {
            return LocalDateTime.parse(value);
        } catch (Exception e) {
            return null;
        }
    }

    static String parseCommand(String message) {
        if (message == null || message.isEmpty()) {
            return "";
        }
        int index = message.indexOf('|');
        return index == -1 ? message : message.substring(0, index);
    }
}
