package client;

/**
 * Interfejs implementowany przez widoki GUI odbierające odpowiedzi serwera
 * oraz asynchroniczne zdarzenia ({@code EVENT|...}).
 */
public interface ServerListener {

    /**
     * Przetwarza komunikat otrzymany od serwera (wywoływane na wątku Swing EDT).
     *
     * @param message treść komunikatu protokołu
     */
    void handleMessage(String message);
}