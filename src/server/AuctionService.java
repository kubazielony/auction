package server;

import java.time.LocalDateTime;
import java.util.List;

import model.Auction;
import model.Bid;
import model.Category;
import model.User;

/**
 * Serwis obsługujący operacje na aukcjach: przeglądanie katalogu, moich i wygranych aukcji,
 * wyświetlanie szczegółów z historią ofert, wystawianie nowych aukcji oraz ich usuwanie.
 */
public class AuctionService implements Service {
    private final AppService appService;

    /**
     * Tworzy serwis aukcji powiązany z {@link AppService}.
     *
     * @param appService centralny serwis aplikacji
     */
    public AuctionService(AppService appService) {
        this.appService = appService;
    }

    /** {@inheritDoc} */
    @Override
    public ServiceResponse handleMessage(String command, String message, User sessionUser) {
        return switch (command) {
            case "GET_AUCTIONS" -> getAuctions(message, sessionUser);
            case "GET_MY_AUCTIONS" -> getMyAuctions(message, sessionUser);
            case "GET_WON_AUCTIONS" -> getWonAuctions(message, sessionUser);
            case "DELETE_AUCTION" -> deleteAuction(message, sessionUser);
            case "VIEW_AUCTION" -> viewAuction(message, sessionUser);
            case "CREATE_AUCTION" -> createAuction(message, sessionUser);
            default -> new ServiceResponse("ERROR|Nieznana komenda");
        };
    }

    private ServiceResponse getAuctions(String message, User sessionUser) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 1) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        String result = "AUCTIONS";
        List<Auction> auctions = appService.getAuctions();
        for (Auction auction : auctions) {
            if (auction.getUserLogin().equals(sessionUser.getLogin())) {
                continue;
            }
            result += "|" + auction.toString();
        }
        List<Category> categories = appService.getCategories();
        for (Category category : categories) {
            result += "|" + category.toString();
        }
        return new ServiceResponse(result);
    }

    private ServiceResponse getMyAuctions(String message, User sessionUser) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 1) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        String result = "AUCTIONS";
        List<Auction> auctions = appService.getAuctions();
        for (Auction auction : auctions) {
            if (auction.getUserLogin().equals(sessionUser.getLogin())) {
                result += "|" + auction.toString();
            }
        }
        return new ServiceResponse(result);
    }

    private ServiceResponse getWonAuctions(String message, User sessionUser) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 1) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        String result = "AUCTIONS";
        for (Auction auction : appService.getAuctions()) {
            if (!auction.isActive() && sessionUser.getLogin().equals(auction.getWinnerLogin())) {
                result += "|" + auction.toString();
            }
        }
        return new ServiceResponse(result);
    }

    private ServiceResponse createAuction(String message, User sessionUser) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 13 || !parts[1].equals("AUCTION")) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }

        int startingPrice;
        int step;
        try {
            startingPrice = Integer.parseInt(parts[8]);
            step = Integer.parseInt(parts[10]);
        } catch (NumberFormatException e) {
            return new ServiceResponse("ERROR|Cena wywoławcza i kwota przebicia muszą być liczbami całkowitymi");
        }

        Auction auction = new Auction().toObject(message);
        String title = auction.getTitle().trim();
        String description = auction.getDescription().trim();
        String category = auction.getCategory().trim();

        if (title.isEmpty() || title.length() > 50) {
            return new ServiceResponse("ERROR|Tytuł musi mieć od 1 do 50 znaków");
        }
        if (description.isEmpty() || description.length() > 150) {
            return new ServiceResponse("ERROR|Opis musi mieć od 1 do 150 znaków");
        }
        if (category.isEmpty() || category.length() > 30) {
            return new ServiceResponse("ERROR|Nieprawidłowa kategoria");
        }
        boolean categoryExists = false;
        for (Category c : appService.getCategories()) {
            if (c.getName().equals(category)) {
                categoryExists = true;
                break;
            }
        }
        if (!categoryExists) {
            return new ServiceResponse("ERROR|Wybrana kategoria nie istnieje");
        }
        if (startingPrice <= 0) {
            return new ServiceResponse("ERROR|Cena wywoławcza musi być większa od 0");
        }
        if (step <= 0) {
            return new ServiceResponse("ERROR|Min. kwota przebicia musi być większa od 0");
        }
        if (auction.getEndTime() == null || !auction.getEndTime().isAfter(LocalDateTime.now())) {
            return new ServiceResponse("ERROR|Data zakończenia musi być w przyszłości");
        }

        auction.setTitle(title);
        auction.setDescription(description);
        auction.setCategory(category);
        auction.setStartingPrice(startingPrice);
        auction.setCurrentPrice(startingPrice);
        auction.setStep(step);
        auction.setUserLogin(sessionUser.getLogin());
        auction.setWinnerLogin("");
        auction.setId(appService.nextAuctionId());
        auction.setActive(true);
        appService.getAuctions().add(auction);
        appService.save();
        return new ServiceResponse("MY_AUCTIONS", "EVENT|AUCTIONS_CHANGED");
    }

    private ServiceResponse viewAuction(String message, User sessionUser) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 3 || !parts[1].equals("AUCTION")) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        int auctionId;
        try {
            auctionId = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            return new ServiceResponse("ERROR|Nieprawidłowe ID aukcji");
        }

        String result = "";
        for (Auction a : appService.getAuctions()) {
            if (a.getId() == auctionId) {
                result = "AUCTION_DETAILS|" + a.toString();
                break;
            }
        }
        if (result.isEmpty()) {
            return new ServiceResponse("ERROR|Aukcja niedostępna");
        }
        for (Bid b : appService.getBids()) {
            if (b.getAuctionId() == auctionId) {
                result += "|" + b.toString();
            }
        }
        return new ServiceResponse(result);
    }

    private ServiceResponse deleteAuction(String message, User sessionUser) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 3 || !parts[1].equals("AUCTION")) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        int auctionId;
        try {
            auctionId = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            return new ServiceResponse("ERROR|Nieprawidłowe ID aukcji");
        }

        for (Auction a : appService.getAuctions()) {
            if (a.getId() == auctionId) {
                if (!sessionUser.isAdmin() && !a.getUserLogin().equals(sessionUser.getLogin())) {
                    return new ServiceResponse("ERROR|Brak uprawnień");
                }
                appService.getAuctions().remove(a);
                appService.getBids().removeIf(bid -> bid.getAuctionId() == a.getId());
                appService.save();
                return new ServiceResponse("AUCTIONS", "EVENT|AUCTION_DELETED|" + a.getId() + "|" + sessionUser.getLogin());
            }
        }
        return new ServiceResponse("ERROR|Aukcja nie istnieje");
    }
}
