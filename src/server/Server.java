package server;

/**
 * Punkt wejścia serwera systemu aukcyjnego.
 * Odczytuje opcjonalne argumenty uruchomienia (ścieżkę do pliku danych oraz port TCP),
 * inicjalizuje {@link AppService} i {@link Connection} oraz rejestruje shutdown hook.
 */
public class Server {
    private static final String DEFAULT_DATA_PATH = "src/server/data.txt";
    private static final int DEFAULT_PORT = 5002;

    private Server() {}

    /**
     * Uruchamia serwer aukcyjny.
     *
     * @param args opcjonalne argumenty: {@code args[0]} – ścieżka pliku danych,
     *             {@code args[1]} – numer portu TCP
     */
    public static void main(String[] args) {
        String dataPath = DEFAULT_DATA_PATH;
        int port = DEFAULT_PORT;

        if (args.length >= 1) {
            dataPath = args[0];
        }
        if (args.length >= 2) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("Nieprawidłowy port: " + args[1] + ", używam domyślnego: " + port);
            }
        }

        AppService appService = new AppService(dataPath);
        Connection connection = new Connection(appService);
        appService.setBroadcaster(connection::broadcast);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Zamykanie serwera...");
            connection.stop();
            appService.shutdown();
        }));

        connection.start(port);
    }
}