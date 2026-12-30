package client;

/**
 * Niemutowalny wynik budowania i walidacji zapytania protokołu po stronie klienta.
 * Gdy {@link #isValid()} zwraca {@code true}, pole {@code message} zawiera gotową ramkę;
 * w przeciwnym razie zawiera komunikat błędu do wyświetlenia użytkownikowi.
 */
public class ClientQuery {
    private final boolean valid;
    private final String message;

    /**
     * Tworzy obiekt wyniku zapytania klienta.
     *
     * @param valid   czy zapytanie przeszło walidację
     * @param message gotowa treść zapytania lub opis błędu
     */
    public ClientQuery(boolean valid, String message) {
        this.valid = valid;
        this.message = message;
    }

    /**
     * Sprawdza, czy zapytanie jest poprawne.
     *
     * @return {@code true}, jeśli zapytanie jest poprawne i gotowe do wysłania
     */
    public boolean isValid(){
        return this.valid;
    }

    /**
     * Zwraca treść zapytania lub komunikat błędu.
     *
     * @return zserializowane zapytanie protokołu lub komunikat błędu
     */
    public String getMessage(){
        return this.message;
    }
}
