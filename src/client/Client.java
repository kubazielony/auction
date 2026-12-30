package client;

import javax.swing.SwingUtilities;

/**
 * Punkt wejścia aplikacji klienckiej z interfejsem graficznym Swing.
 * Opcjonalnie przyjmuje adres hosta i port serwera jako argumenty wiersza poleceń
 * oraz uruchamia okno logowania w wątku Swing EDT.
 */
public class Client {
    private Client() {}

    /**
     * Uruchamia klienta aukcyjnego.
     *
     * @param args opcjonalne argumenty: {@code args[0]} – adres hosta serwera,
     *             {@code args[1]} – numer portu TCP
     */
    public static void main(String[] args) {
        if (args.length >= 1) {
            String host = args[0];
            int port = 5002;
            if (args.length >= 2) {
                try {
                    port = Integer.parseInt(args[1]);
                } catch (NumberFormatException e) {
                    System.err.println("Nieprawidłowy port: " + args[1] + ", używam domyślnego: " + port);
                }
            }
            Connection.setServerAddress(host, port);
        }
        SwingUtilities.invokeLater(() -> GUI.setViewLogin());
    }
}
