package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import model.User;

public class Connection {
    private static final List<PrintWriter> clientWriters = new CopyOnWriteArrayList<>();

    public static void start(int port) {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                new Thread(() -> handleClient(clientSocket)).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void broadcast(String message) {
        for (PrintWriter writer : clientWriters) {
            synchronized (writer) {
                writer.println(message);
            }
        }
    }

    private static void handleClient(Socket clientSocket) {
        PrintWriter writerRef = null;
        try (Socket socket = clientSocket;
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {
            writerRef = out;
            clientWriters.add(out);
            User sessionUser = null;
            String message;
            while ((message = in.readLine()) != null) {
                String response = Server.appService.handleMessage(message, sessionUser);
                if (response.startsWith("LOGIN_OK|")) {
                    sessionUser = new User().toObject(response);
                } else if (response.equals("LOGOUT_OK")) {
                    sessionUser = null;
                }
                synchronized (out) {
                    out.println(response);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (writerRef != null) {
                clientWriters.remove(writerRef);
            }
        }
    }
}
