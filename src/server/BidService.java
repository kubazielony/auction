package server;

import java.time.LocalDateTime;

import model.Auction;
import model.Bid;
import model.User;

public class BidService {

    private final AppService appService;

    public BidService(AppService appService) {
        this.appService = appService;
    }

    public String handleMessage(String command, String message, User sessionUser) {
        return switch (command) {
            case "GET_MY_BIDS" -> getMyBids(sessionUser);
            case "PLACE_BID" -> placeBid(message, sessionUser);
            default -> "ERROR|Nieznana komenda";
        };
    }

    private synchronized String getMyBids(User user) {
        String result = "MY_BIDS";
        for (Bid bid : appService.bids) {
            if (bid.getUserLogin().equals(user.getLogin())) {
                result += "|" + bid.toString();
            }
        }
        return result;
    }

    private synchronized String placeBid(String message, User sessionUser) {
        Bid bid = new Bid().toObject(message);
        Auction auction = null;
        for (Auction a : appService.auctions) {
            if (a.getId() == bid.getAuctionId()) {
                auction = a;
                break;
            }
        }
        if (auction == null) {
            return "ERROR|Aukcja nie istnieje";
        }
        if (!auction.isActive() || (auction.getEndTime() != null && !auction.getEndTime().isAfter(LocalDateTime.now()))) {
            return "ERROR|Aukcja jest zakończona";
        }
        if (auction.getUserLogin().equals(sessionUser.getLogin())) {
            return "ERROR|Nie możesz licytować własnej aukcji";
        }
        if (sessionUser.getLogin().equals(auction.getWinnerLogin())) {
            return "ERROR|Już prowadzisz w tej aukcji";
        }

        boolean hasWinner = auction.getWinnerLogin() != null && !auction.getWinnerLogin().isEmpty();
        int minAmount = hasWinner ? auction.getCurrentPrice() + auction.getStep() : auction.getStartingPrice();
        if (bid.getAmount() < minAmount) {
            return "ERROR|Minimalna kwota to " + minAmount + " zł";
        }

       
        auction.setCurrentPrice(bid.getAmount());
        auction.setWinnerLogin(sessionUser.getLogin());
        appService.bids.add(
            new Bid(
                appService.bidIdCounter++,
                bid.getAmount(),
                auction.getId(),
                auction.getTitle(),
                sessionUser.getLogin(),
                LocalDateTime.now().withNano(0)
            ));
        appService.save();
        Connection.broadcast("EVENT|AUCTION_UPDATED|" + auction.getId());

        String result = "AUCTION_DETAILS|" + auction.toString();
        for (Bid b : appService.bids) {
            if (b.getAuctionId() == auction.getId()) {
                result += "|" + b.toString();
            }
        }
        return result;
    }
}
