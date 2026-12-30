package server;

/**
 * Kontener wyniku zwracanego przez implementacje {@link Service}.
 * Oddziela odpowiedź wysyłaną bezpośrednio do klienta od zdarzenia rozgłaszanego
 * do wszystkich zalogowanych użytkowników już po zwolnieniu blokady {@link AppService}.
 */
public class ServiceResponse {
    private final String response;
    private final String event;

    /**
     * Tworzy wynik zawierający odpowiedź bezpośrednią oraz zdarzenie do rozesłania.
     *
     * @param response komunikat odpowiedzi dla klienta inicjującego żądanie
     * @param event    komunikat zdarzenia do rozesłania lub {@code null}
     */
    public ServiceResponse(String response, String event) {
        this.response = response;
        this.event = event;
    }

    /**
     * Tworzy wynik zawierający wyłącznie odpowiedź bezpośrednią bez zdarzenia broadcast.
     *
     * @param response komunikat odpowiedzi dla klienta
     */
    public ServiceResponse(String response) {
        this(response, null);
    }

    /**
     * Zwraca komunikat odpowiedzi dla klienta inicjującego żądanie.
     *
     * @return odpowiedź do odesłania klientowi inicjującemu żądanie
     */
    public String getResponse() {
        return response;
    }

    /**
     * Zwraca opcjonalny komunikat zdarzenia do rozesłania do klientów.
     *
     * @return komunikat zdarzenia do rozesłania lub {@code null}, jeśli brak zdarzenia
     */
    public String getEvent() {
        return event;
    }
}
