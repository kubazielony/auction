package server;

import java.util.List;

import model.Auction;
import model.Bid;
import model.Category;
import model.User;

public class AuctionService {
    private final AppService appService;

    public AuctionService(AppService appService) {
        this.appService = appService;
    }

    public String handleMessage(String command, String message, User sessionUser) {
        return switch (command) {
            case "GET_AUCTIONS" -> getAuctions(sessionUser);
            case "GET_MY_AUCTIONS" -> getMyAuctions(sessionUser);
            case "GET_WON_AUCTIONS" -> getWonAuctions(sessionUser);
            case "DELETE_AUCTION" -> deleteAuction(message, sessionUser);
            case "VIEW_AUCTION" -> viewAuction(message, sessionUser);
            case "CREATE_AUCTION" -> createAuction(message, sessionUser);
            default -> "ERROR|Nieznana komenda";
        };
    }

    public synchronized String getAuctions(User sessionUser) {
        String result = "AUCTIONS";
        List<Auction> auctions = appService.auctions;
        for (Auction auction : auctions) {
            if (auction.getUserLogin().equals(sessionUser.getLogin())){
                continue;
            }
            result += "|" + auction.toString();
        }
        List<Category> categories = appService.categories;
        for (Category category : categories){
            result += "|" + category.toString();
        }
        return result;
    }

    public synchronized String getMyAuctions(User sessionUser) {
        String result = "AUCTIONS";
        List<Auction> auctions = appService.auctions;
        for (Auction auction : auctions) {
            if (auction.getUserLogin().equals(sessionUser.getLogin())){
                result += "|" + auction.toString();
            }
        }
        return result;
    }

    public synchronized String getWonAuctions(User sessionUser) {
        String result = "AUCTIONS";
        for (Auction auction : appService.auctions) {
            if (!auction.isActive() && sessionUser.getLogin().equals(auction.getWinnerLogin())) {
                result += "|" + auction.toString();
            }
        }
        return result;
    }

    public synchronized String createAuction(String message, User sessionUser) {
        Auction auction = new Auction().toObject(message);
        auction.setUserLogin(sessionUser.getLogin());
        auction.setId(appService.auctionIdCounter);
        auction.setActive(true);
        appService.auctionIdCounter++;
        appService.auctions.add(auction);
        appService.save();
        Connection.broadcast("EVENT|AUCTIONS_CHANGED");
        return "MY_AUCTIONS";
    }

    public synchronized String viewAuction(String message, User sessionUser) {
        String result = "";
        Auction auction = new Auction().toObject(message);
        for (Auction a : appService.auctions) {
            if (a.getId() == auction.getId()) {
                result = "AUCTION_DETAILS|" + a.toString();
                break;
            }
        }
        if (result.isEmpty()) {
            return "ERROR|Aukcja niedostepna";
        }
        for (Bid b : appService.bids) {
            if (b.getAuctionId() == auction.getId()) {
                result += "|" + b.toString();
            }
        }
        return result;
    }

    public synchronized String deleteAuction(String message, User sessionUser) {
        Auction auction = new Auction().toObject(message);
        for (Auction a : appService.auctions) {
            if (a.getId() == auction.getId()) {
                if (!sessionUser.isAdmin() && !a.getUserLogin().equals(sessionUser.getLogin())) {
                    return "ERROR|Brak uprawnien";
                }
                appService.auctions.remove(a);
                appService.bids.removeIf(bid -> bid.getAuctionId() == a.getId());
                appService.save();
                Connection.broadcast("EVENT|AUCTIONS_CHANGED");
                return "AUCTIONS";
            }
        }
        return "ERROR|Aukcja nieistnieje";
    }
}   
