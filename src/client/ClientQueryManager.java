package client;

/**
 * Narzędzie budujące bezpieczne komunikaty tekstowe protokołu po stronie klienta.
 * Blokuje znak separatora {@code |} oraz normalizuje znaki nowej linii ({@code \r}, {@code \n}).
 */
public class ClientQueryManager {
    private ClientQueryManager() {}

    /**
     * Łączy przekazane segmenty w ramkę protokołu rozdzielaną znakiem {@code |}.
     *
     * @param parts kolejne elementy komunikatu (komenda, typ obiektu i pola)
     * @return obiekt {@link ClientQuery} z gotowym komunikatem lub opisem błędu walidacji
     */
    public static ClientQuery buildQuery(Object... parts) {
        if (parts == null || parts.length == 0) {
            return new ClientQuery(false, "Brak treści żądania");
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i] == null ? "" : parts[i].toString();
            if (part.contains("|")) {
                return new ClientQuery(false, "Pola nie mogą zawierać znaku pionowej linii");
            }
            part = part.replace("\r", "").replace("\n", " ");
            if (i > 0) {
                sb.append('|');
            }
            sb.append(part);
        }
        return new ClientQuery(true, sb.toString());
    }
}
