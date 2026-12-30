package server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import model.*;

public class DataService {

    public static void loadData(String path, AppService appService) {
        String content = DataService.readLines(path);
        String[] parts = content.split("\\|", -1);
        for (int i = 0; i < parts.length - 1; i++) {
            if (parts[i].equals("auction_id_counter")) {
                appService.auctionIdCounter = Model.parseInt(parts[i + 1]);
            } else if (parts[i].equals("bid_id_counter")) {
                appService.bidIdCounter = Model.parseInt(parts[i + 1]);
            }
        }

        List<Model> models = Model.toObjects(content);
        for (Model m : models) {
            if (m instanceof User u) {
                appService.users.add(u);
            }
            else if (m instanceof Category c) {
                appService.categories.add(c);
            }
            else if (m instanceof Auction a) {
                appService.auctions.add(a);
            }
            else if (m instanceof Bid b) {
                appService.bids.add(b);
            }
        }
    }

    public static synchronized void saveData(String filePath, List<Model> models, int auctionIdCounter, int bidIdCounter) {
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
            Files.write(path, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String readLines(String filePath) {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            return "";
        }
        try {
            return Files.readString(path, StandardCharsets.UTF_8)
                    .replace("\r", "")
                    .replace("\n", "|");
        } catch (IOException e) {
            e.printStackTrace();
            return "";
        }
    }
}
