package server;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

import model.*;

public class AppService {
    public List<User> users = new ArrayList<>();
    public List<Category> categories = new ArrayList<>();
    public List<Auction> auctions = new ArrayList<>();
    public List<Bid> bids = new ArrayList<>();
    public int auctionIdCounter = 0;
    public int bidIdCounter = 0;

    public final ReentrantLock lock = new ReentrantLock();

    private final UserService userService = new UserService(this);
    private final AuctionService auctionService = new AuctionService(this);
    private final CategoryService categoryService = new CategoryService(this);
    private final BidService bidService = new BidService(this);
    private final ReportService reportService = new ReportService(this);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public AppService() {
        DataService.loadData(Server.datapath, this);
        scheduler.scheduleAtFixedRate(this::closeExpiredAuctions, 1, 1, TimeUnit.SECONDS);
    }

    public void save() {
        lock.lock();
        try {
            List<Model> all = new ArrayList<>();
            all.addAll(users);
            all.addAll(categories);
            all.addAll(auctions);
            all.addAll(bids);
            DataService.saveData(Server.datapath, all, auctionIdCounter, bidIdCounter);
        } finally {
            lock.unlock();
        }
    }

    private void closeExpiredAuctions() {
        List<Integer> closedIds = new ArrayList<>();
        lock.lock();
        try {
            LocalDateTime now = LocalDateTime.now();
            for (Auction auction : auctions) {
                if (auction.isActive() && auction.getEndTime() != null && !auction.getEndTime().isAfter(now)) {
                    auction.setActive(false);
                    closedIds.add(auction.getId());
                }
            }
            if (!closedIds.isEmpty()) {
                save();
            }
        } finally {
            lock.unlock();
        }
        for (int id : closedIds) {
            Connection.broadcast("EVENT|AUCTION_CLOSED|" + id);
        }
    }

    public String handleMessage(String message, User sessionUser) {
        String command = Model.parseCommand(message);

        lock.lock();
        try {
            if (command.equals("LOGIN") || command.equals("REGISTER") || command.equals("LOGOUT")) {
                return userService.handleMessage(command, message, sessionUser);
            }
            if (sessionUser == null) {
                return "ERROR|Brak autoryzacji";
            }
            for (User u : users) {
                if (u.getLogin().equals(sessionUser.getLogin()) && u.isBlocked()) {
                    return "ERROR|Konto jest zablokowane";
                }
            }
            return switch (command) {
                case
                    "GET_AUCTIONS",
                    "GET_MY_AUCTIONS",
                    "ADD_AUCTION",
                    "VIEW_AUCTION",
                    "CREATE_AUCTION",
                    "DELETE_AUCTION",
                    "GET_WON_AUCTIONS" -> auctionService.handleMessage(command, message, sessionUser);

                case
                    "GET_CATEGORIES",
                    "DELETE_CATEGORY",
                    "ADD_CATEGORY" -> categoryService.handleMessage(command, message, sessionUser);

                case
                    "GET_USERS",
                    "BLOCK_USER",
                    "UNBLOCK_USER" -> userService.handleMessage(command, message, sessionUser);

                case
                    "GET_MY_BIDS",
                    "PLACE_BID" -> bidService.handleMessage(command, message, sessionUser);
                
                case "GET_REPORTS" -> reportService.handleMessage(command, message, sessionUser);

                default -> "ERROR|Nieznana komenda";
            };
        } finally {
            lock.unlock();
        }
    }
}
