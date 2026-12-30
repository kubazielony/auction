package server;

import model.User;

/**
 * Wspólny interfejs serwisów domenowych po stronie serwera.
 * Pozwala {@link AppService} polimorficznie obsługiwać różne grupy komend protokołu.
 */
public interface Service {

    /**
     * Obsługuje pojedynczą komendę protokołu w kontekście zalogowanego użytkownika.
     *
     * @param command     nazwa komendy (np. {@code PLACE_BID})
     * @param message     pełny, oczyszczony komunikat tekstowy od klienta
     * @param sessionUser użytkownik powiązany z sesją lub {@code null} dla komend niezalogowanych
     * @return wynik zawierający odpowiedź dla klienta oraz opcjonalne zdarzenie broadcast
     */
    ServiceResponse handleMessage(String command, String message, User sessionUser);
}
