package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Wspólny interfejs obiektów domenowych serializowanych w tekstowym protokole komunikacji
 * oraz zapisywanych w pliku danych serwera.
 */
public interface Model {

    /**
     * Zwraca liczbę pól serializowanych dla danego typu obiektu (bez nagłówka typu).
     *
     * @return liczba pól obiektu w komunikacie protokołu
     */
    int fieldCount();

    /**
     * Deserializuje obiekt modelu z komunikatu tekstowego rozdzielanego znakiem {@code |}.
     *
     * @param message ciąg tekstowy zawierający zakodowane pola obiektu
     * @return utworzona instancja modelu
     */
    Model toObject(String message);

    /**
     * Serializuje obiekt modelu do postaci tekstowej zgodnej z protokołem komunikacji.
     *
     * @return reprezentacja tekstowa obiektu
     */
    @Override
    String toString();

    /**
     * Parsuje komunikat tekstowy zawierający jeden lub więcej obiektów modelu.
     *
     * @param message komunikat z zakodowanymi obiektami
     * @return lista zdeserializowanych obiektów modelu
     */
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
            else if (parts[i].equals("ERROR")) {
                template = new ErrorMessage();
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

    /**
     * Bezpiecznie parsuje liczbę całkowitą {@code int}, zwracając {@code 0} w razie błędu.
     *
     * @param value tekst do sparsowania
     * @return wartość całkowita lub {@code 0}
     */
    static int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Bezpiecznie parsuje liczbę całkowitą {@code long}, zwracając {@code 0L} w razie błędu.
     *
     * @param value tekst do sparsowania
     * @return wartość typu {@code long} lub {@code 0L}
     */
    static long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (Exception e) {
            return 0L;
        }
    }

    /**
     * Bezpiecznie parsuje opcjonalną liczbę całkowitą {@code Integer}.
     *
     * @param value tekst do sparsowania
     * @return sparsowana liczba lub {@code null}, gdy wartość jest pusta lub niepoprawna
     */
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

    /**
     * Bezpiecznie parsuje datę i czas w formacie ISO-8601 ({@link LocalDateTime}).
     *
     * @param value tekst z datą i godziną
     * @return obiekt {@link LocalDateTime} lub {@code null} w razie błędu
     */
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

    /**
     * Wyodrębnia nazwę komendy (pierwszy segment przed znakiem {@code |}) z komunikatu protokołu.
     *
     * @param message pełny komunikat tekstowy
     * @return nazwa komendy lub pusty ciąg znaków
     */
    static String parseCommand(String message) {
        if (message == null || message.isEmpty()) {
            return "";
        }
        int index = message.indexOf('|');
        return index == -1 ? message : message.substring(0, index);
    }
}
