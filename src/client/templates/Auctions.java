package client.templates;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import client.ClientQuery;
import client.ClientQueryManager;
import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.Auction;
import model.Bid;
import model.Category;
import model.ErrorMessage;
import model.Model;
import model.User;

/**
 * Widok głównego katalogu aukcji z filtrowaniem (kategoria, zakres cen, status),
 * odliczaniem czasu do zakończenia i aktualizacjami w czasie rzeczywistym.
 */
public class Auctions extends Panel implements ServerListener {
    private static final double[] COL_WEIGHTS = { 0.35, 1.5, 1.0, 0.9, 1.35, 0.6, 0.7 };

    private final Panel body = new Panel(new BorderLayout());
    private final Panel table = new Panel(new GridLayout(0, 1, 0, 4));
    private final ErrorLabel errorLabel = new ErrorLabel(" ");
    private final Timer refreshTimer;
    private final User user;

    private List<Auction> allAuctions = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();

    private final ComboBox<String> categorySelect = new ComboBox<>();
    private final InputField minPriceField = new InputField();
    private final InputField maxPriceField = new InputField();
    private final ComboBox<String> statusSelect = new ComboBox<>();
    private final SmallButton filterButton = new SmallButton("Filtruj");
    private final SmallButton clearButton = new SmallButton("Wyczyść");

    private final List<Label> timeLabels = new ArrayList<>();
    private final List<LocalDateTime> endTimes = new ArrayList<>();

    /**
     * Tworzy widok katalogu aukcji dla zalogowanego użytkownika.
     *
     * @param user zalogowany użytkownik
     */
    public Auctions(User user) {
        this.user = user;

        Panel filterBar = createFilterBar();

        ClientQuery query = ClientQueryManager.buildQuery("GET_AUCTIONS");
        if (query.isValid()) {
            Connection.sendAsync(query.getMessage(), response -> {
                if (GUI.isCurrentListener(this)) {
                    this.handleMessage(response);
                }
            });
        } else {
            errorLabel.setText(query.getMessage());
        }
        body.add(filterBar, BorderLayout.NORTH);
        body.add(new ScrollPane(table), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Aukcje");

        refreshTimer = new Timer(1000, e -> updateTimes());
        refreshTimer.start();
    }

    private Panel createFilterBar() {
        Panel filterBar = new Panel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filterBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, GUI.WORD_BLUE),
                BorderFactory.createEmptyBorder(0, 0, 8, 0)));

        categorySelect.addItem("Wszystkie");
        minPriceField.setColumns(6);
        maxPriceField.setColumns(6);

        statusSelect.addItem("Wszystkie");
        statusSelect.addItem("Aktywne");
        statusSelect.addItem("Zakończone");

        filterButton.addActionListener(e -> applyFilters());
        clearButton.addActionListener(e -> {
            categorySelect.setSelectedIndex(0);
            minPriceField.setText("");
            maxPriceField.setText("");
            statusSelect.setSelectedIndex(0);
            errorLabel.setText(" ");
            applyFilters();
        });

        filterBar.add(new HeaderLabel("Kategoria:"));
        filterBar.add(categorySelect);
        filterBar.add(new HeaderLabel("Cena od:"));
        filterBar.add(minPriceField);
        filterBar.add(new HeaderLabel("do:"));
        filterBar.add(maxPriceField);
        filterBar.add(new HeaderLabel("Status:"));
        filterBar.add(statusSelect);
        filterBar.add(filterButton);
        filterBar.add(clearButton);

        return filterBar;
    }

    private void applyFilters() {
        errorLabel.setText(" ");
        String selectedCategory = categorySelect.getSelectedItem() != null
                ? categorySelect.getSelectedItem().toString()
                : "Wszystkie";
        String selectedStatus = statusSelect.getSelectedItem() != null
                ? statusSelect.getSelectedItem().toString()
                : "Wszystkie";

        Integer minPrice = null;
        Integer maxPrice = null;
        try {
            if (!minPriceField.getText().trim().isEmpty()) {
                minPrice = Integer.parseInt(minPriceField.getText().trim());
            }
            if (!maxPriceField.getText().trim().isEmpty()) {
                maxPrice = Integer.parseInt(maxPriceField.getText().trim());
            }
        } catch (NumberFormatException ex) {
            errorLabel.setText("Nieprawidłowa cena w filtrze");
            return;
        }
        if ((minPrice != null && minPrice < 0) || (maxPrice != null && maxPrice < 0)) {
            errorLabel.setText("Cena w filtrze nie może być ujemna");
            return;
        }
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            errorLabel.setText("Cena od nie może być większa niż cena do");
            return;
        }

        List<Auction> filtered = new ArrayList<>();
        for (Auction auction : allAuctions) {
            if (!selectedCategory.equals("Wszystkie") && !selectedCategory.equals(auction.getCategory())) {
                continue;
            }
            if (minPrice != null && auction.getCurrentPrice() < minPrice) {
                continue;
            }
            if (maxPrice != null && auction.getCurrentPrice() > maxPrice) {
                continue;
            }
            if (selectedStatus.equals("Aktywne") && !auction.isActive()) {
                continue;
            }
            if (selectedStatus.equals("Zakończone") && auction.isActive()) {
                continue;
            }
            filtered.add(auction);
        }
        buildRows(filtered);
    }

    /** Zatrzymuje lokalny zegar odświeżania czasu przed usunięciem panelu z okna. */
    @Override
    public void removeNotify() {
        refreshTimer.stop();
        super.removeNotify();
    }

    private void addHeader() {
        Panel row = GUI.createTableRow(COL_WEIGHTS,
                new HeaderLabel("ID"),
                new HeaderLabel("Tytuł"),
                new HeaderLabel("Kategoria"),
                new HeaderLabel("Obecna cena"),
                new HeaderLabel("Do końca"),
                new HeaderLabel("Aktywna"),
                new HeaderLabel(""));
        table.add(row);
    }

    private void addRow(String id, String title, String category, String price, LocalDateTime endTime, String active) {
        Label timeLabel = new Label(GUI.formatTimeLeft(endTime));
        timeLabels.add(timeLabel);
        endTimes.add(endTime);

        SmallButton showButton = new SmallButton("Wyświetl");
        showButton.addActionListener(e -> {
            ClientQuery query = ClientQueryManager.buildQuery("VIEW_AUCTION", "AUCTION", id);
            if (query.isValid()){
                Connection.sendAsync(query.getMessage(), response -> {
                    if (GUI.isCurrentListener(this)) {
                        this.handleMessage(response);
                    }
                });
            }
            else{
                errorLabel.setText(query.getMessage());
            }
        });

        Panel row = GUI.createTableRow(COL_WEIGHTS,
                new IdLabel(id),
                new Label(title),
                new Label(category),
                new Label(price),
                timeLabel,
                new Label(active),
                showButton);
        row.setBorder(GUI.rowBorder());
        table.add(row);
    }

    private void buildRows(List<Auction> auctions) {
        table.removeAll();
        timeLabels.clear();
        endTimes.clear();
        addHeader();
        for (Auction auction : auctions) {
            String id = Integer.toString(auction.getId());
            String title = auction.getTitle();
            String category = auction.getCategory();
            String price = auction.getCurrentPrice() + " zł";
            String active = auction.isActive() ? "TAK" : "NIE";
            addRow(id, title, category, price, auction.getEndTime(), active);
        }
        table.revalidate();
        table.repaint();
    }

    private void updateTimes() {
        for (int i = 0; i < timeLabels.size(); i++) {
            timeLabels.get(i).setText(GUI.formatTimeLeft(endTimes.get(i)));
        }
    }

    /** {@inheritDoc} */
    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "AUCTIONS" -> {
                List<Model> models = Model.toObjects(message);
                List<Auction> auctions = new ArrayList<>();
                List<Category> loadedCategories = new ArrayList<>();
                for (Model model : models) {
                    if (model instanceof Auction) {
                        auctions.add((Auction) model);
                    } else if (model instanceof Category) {
                        loadedCategories.add((Category) model);
                    }
                }
                this.allAuctions = auctions;
                this.categories = loadedCategories;
                String previousCategory = categorySelect.getSelectedItem() != null
                        ? categorySelect.getSelectedItem().toString()
                        : "Wszystkie";
                categorySelect.removeAllItems();
                categorySelect.addItem("Wszystkie");
                boolean stillExists = false;
                for (Category category : this.categories) {
                    categorySelect.addItem(category.getName());
                    if (category.getName().equals(previousCategory)) {
                        stillExists = true;
                    }
                }
                categorySelect.setSelectedItem(stillExists ? previousCategory : "Wszystkie");
                applyFilters();
            }
            case "EVENT" -> {
                String[] parts = message.split("\\|", -1);
                String eventType = parts.length > 1 ? parts[1] : "";
                if (eventType.equals("AUCTION_UPDATED")
                        || eventType.equals("AUCTION_CLOSED")
                        || eventType.equals("AUCTION_DELETED")
                        || eventType.equals("AUCTIONS_CHANGED")
                        || eventType.equals("CATEGORIES_CHANGED")) {
                    ClientQuery query = ClientQueryManager.buildQuery("GET_AUCTIONS");
                    if (query.isValid()) {
                        Connection.sendAsync(query.getMessage(), response -> {
                            if (GUI.isCurrentListener(this)) {
                                this.handleMessage(response);
                            }
                        });
                    } else {
                        errorLabel.setText(query.getMessage());
                    }
                }
            }
            case "AUCTION_DETAILS" -> {
                Auction auction = new Auction().toObject(message);
                List<Bid> bids = new ArrayList<>();
                List<Model> models = Model.toObjects(message);
                for (Model model : models) {
                    if (model instanceof Auction) {
                        auction = (Auction) model;
                    } else if (model instanceof Bid) {
                        bids.add((Bid) model);
                    }
                }
                GUI.setAuctionView(auction, bids, user);
            }
            case "ERROR" -> {
                ErrorMessage error = new ErrorMessage().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
