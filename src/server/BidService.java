package server;

import java.time.LocalDateTime;

import model.Auction;
import model.Bid;
import model.User;

/**
 * Serwis obsługujący składanie ofert z pełną walidacją biznesową oraz pobieranie
 * historii ofert złożonych przez zalogowanego użytkownika.
 */
public class BidService implements Service {

    private final AppService appService;

    /**
     * Tworzy serwis ofert powiązany z {@link AppService}.
     *
     * @param appService centralny serwis aplikacji
     */
    public BidService(AppService appService) {
        this.appService = appService;
    }

    /** {@inheritDoc} */
    @Override
    public ServiceResponse handleMessage(String command, String message, User sessionUser) {
        return switch (command) {
            case "GET_MY_BIDS" -> getMyBids(message, sessionUser);
            case "PLACE_BID" -> placeBid(message, sessionUser);
            default -> new ServiceResponse("ERROR|Nieznana komenda");
        };
    }

    private ServiceResponse getMyBids(String message, User user) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 1) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        String result = "MY_BIDS";
        for (Bid bid : appService.getBids()) {
            if (bid.getUserLogin().equals(user.getLogin())) {
                result += "|" + bid.toString();
            }
        }
        return new ServiceResponse(result);
    }

    private ServiceResponse placeBid(String message, User sessionUser) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 5 || !parts[1].equals("BID")) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }

        int amount;
        int auctionId;
        try {
            amount = Integer.parseInt(parts[3]);
            auctionId = Integer.parseInt(parts[4]);
        } catch (NumberFormatException e) {
            return new ServiceResponse("ERROR|Nieprawidłowa kwota lub ID aukcji");
        }
        if (amount <= 0) {
            return new ServiceResponse("ERROR|Kwota musi być większa od 0");
        }

        Auction auction = null;
        for (Auction a : appService.getAuctions()) {
            if (a.getId() == auctionId) {
                auction = a;
                break;
            }
        }
        if (auction == null) {
            return new ServiceResponse("ERROR|Aukcja nie istnieje");
        }
        if (!auction.isActive() || (auction.getEndTime() != null && !auction.getEndTime().isAfter(LocalDateTime.now()))) {
            return new ServiceResponse("ERROR|Aukcja jest zakończona");
        }
        if (auction.getUserLogin().equals(sessionUser.getLogin())) {
            return new ServiceResponse("ERROR|Nie możesz licytować własnej aukcji");
        }
        if (sessionUser.getLogin().equals(auction.getWinnerLogin())) {
            return new ServiceResponse("ERROR|Już prowadzisz w tej aukcji");
        }

        boolean hasWinner = auction.getWinnerLogin() != null && !auction.getWinnerLogin().isEmpty();
        long minAmount = hasWinner ? (long) auction.getCurrentPrice() + auction.getStep() : auction.getStartingPrice();
        if (amount < minAmount) {
            return new ServiceResponse("ERROR|Minimalna kwota to " + minAmount + " zł");
        }

        auction.setCurrentPrice(amount);
        auction.setWinnerLogin(sessionUser.getLogin());
        appService.getBids().add(
            new Bid(
                appService.nextBidId(),
                amount,
                auction.getId(),
                auction.getTitle(),
                sessionUser.getLogin(),
                LocalDateTime.now().withNano(0)
            ));
        appService.save();

        String result = "AUCTION_DETAILS|" + auction.toString();
        for (Bid b : appService.getBids()) {
            if (b.getAuctionId() == auction.getId()) {
                result += "|" + b.toString();
            }
        }
        return new ServiceResponse(result, "EVENT|AUCTION_UPDATED|" + auction.getId() + "|" + sessionUser.getLogin());
    }
}
