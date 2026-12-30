package server;

import model.*;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Serwis generujący raporty administratora: liczbę i łączną wartość zakończonych aukcji
 * z podziałem na kategorie oraz zestawienie 5 najdroższych aukcji.
 */
public class ReportService implements Service {

    private final AppService appService;

    /**
     * Tworzy serwis raportów powiązany z {@link AppService}.
     *
     * @param appService centralny serwis aplikacji
     */
    public ReportService(AppService appService){
        this.appService = appService;
    }

    /** {@inheritDoc} */
    @Override
    public ServiceResponse handleMessage(String command, String message, User sessionUser) {
        return switch (command) {
            case "GET_REPORTS" -> generateReport(message, sessionUser);
            default -> new ServiceResponse("ERROR|Nieznana komenda");
        };
    }

    private ServiceResponse generateReport(String message, User sessionUser){
        if(!sessionUser.isAdmin()){
            return new ServiceResponse("ERROR|Brak uprawnień");
        }
        String[] parts = message.split("\\|", -1);
        if (parts.length != 1) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        StringBuilder result = new StringBuilder("REPORTS");

        List<Auction> biddedAuctions = new ArrayList<>();
        for (Auction a : appService.getAuctions()) {
            if (a.getWinnerLogin() != null && !a.getWinnerLogin().isEmpty()) {
                biddedAuctions.add(a);
            }
        }
        biddedAuctions.sort((a, b) -> Integer.compare(b.getCurrentPrice(), a.getCurrentPrice()));
        List<Auction> top5 = biddedAuctions.subList(0, Math.min(5, biddedAuctions.size()));
        for (Auction auction : top5) {
            result.append('|').append(auction.toString());
        }

        Set<String> reportCategories = new LinkedHashSet<>();
        for (Category category : appService.getCategories()) {
            reportCategories.add(category.getName());
        }
        for (Auction auction : appService.getAuctions()) {
            if (!auction.isActive() && auction.getCategory() != null && !auction.getCategory().isEmpty()) {
                reportCategories.add(auction.getCategory());
            }
        }

        for (String categoryName : reportCategories) {
            result.append('|').append(new Category(categoryName).toString());
        }

        StringBuilder counts = new StringBuilder("|COUNTS");
        StringBuilder values = new StringBuilder("|VALUES");
        long sumCount = 0;
        long sumValue = 0;
        for (String categoryName : reportCategories) {
            long count = 0;
            long totalValue = 0;
            for (Auction auction : appService.getAuctions()) {
                if (!auction.isActive() && categoryName.equals(auction.getCategory())) {
                    count++;
                    if (auction.getWinnerLogin() != null && !auction.getWinnerLogin().isEmpty()) {
                        totalValue += auction.getCurrentPrice();
                    }
                }
            }
            counts.append('|').append(count);
            values.append('|').append(totalValue);
            sumCount += count;
            sumValue += totalValue;
        }
        result.append(counts).append(values).append("|SUMMARY|").append(sumCount).append('|').append(sumValue);
        return new ServiceResponse(result.toString());
    }
}
