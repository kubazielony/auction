package server;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Consumer;

import model.*;

/**
 * Centralny koordynator stanu i logiki biznesowej serwera aukcyjnego.
 * Zarządza współdzielonymi kolekcjami z użyciem {@link ReentrantReadWriteLock},
 * deleguje komendy polimorficznie do implementacji {@link Service} oraz cyklicznie
 * zamyka wygasłe aukcje w osobnym wątku harmonogramu.
 */
public class AppService {
    private final String dataPath;
    private final List<User> users = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();
    private final List<Auction> auctions = new ArrayList<>();
    private final List<Bid> bids = new ArrayList<>();
    private int auctionIdCounter = 0;
    private int bidIdCounter = 0;

    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
    private volatile Consumer<String> broadcaster;

    private final Map<String, Service> commandHandlers = new HashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    /**
     * Tworzy serwis aplikacyjny, wczytuje stan z pliku danych, zamyka przeterminowane aukcje
     * oraz uruchamia cykliczny zegar zamykania aukcji co 1 sekundę.
     *
     * @param dataPath ścieżka do pliku przechowującego dane systemu
     */
    public AppService(String dataPath) {
        this.dataPath = dataPath;
        registerServices();
        DataService.loadData(dataPath, this);
        if (users.isEmpty()) {
            users.add(new User("admin", "Admin123", "Administrator", "Systemu", true, false));
            save();
        }
        closeExpiredAuctions();
        scheduler.scheduleAtFixedRate(this::closeExpiredAuctions, 1, 1, TimeUnit.SECONDS);
    }

    private void registerServices() {
        Service userService = new UserService(this);
        Service auctionService = new AuctionService(this);
        Service categoryService = new CategoryService(this);
        Service bidService = new BidService(this);
        Service reportService = new ReportService(this);

        for (String cmd : List.of("LOGIN", "REGISTER", "LOGOUT", "GET_USERS", "BLOCK_USER", "UNBLOCK_USER")) {
            commandHandlers.put(cmd, userService);
        }
        for (String cmd : List.of("GET_AUCTIONS", "GET_MY_AUCTIONS", "VIEW_AUCTION", "CREATE_AUCTION", "DELETE_AUCTION", "GET_WON_AUCTIONS")) {
            commandHandlers.put(cmd, auctionService);
        }
        for (String cmd : List.of("GET_CATEGORIES", "ADD_CATEGORY", "DELETE_CATEGORY")) {
            commandHandlers.put(cmd, categoryService);
        }
        for (String cmd : List.of("GET_MY_BIDS", "PLACE_BID")) {
            commandHandlers.put(cmd, bidService);
        }
        commandHandlers.put("GET_REPORTS", reportService);
    }

    /**
     * Ustawia funkcję rozsyłającą zdarzenia do zalogowanych klientów.
     *
     * @param broadcaster odbiorca komunikatów zdarzeń (np. {@code connection::broadcast})
     */
    public void setBroadcaster(Consumer<String> broadcaster) {
        this.broadcaster = broadcaster;
    }

    /**
     * Zwraca ścieżkę do pliku danych używanego przez serwer.
     *
     * @return ścieżka do pliku danych
     */
    public String getDataPath() {
        return dataPath;
    }

    List<User> getUsers() {
        return users;
    }

    List<Category> getCategories() {
        return categories;
    }

    List<Auction> getAuctions() {
        return auctions;
    }

    List<Bid> getBids() {
        return bids;
    }

    int nextAuctionId() {
        return auctionIdCounter++;
    }

    int nextBidId() {
        return bidIdCounter++;
    }

    void setAuctionIdCounter(int auctionIdCounter) {
        this.auctionIdCounter = auctionIdCounter;
    }

    void setBidIdCounter(int bidIdCounter) {
        this.bidIdCounter = bidIdCounter;
    }

    /**
     * Zatrzymuje wątek harmonogramu odpowiedzialny za automatyczne zamykanie aukcji.
     */
    public void shutdown() {
        scheduler.shutdownNow();
    }

    /**
     * Zapisuje bieżący stan wszystkich modeli i liczników identyfikatorów do pliku danych.
     */
    public void save() {
        Lock writeLock = rwLock.writeLock();
        writeLock.lock();
        try {
            List<Model> all = new ArrayList<>();
            all.addAll(users);
            all.addAll(categories);
            all.addAll(auctions);
            all.addAll(bids);
            DataService.saveData(dataPath, all, auctionIdCounter, bidIdCounter);
        } finally {
            writeLock.unlock();
        }
    }

    private void broadcastEvent(String event) {
        Consumer<String> b = broadcaster;
        if (b != null && event != null) {
            b.accept(event);
        }
    }

    private void closeExpiredAuctions() {
        try {
            List<String> closedEvents = new ArrayList<>();
            Lock writeLock = rwLock.writeLock();
            writeLock.lock();
            try {
                LocalDateTime now = LocalDateTime.now();
                for (Auction auction : auctions) {
                    if (auction.isActive() && auction.getEndTime() != null && !auction.getEndTime().isAfter(now)) {
                        auction.setActive(false);
                        String winner = auction.getWinnerLogin() == null ? "" : auction.getWinnerLogin();
                        closedEvents.add("EVENT|AUCTION_CLOSED|"
                                + auction.getId() + "|"
                                + auction.getTitle() + "|"
                                + auction.getCurrentPrice() + "|"
                                + winner);
                    }
                }
                if (!closedEvents.isEmpty()) {
                    save();
                }
            } finally {
                writeLock.unlock();
            }
            for (String event : closedEvents) {
                broadcastEvent(event);
            }
        } catch (Exception e) {
            System.err.println("Błąd podczas zamykania wygasłych aukcji: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private boolean isWriteCommand(String command) {
        return switch (command) {
            case
                "REGISTER",
                "CREATE_AUCTION",
                "DELETE_AUCTION",
                "ADD_CATEGORY",
                "DELETE_CATEGORY",
                "BLOCK_USER",
                "UNBLOCK_USER",
                "PLACE_BID" -> true;
            default -> false;
        };
    }

    /**
     * Przetwarza pojedynczy komunikat tekstowy od klienta z zachowaniem spójności współbieżnej.
     * Komendy odczytu korzystają z blokady współdzielonej ({@code readLock}), natomiast komendy
     * modyfikujące stan z blokady wyłącznej ({@code writeLock}). Ewentualne zdarzenie
     * rozgłaszane jest dopiero po zwolnieniu blokady.
     *
     * @param message     surowy komunikat tekstowy od klienta
     * @param sessionUser aktualnie zalogowany użytkownik sesji lub {@code null}
     * @return odpowiedź protokołu do odesłania klientowi
     */
    public String handleMessage(String message, User sessionUser) {
        if (message == null) {
            return "ERROR|Puste żądanie";
        }
        String sanitized = message.replace("\r", "").replace("\n", " ");
        String command = Model.parseCommand(sanitized);

        ServiceResponse result;
        Lock lock = isWriteCommand(command) ? rwLock.writeLock() : rwLock.readLock();
        lock.lock();
        try {
            Service handler = commandHandlers.get(command);
            if (handler == null) {
                result = new ServiceResponse("ERROR|Nieznana komenda");
            } else if (command.equals("LOGIN") || command.equals("REGISTER") || command.equals("LOGOUT")) {
                result = handler.handleMessage(command, sanitized, sessionUser);
            } else if (sessionUser == null) {
                result = new ServiceResponse("ERROR|Brak autoryzacji");
            } else if (isUserBlocked(sessionUser.getLogin())) {
                result = new ServiceResponse("ERROR|Konto jest zablokowane");
            } else {
                result = handler.handleMessage(command, sanitized, sessionUser);
            }
        } finally {
            lock.unlock();
        }

        if (result.getEvent() != null) {
            broadcastEvent(result.getEvent());
        }
        return result.getResponse();
    }

    private boolean isUserBlocked(String login) {
        for (User u : users) {
            if (u.getLogin().equals(login) && u.isBlocked()) {
                return true;
            }
        }
        return false;
    }
}
