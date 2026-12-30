package templates;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.User;
import model.Auction;
import model.Bid;
import model.Error;
import model.Model;

public class AuctionView extends Panel implements ServerListener {
    private final Panel body = new Panel(new BorderLayout());
    private final Panel details = new Panel(new GridLayout(6, 2, 12, 2));
    private final Panel bidsTable = new Panel(new GridLayout(0, 1, 0, 4));
    private final InputField bidField = new InputField();
    private final Button bidButton = new Button("Licytuj");
    private final RedButton deleteButton = new RedButton("Usuń");
    private final ErrorLabel errorLabel = new ErrorLabel(" ");
    private final Timer refreshTimer;
    private final User user;
    private final int auctionId;
    private Label timeLeftLabel;
    private LocalDateTime endTime;

    public AuctionView(Auction auction, List<Bid> bids, User user) {
        this.user = user;
        this.auctionId = auction.getId();
        Panel topSection = new Panel(new BorderLayout());

        Panel actionBar = new Panel(new BorderLayout(8, 0));
        actionBar.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        actionBar.add(bidField, BorderLayout.CENTER);

        Panel actionButtons = new Panel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        actionBar.add(actionButtons, BorderLayout.EAST);
        
        actionButtons.add(bidButton);
        bidButton.addActionListener(e -> {
            errorLabel.setText(" ");
            this.handleMessage(Connection.sendAndReceive("PLACE_BID|BID|ID|" + bidField.getText().trim() + "|" + auction.getId()));
            bidField.setText("");
        });
        
        if (user.isAdmin() || auction.getUserLogin().equals(user.getLogin())){
            actionButtons.add(deleteButton);
            deleteButton.addActionListener(e -> {
                this.handleMessage(Connection.sendAndReceive("DELETE_AUCTION|AUCTION|" + auction.getId()));
            });
        }

        details.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, GUI.WORD_BLUE), BorderFactory.createEmptyBorder(8, 0, 8, 0)));
        updateDetails(auction, bids);

        topSection.add(actionBar, BorderLayout.NORTH);
        topSection.add(details, BorderLayout.CENTER);
        topSection.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

        body.add(topSection, BorderLayout.NORTH);
        body.add(new ScrollPane(bidsTable), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Aukcje");

        refreshTimer = new Timer(1000, e -> {
            if (timeLeftLabel != null) {
                timeLeftLabel.setText(GUI.formatTimeLeft(endTime));
            }
        });
        refreshTimer.start();

    }

    @Override
    public void removeNotify() {
        refreshTimer.stop();    
        super.removeNotify();
    }


    private void updateDetails(Auction auction, List<Bid> bids) {
        details.removeAll();
        this.endTime = auction.getEndTime();
        String winnerLogin = (auction.getWinnerLogin() != null && !auction.getWinnerLogin().isEmpty()) ? auction.getWinnerLogin() : "Brak";
        details.add(GUI.detailItem("ID:", "" + auction.getId()));
        details.add(GUI.detailItem("Cena wywoławcza:", auction.getStartingPrice() + " zł"));
        details.add(GUI.detailItem("Tytuł:", auction.getTitle()));
        details.add(GUI.detailItem("Cena obecna:", auction.getCurrentPrice() + " zł"));
        details.add(GUI.detailItem("Kategoria:", auction.getCategory()));
        details.add(GUI.detailItem("Min. kwota przebicia:", auction.getStep() + " zł"));
        details.add(GUI.detailItem("Opis:", auction.getDescription()));
        this.timeLeftLabel = new Label(GUI.formatTimeLeft(endTime));
        details.add(GUI.detailItem("Pozostało:", timeLeftLabel));
        details.add(GUI.detailItem("Twórca:", auction.getUserLogin()));
        details.add(GUI.detailItem("Aktywna:", auction.isActive() ? "TAK" : "NIE"));
        details.add(GUI.detailItem("Zwycięzca/Prowadzący:", winnerLogin));
        details.add(new Label(""));
        details.revalidate();
        details.repaint();

        if (bids.size() != 0){
            bidsTable.removeAll();
            addBidsHeader();
            for (Bid bid : bids) {
                addBidRow(String.valueOf(bid.getId()), bid.getUserLogin(), String.valueOf(bid.getAmount()), GUI.formatBidTime(bid.getTime()));
            }
            bidsTable.revalidate();
            bidsTable.repaint();
        }
    }

    private static final double[] BID_COL_WEIGHTS = { 0.35, 1.2, 1.0, 1.4 };

    private void addBidsHeader() {
        Panel row = GUI.createTableRow(BID_COL_WEIGHTS,
                new HeaderLabel("ID"),
                new HeaderLabel("Użytkownik"),
                new HeaderLabel("Kwota"),
                new HeaderLabel("Czas"));
        bidsTable.add(row);
    }

    private void addBidRow(String id, String userLogin, String amount, String time) {
        Panel row = GUI.createTableRow(BID_COL_WEIGHTS,
                new IdLabel(id),
                new Label(userLogin),
                new Label(amount + " zł"),
                new Label(time));
        row.setBorder(GUI.rowBorder());
        bidsTable.add(row);
    }

    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "AUCTION_DETAILS" -> {
                Auction auction = new Auction();
                List<Bid> bids = new ArrayList<>();
                List<Model> models = Model.toObjects(message);
                for (Model model : models) {
                    if (model instanceof Auction) {
                        auction = (Auction) model;
                    } else if (model instanceof Bid) {
                        bids.add((Bid) model);
                    }
                }
                updateDetails(auction, bids);
            }
            case "EVENT" -> {
                new Thread(() -> {
                    String response = Connection.sendAndReceive("VIEW_AUCTION|AUCTION|" + auctionId);
                    SwingUtilities.invokeLater(() -> this.handleMessage(response));
                }).start();
            }
            case "AUCTIONS" -> {
                GUI.setAuctionsView(user);
            }
            case "ERROR" -> {
                Error error = new Error().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
