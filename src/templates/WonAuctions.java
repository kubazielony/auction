package templates;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.Auction;
import model.Bid;
import model.Error;
import model.Model;
import model.User;

public class WonAuctions extends Panel implements ServerListener {
    private final Panel body = new Panel(new BorderLayout());
    private final Panel table = new Panel(new GridLayout(0, 1, 0, 4));
    private final ErrorLabel errorLabel = new ErrorLabel();
    private final Timer refreshTimer;
    private final User user;
    private final List<Label> timeLabels = new ArrayList<>();
    private final List<LocalDateTime> endTimes = new ArrayList<>();

    public WonAuctions(User user) {
        this.user = user;
        this.handleMessage(Connection.sendAndReceive("GET_WON_AUCTIONS"));
        body.add(new ScrollPane(table), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Wygrane");

        refreshTimer = new Timer(1000, e -> updateTimes());
        refreshTimer.start();
    }

    @Override
    public void removeNotify() {
        refreshTimer.stop();
        super.removeNotify();
    }

    private static final double[] COL_WEIGHTS = { 0.35, 1.5, 1.0, 0.9, 1.35, 0.6, 0.7 };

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
            this.handleMessage(Connection.sendAndReceive("VIEW_AUCTION|AUCTION|" + id));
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
                new Thread(() -> {
                    String response = Connection.sendAndReceive("GET_WON_AUCTIONS");
                    SwingUtilities.invokeLater(() -> this.handleMessage(response));
                }).start();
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
                Error error = new Error().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
