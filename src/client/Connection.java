package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

/**
 * Warstwa komunikacji sieciowej klienta z serwerem po protokole TCP.
 * Utrzymuje wątek nasłuchujący zdarzenia ({@code client-listener}), jednowątkową pulę
 * zapytań asynchronicznych ({@code client-request}) oraz parowanie żądanie–odpowiedź
 * z timeoutem za pomocą {@link CompletableFuture}.
 */
public class Connection {
    private static final int TIMEOUT_SECONDS = 5;
    private static final Object stateLock = new Object();

    private Connection() {}
    private static final ExecutorService requestExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "client-request");
        t.setDaemon(true);
        return t;
    });

    private static String host = "localhost";
    private static int port = 5002;

    private static Socket socket;
    private static PrintWriter out;
    private static BufferedReader in;
    private static CompletableFuture<String> pendingResponse;

    /**
     * Ustawia docelowy adres hosta i port serwera bez natychmiastowego nawiązywania połączenia.
     *
     * @param host adres hosta serwera
     * @param port numer portu TCP serwera
     */
    public static void setServerAddress(String host, int port) {
        Connection.host = host;
        Connection.port = port;
    }

    /**
     * Ustawia adres serwera i natychmiast nawiązuje połączenie TCP.
     *
     * @param host adres hosta serwera
     * @param port numer portu TCP serwera
     */
    public static void connect(String host, int port) {
        Connection.host = host;
        Connection.port = port;
        connect();
    }

    /**
     * Wysyła zapytanie asynchronicznie poza wątkiem Swing EDT i przekazuje odpowiedź
     * do callbacka w wątku EDT przez {@link SwingUtilities#invokeLater(Runnable)}.
     *
     * @param message    komunikat protokołu do wysłania
     * @param onResponse funkcja wywoływana po otrzymaniu odpowiedzi (na EDT)
     */
    public static void sendAsync(String message, Consumer<String> onResponse) {
        requestExecutor.submit(() -> {
            String response = sendAndReceive(message);
            if (onResponse != null) {
                SwingUtilities.invokeLater(() -> onResponse.accept(response));
            }
        });
    }

    /**
     * Nawiązuje połączenie TCP z serwerem (kodowanie UTF-8) i uruchamia wątek nasłuchujący.
     */
    public static void connect() {
        close();
        try {
            Socket newSocket = new Socket(host, port);
            PrintWriter newOut = new PrintWriter(
                    new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8), true);
            BufferedReader newIn = new BufferedReader(
                    new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8));
            synchronized (stateLock) {
                socket = newSocket;
                out = newOut;
                in = newIn;
            }
            startListenerThread(newSocket, newIn);
        } catch (IOException e) {
            System.err.println("Nie udało się połączyć z serwerem " + host + ":" + port + " (" + e.getMessage() + ")");
        }
    }

    private static void startListenerThread(Socket mySocket, BufferedReader myIn) {
        Thread listener = new Thread(() -> {
            try {
                String line;
                while ((line = myIn.readLine()) != null) {
                    System.out.println("serwer:" + line);
                    if (line.startsWith("EVENT|")) {
                        GUI.notifyCurrentView(line);
                    } else {
                        CompletableFuture<String> pending;
                        synchronized (stateLock) {
                            pending = pendingResponse;
                            pendingResponse = null;
                        }
                        if (pending != null) {
                            pending.complete(line);
                        }
                    }
                }
            } catch (IOException e) {
            } finally {
                CompletableFuture<String> pending;
                synchronized (stateLock) {
                    pending = pendingResponse;
                    pendingResponse = null;
                    if (socket == mySocket) {
                        closeQuietly(socket);
                        socket = null;
                        out = null;
                        in = null;
                    }
                }
                if (pending != null) {
                    pending.complete("ERROR|Połączenie z serwerem zostało zerwane");
                }
            }
        }, "client-listener");
        listener.setDaemon(true);
        listener.start();
    }

    /**
     * Wysyła pojedyncze zapytanie do serwera i synchronicznie oczekuje na odpowiedź
     * (z maksymalnym czasem oczekiwania 5 s).
     *
     * @param message komunikat tekstowy protokołu
     * @return odpowiedź serwera lub komunikat {@code ERROR|...} w przypadku błędu połączenia/timeoutu
     */
    public static synchronized String sendAndReceive(String message) {
        boolean needConnect;
        synchronized (stateLock) {
            needConnect = (socket == null || socket.isClosed() || out == null || in == null);
        }
        if (needConnect) {
            connect();
        }

        CompletableFuture<String> future = new CompletableFuture<>();
        synchronized (stateLock) {
            if (out == null || in == null || socket == null || socket.isClosed()) {
                return "ERROR|Brak połączenia z serwerem";
            }
            pendingResponse = future;
            System.out.println("client:" + message);
            out.println(message);
            if (out.checkError()) {
                pendingResponse = null;
                closeQuietly(socket);
                socket = null;
                out = null;
                in = null;
                return "ERROR|Połączenie z serwerem zostało zerwane";
            }
        }

        try {
            return future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            synchronized (stateLock) {
                if (pendingResponse == future) {
                    pendingResponse = null;
                }
            }
            close();
            return "ERROR|Przekroczono czas oczekiwania na odpowiedź serwera";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            synchronized (stateLock) {
                if (pendingResponse == future) {
                    pendingResponse = null;
                }
            }
            return "ERROR|Przerwano oczekiwanie na odpowiedź serwera";
        } catch (ExecutionException e) {
            return "ERROR|Błąd komunikacji z serwerem";
        }
    }

    /**
     * Zamyka bieżące połączenie TCP z serwerem oraz odblokowuje ewentualne oczekujące żądanie.
     */
    public static void close() {
        CompletableFuture<String> pending;
        synchronized (stateLock) {
            pending = pendingResponse;
            pendingResponse = null;
            closeQuietly(socket);
            socket = null;
            out = null;
            in = null;
        }
        if (pending != null) {
            pending.complete("ERROR|Połączenie z serwerem zostało zamknięte");
        }
    }

    private static void closeQuietly(Socket s) {
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
            }
        }
    }
}
