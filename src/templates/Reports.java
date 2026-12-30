package templates;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;

import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.*;
import model.Error;

public class Reports extends Panel implements ServerListener {
    private static final double[] CATEGORY_COL_WEIGHTS = { 1.6, 1.0, 1.0 };
    private static final double[] TOP_AUCTIONS_COL_WEIGHTS = { 0.35, 1.6, 1.0, 0.9, 1.0, 0.6 };

    private final Panel body = new Panel(new BorderLayout());
    private final Panel content = new Panel();
    private final Panel categoryTable = new Panel(new GridLayout(0, 1, 0, 4));
    private final Panel topAuctionsTable = new Panel(new GridLayout(0, 1, 0, 4));
    private final ErrorLabel errorLabel = new ErrorLabel(" ");
    private List<Auction> topAuctions = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    private int[][] stats = new int[0][0];
    private int[] categoriesSummary = new int[2];

    public Reports(User user) {
        this.handleMessage(Connection.sendAndReceive("GET_REPORTS"));
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        HeaderLabel categoryTitle = new HeaderLabel("Zakończone aukcje według kategorii");
        categoryTitle.setBorder(BorderFactory.createEmptyBorder(0, 4, 8, 4));
        categoryTitle.setAlignmentX(LEFT_ALIGNMENT);

        addCategoryHeader();
        for (int i = 0; i < this.categories.size(); i++) {
            addCategoryRow(this.categories.get(i).getName(), String.valueOf(this.stats[i][0]), this.stats[i][1] + " zł");
        }
        addCategorySummaryRow("Razem", String.valueOf(this.categoriesSummary[0]), this.categoriesSummary[1] + " zł");
        categoryTable.setAlignmentX(LEFT_ALIGNMENT);

        HeaderLabel topTitle = new HeaderLabel(this.topAuctions.size() +  " najdroższych aukcji");
        topTitle.setBorder(BorderFactory.createEmptyBorder(0, 4, 8, 4));
        topTitle.setAlignmentX(LEFT_ALIGNMENT);

        addTopAuctionsHeader();
        for (Auction auction : this.topAuctions) {
            String winner = (auction.getWinnerLogin() != null && !auction.getWinnerLogin().isEmpty()) ? auction.getWinnerLogin() : "Brak";
            addTopAuctionRow(
                    String.valueOf(auction.getId()),
                    auction.getTitle(),
                    auction.getCategory(),
                    auction.getCurrentPrice() + " zł",
                    winner,
                    auction.isActive() ? "TAK" : "NIE");
        }
        topAuctionsTable.setAlignmentX(LEFT_ALIGNMENT);

        content.add(categoryTitle);
        content.add(categoryTable);
        content.add(Box.createVerticalStrut(24));
        content.add(topTitle);
        content.add(topAuctionsTable);

        body.add(new ScrollPane(content), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Raporty");
    }

    private void addCategoryHeader() {
        Panel row = GUI.createTableRow(CATEGORY_COL_WEIGHTS,
                new HeaderLabel("Kategoria"),
                new HeaderLabel("Liczba zakończonych"),
                new HeaderLabel("Łączna wartość"));
        categoryTable.add(row);
    }

    private void addCategoryRow(String category, String count, String totalValue) {
        Panel row = GUI.createTableRow(CATEGORY_COL_WEIGHTS,
                new Label(category),
                new Label(count),
                new Label(totalValue));
        row.setBorder(GUI.rowBorder());
        categoryTable.add(row);
    }

    private void addCategorySummaryRow(String label, String count, String totalValue) {
        Panel row = GUI.createTableRow(CATEGORY_COL_WEIGHTS,
                new HeaderLabel(label),
                new HeaderLabel(count),
                new HeaderLabel(totalValue));
        row.setBorder(GUI.rowBorder());
        categoryTable.add(row);
    }

    private void addTopAuctionsHeader() {
        Panel row = GUI.createTableRow(TOP_AUCTIONS_COL_WEIGHTS,
                new HeaderLabel("ID"),
                new HeaderLabel("Tytuł"),
                new HeaderLabel("Kategoria"),
                new HeaderLabel("Obecna cena"),
                new HeaderLabel("Zwycięzca"),
                new HeaderLabel("Aktywna"));
        topAuctionsTable.add(row);
    }

    private void addTopAuctionRow(String id, String title, String category, String price, String winner, String active) {
        Panel row = GUI.createTableRow(TOP_AUCTIONS_COL_WEIGHTS,
                new IdLabel(id),
                new Label(title),
                new Label(category),
                new Label(price),
                new Label(winner),
                new Label(active));
        row.setBorder(GUI.rowBorder());
        topAuctionsTable.add(row);
    }

    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "REPORTS" -> {
                List<Model> models = Model.toObjects(message);
                List<Auction> topAuctions = new ArrayList<>();
                List<Category> categories = new ArrayList<>();
                for (Model model : models){
                    if (model instanceof Auction){
                        topAuctions.add((Auction)model);
                    } else if (model instanceof Category){
                        categories.add((Category)model);
                    }
                }

                String[] parts = message.split("\\|", -1);
                int countsIndex = -1;
                int valuesIndex = -1;
                int summaryIndex = -1;
                for (int i = 0; i < parts.length; i++) {
                    if (parts[i].equals("COUNTS")) {
                        countsIndex = i + 1;
                    } else if (parts[i].equals("VALUES")) {
                        valuesIndex = i + 1;
                    } else if (parts[i].equals("SUMMARY")) {
                        summaryIndex = i + 1;
                    }
                }

                int[][] stats = new int[categories.size()][2];
                for (int i = 0; i < categories.size(); i++) {
                    if (countsIndex != -1 && countsIndex + i < parts.length) {
                        stats[i][0] = Model.parseInt(parts[countsIndex + i]);
                    }
                    if (valuesIndex != -1 && valuesIndex + i < parts.length) {
                        stats[i][1] = Model.parseInt(parts[valuesIndex + i]);
                    }
                }

                int[] summary = new int[2];
                if (summaryIndex != -1 && summaryIndex + 1 < parts.length) {
                    summary[0] = Model.parseInt(parts[summaryIndex]);
                    summary[1] = Model.parseInt(parts[summaryIndex + 1]);
                }

                this.topAuctions = topAuctions;
                this.categories = categories;
                this.stats = stats;
                this.categoriesSummary = summary;
            }
            case "ERROR" -> {
                Error error = new Error().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
