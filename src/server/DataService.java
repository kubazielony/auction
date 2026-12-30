package server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import model.*;

/**
 * Klasa narzędziowa odpowiedzialna za trwały odczyt i atomowy zapis stanu serwera w pliku tekstowym.
 */
public class DataService {
    private DataService() {}

    /**
     * Wczytuje dane użytkowników, kategorii, aukcji, ofert oraz liczników ID z pliku tekstowego
     * (linia po linii w kodowaniu UTF-8).
     *
     * @param filePath   ścieżka do pliku danych
     * @param appService instancja {@link AppService}, do której trafiają wczytane dane
     */
    public static void loadData(String filePath, AppService appService) {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty()) {
                    continue;
                }
                if (line.startsWith("auction_id_counter|")) {
                    appService.setAuctionIdCounter(Model.parseInt(line.substring("auction_id_counter|".length())));
                } else if (line.startsWith("bid_id_counter|")) {
                    appService.setBidIdCounter(Model.parseInt(line.substring("bid_id_counter|".length())));
                } else if (line.startsWith("USER|")) {
                    appService.getUsers().add(new User().toObject(line));
                } else if (line.startsWith("CATEGORY|")) {
                    appService.getCategories().add(new Category().toObject(line));
                } else if (line.startsWith("AUCTION|")) {
                    appService.getAuctions().add(new Auction().toObject(line));
                } else if (line.startsWith("BID|")) {
                    appService.getBids().add(new Bid().toObject(line));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Zapisuje wszystkie modele oraz liczniki ID do pliku w sposób bezpieczny
     * (zapis do pliku tymczasowego {@code .tmp}, a następnie podmiana docelowego pliku).
     *
     * @param filePath         ścieżka docelowego pliku danych
     * @param models           lista wszystkich obiektów modelu do zapisania
     * @param auctionIdCounter aktualna wartość licznika ID aukcji
     * @param bidIdCounter     aktualna wartość licznika ID ofert
     */
    public static void saveData(String filePath, List<Model> models, int auctionIdCounter, int bidIdCounter) {
        List<String> lines = new ArrayList<>();
        lines.add("auction_id_counter|" + auctionIdCounter);
        lines.add("bid_id_counter|" + bidIdCounter);
        for (Model m : models) {
            lines.add(m.toString());
        }
        try {
            Path path = Paths.get(filePath);
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Path tempPath = path.resolveSibling(path.getFileName().toString() + ".tmp");
            Files.write(tempPath, lines, StandardCharsets.UTF_8);
            try {
                Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
