package templates;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;

import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.Error;
import model.Model;
import model.User;
import model.Auction;
import model.Bid;
import java.util.List;
import java.util.ArrayList;

public class MyBids extends Panel implements ServerListener {
    private final Panel body = new Panel(new BorderLayout());
    private final Panel table = new Panel(new GridLayout(0, 1, 0, 4));
    private final ErrorLabel errorLabel = new ErrorLabel();
    private final User user;

    public MyBids(User user) {
        this.user = user;
        this.handleMessage(Connection.sendAndReceive("GET_MY_BIDS"));
        body.add(new ScrollPane(table), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Moje oferty");
    }

    private static final double[] COL_WEIGHTS = { 0.35, 0.55, 1.6, 0.9, 1.3, 0.7 };

    private void addHeader() {
        Panel row = GUI.createTableRow(COL_WEIGHTS,
                new HeaderLabel("ID"),
                new HeaderLabel("ID Aukcji"),
                new HeaderLabel("Tytuł aukcji"),
                new HeaderLabel("Kwota"),
                new HeaderLabel("Czas"),
                new HeaderLabel(""));
        table.add(row);
    }

    private void addRow(String id, String auctionId, String auctionTitle, String amount, LocalDateTime time) {
        SmallButton showButton = new SmallButton("Wyświetl");
        showButton.addActionListener(e -> {
            this.handleMessage(Connection.sendAndReceive("VIEW_AUCTION|AUCTION|" + auctionId));
        });

        Panel row = GUI.createTableRow(COL_WEIGHTS,
                new IdLabel(id),
                new IdLabel(auctionId),
                new Label(auctionTitle),
                new Label(amount),
                new Label(GUI.formatBidTime(time)),
                showButton);
        row.setBorder(GUI.rowBorder());
        table.add(row);
    }

    private void buildRows(List<Bid> bids) {
        table.removeAll();
        addHeader();
        for (Bid bid : bids) {
            String id = Integer.toString(bid.getId());
            String auctionId = Integer.toString(bid.getAuctionId());
            String auctionTitle = bid.getAuctionTitle();
            String amount = bid.getAmount() + " zł";
            LocalDateTime time = bid.getTime();
            addRow(id, auctionId, auctionTitle, amount, time);
        }
        table.revalidate();
        table.repaint();
    }

    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "MY_BIDS" -> {
                List<Model> models = Model.toObjects(message);
                List<Bid> bids = new ArrayList<>();
                for (Model model : models){
                    if (model instanceof Bid){
                        bids.add((Bid)model);
                    }
                }
                buildRows(bids);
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
