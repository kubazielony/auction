package client.templates;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import client.ClientQuery;
import client.ClientQueryManager;
import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.Auction;
import model.Bid;
import model.ErrorMessage;
import model.Model;
import model.User;

/**
 * Widok zakończonych aukcji wygranych przez aktualnie zalogowanego użytkownika.
 */
public class WonAuctions extends Panel implements ServerListener {
    private final Panel body = new Panel(new BorderLayout());
    private final Panel table = new Panel(new GridLayout(0, 1, 0, 4));
    private final ErrorLabel errorLabel = new ErrorLabel();
    private final User user;

    /**
     * Tworzy widok „Wygrane” dla zalogowanego użytkownika.
     *
     * @param user zalogowany użytkownik
     */
    public WonAuctions(User user) {
        this.user = user;
        ClientQuery query = ClientQueryManager.buildQuery("GET_WON_AUCTIONS");
        if (query.isValid()) {
            Connection.sendAsync(query.getMessage(), response -> {
                if (GUI.isCurrentListener(this)) {
                    this.handleMessage(response);
                }
            });
        } else {
            errorLabel.setText(query.getMessage());
        }
        body.add(new ScrollPane(table), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Wygrane");
    }

    private static final double[] COL_WEIGHTS = { 0.35, 1.6, 1.0, 1.0, 1.35, 0.7 };

    private void addHeader() {
        Panel row = GUI.createTableRow(COL_WEIGHTS,
                new HeaderLabel("ID"),
                new HeaderLabel("Tytuł"),
                new HeaderLabel("Kategoria"),
                new HeaderLabel("Cena końcowa"),
                new HeaderLabel("Data zakończenia"),
                new HeaderLabel(""));
        table.add(row);
    }

    private void addRow(String id, String title, String category, String price, LocalDateTime endTime) {
        SmallButton showButton = new SmallButton("Wyświetl");
        showButton.addActionListener(e -> {
            ClientQuery query = ClientQueryManager.buildQuery("VIEW_AUCTION", "AUCTION", id);
            if (query.isValid()) {
                Connection.sendAsync(query.getMessage(), response -> {
                    if (GUI.isCurrentListener(this)) {
                        this.handleMessage(response);
                    }
                });
            } else {
                errorLabel.setText(query.getMessage());
            }
        });

        Panel row = GUI.createTableRow(COL_WEIGHTS,
                new IdLabel(id),
                new Label(title),
                new Label(category),
                new Label(price),
                new Label(GUI.formatBidTime(endTime)),
                showButton);
        row.setBorder(GUI.rowBorder());
        table.add(row);
    }

    private void buildRows(List<Auction> auctions) {
        table.removeAll();
        addHeader();
        for (Auction auction : auctions) {
            String id = Integer.toString(auction.getId());
            String title = auction.getTitle();
            String category = auction.getCategory();
            String price = auction.getCurrentPrice() + " zł";
            addRow(id, title, category, price, auction.getEndTime());
        }
        table.revalidate();
        table.repaint();
    }

    /** {@inheritDoc} */
    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "AUCTIONS" -> {
                List<Model> models = Model.toObjects(message);
                List<Auction> auctions = new ArrayList<>();
                for (Model model : models) {
                    if (model instanceof Auction) {
                        auctions.add((Auction) model);
                    }
                }
                buildRows(auctions);
            }
            case "EVENT" -> {
                String[] parts = message.split("\\|", -1);
                String eventType = parts.length > 1 ? parts[1] : "";
                if (eventType.equals("AUCTION_CLOSED") || eventType.equals("AUCTION_DELETED")) {
                    ClientQuery query = ClientQueryManager.buildQuery("GET_WON_AUCTIONS");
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
