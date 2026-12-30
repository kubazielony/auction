package server;

import model.*;
import java.util.ArrayList;
import java.util.List;

public class ReportService {

    private final AppService appService;

    public ReportService(AppService appService){
        this.appService = appService;
    }

    public String handleMessage(String command, String message, User sessionUser) {
        return switch (command) {
            case "GET_REPORTS" -> generateReport(sessionUser);
            default -> "ERROR|Nieznana komenda";
        };
    }

    private String generateReport(User sessionUser){
        if(!sessionUser.isAdmin()){
            return "ERROR|Brak uprawnien";
        }
        String result = "REPORTS";
        List<Auction> auctions = new ArrayList<>(appService.auctions);
        auctions.sort((a, b) -> Integer.compare(b.getCurrentPrice(), a.getCurrentPrice()));
        List<Auction> top5 = new ArrayList<>(auctions.subList(0, Math.min(5, auctions.size())));
        for (Auction auction : top5){
            result += "|" + auction.toString();
        }
        for (Category category : appService.categories) {
            result += "|" + category.toString();
        }
        String counts = "|COUNTS";
        String values = "|VALUES";
        int sumCount = 0;
        int sumValue = 0;
        for (Category category : appService.categories) {
            int count = 0;
            int totalValue = 0;
            for (Auction auction : appService.auctions) {
                if (!auction.isActive() && category.getName().equals(auction.getCategory())) {
                    count++;
                    totalValue += auction.getCurrentPrice();
                }
            }
            counts += "|" + count;
            values += "|" + totalValue;
            sumCount += count;
            sumValue += totalValue;
        }
        result += counts + values + "|SUMMARY|" + sumCount + "|" + sumValue;
        return result;
    }
}
