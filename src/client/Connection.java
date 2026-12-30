package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class Connection {
    private static String host = "localhost";
    private static int port = 5002;

    private static Socket socket;
    private static PrintWriter out;
    private static BufferedReader in;
    private static final BlockingQueue<String> responses = new LinkedBlockingQueue<>();

    public static void connect(String host, int port) {
        Connection.host = host;
        Connection.port = port;
        connect();
    }

    public static void connect() {
        try {
            socket = new Socket(host, port);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            startListenerThread();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void startListenerThread() {
        Thread listener = new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    System.out.println("serwer:" + line);
                    if (line.startsWith("EVENT|")) {
                        GUI.notifyCurrentView(line);
                    } else {
                        responses.offer(line);
                    }
                }
            } catch (IOException e) {
                responses.offer("ERROR|Połączenie z serwerem zostało zerwane");
            }
        });
        listener.setDaemon(true);
        listener.start();
    }

    public static synchronized String sendAndReceive(String message) {
        try {
            if (socket == null || socket.isClosed()) {
                connect();
            }
            if (out == null || in == null) {
                return "ERROR|Brak połączenia z serwerem";
            }
            System.out.println("client:" + message);
            out.println(message);
            return responses.take();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "ERROR|Błąd połączenia";
        }
    }

    public static void close() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
