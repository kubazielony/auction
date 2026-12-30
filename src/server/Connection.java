package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import model.User;

/**
 * Warstwa sieciowa serwera oparta na gniazdach TCP ({@link ServerSocket}/{@link Socket}).
 * Obsługuje wielu klientów równolegle w puli wątków oraz rozsyła zdarzenia do zalogowanych sesji.
 */
public class Connection {
    private final AppService appService;
    private final Map<PrintWriter, User> loggedInClients = new ConcurrentHashMap<>();
    private final ExecutorService clientPool = Executors.newCachedThreadPool();
    private volatile ServerSocket serverSocket;
    private volatile boolean running = false;

    /**
     * Tworzy menedżer połączeń serwera powiązany z logiką aplikacji.
     *
     * @param appService główny serwis aplikacyjny obsługujący komunikaty
     */
    public Connection(AppService appService) {
        this.appService = appService;
    }

    /**
     * Uruchamia nasłuchiwanie na wskazanym porcie TCP i przyjmuje połączenia klientów.
     *
     * @param port numer portu TCP, na którym nasłuchuje serwer
     */
    public void start(int port) {
        running = true;
        try (ServerSocket ss = new ServerSocket(port)) {
            serverSocket = ss;
            System.out.println("Serwer uruchomiony na porcie " + port + " (dane: " + appService.getDataPath() + ")");
            while (running) {
                Socket clientSocket = ss.accept();
                clientPool.submit(() -> handleClient(clientSocket));
            }
        } catch (IOException e) {
            if (running) {
                e.printStackTrace();
            }
        }
    }

    /**
     * Zatrzymuje nasłuchiwanie serwera, zamyka gniazdo oraz kończy pracę puli wątków klientów.
     */
    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        clientPool.shutdownNow();
    }

    /**
     * Rozsyła komunikat zdarzenia do wszystkich aktualnie zalogowanych klientów.
     * Martwe połączenia wykryte podczas zapisu są usuwane z mapy aktywnych sesji.
     *
     * @param message treść komunikatu zdarzenia (np. {@code EVENT|...})
     */
    public void broadcast(String message) {
        for (PrintWriter writer : loggedInClients.keySet()) {
            boolean failed;
            synchronized (writer) {
                writer.println(message);
                failed = writer.checkError();
            }
            if (failed) {
                loggedInClients.remove(writer);
            }
        }
    }

    private void handleClient(Socket clientSocket) {
        PrintWriter writerRef = null;
        User sessionUser = null;
        try (Socket socket = clientSocket;
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
            writerRef = out;
            String message;
            while ((message = in.readLine()) != null) {
                String response;
                try {
                    response = appService.handleMessage(message, sessionUser);
                } catch (Exception e) {
                    System.err.println("Błąd podczas obsługi komunikatu: " + e.getMessage());
                    e.printStackTrace();
                    response = "ERROR|Wewnętrzny błąd serwera";
                }

                if (response.startsWith("LOGIN_OK|")) {
                    sessionUser = new User().toObject(response);
                    loggedInClients.put(out, sessionUser);
                } else if (response.equals("LOGOUT_OK")) {
                    sessionUser = null;
                    loggedInClients.remove(out);
                }

                synchronized (out) {
                    out.println(response);
                }
            }
        } catch (IOException e) {
            if (running) {
                String who = sessionUser != null ? sessionUser.getLogin() : "niezalogowany";
                System.out.println("Klient rozłączony (" + who + "): " + e.getMessage());
            }
        } finally {
            if (writerRef != null) {
                loggedInClients.remove(writerRef);
            }
        }
    }
}
