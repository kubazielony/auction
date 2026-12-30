package client.templates;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JOptionPane;
import javax.swing.Timer;

import client.ClientQuery;
import client.ClientQueryManager;
import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.User;
import model.Auction;
import model.Bid;
import model.ErrorMessage;
import model.Model;

/**
 * Widok szczegółów pojedynczej aukcji umożliwiający składanie ofert, podgląd historii
 * licytacji w czasie rzeczywistym oraz usunięcie aukcji przez właściciela lub administratora.
 */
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

    /**
     * Tworzy widok szczegółów wskazanej aukcji.
     *
     * @param auction dane aukcji
     * @param bids    lista dotychczas złożonych ofert
     * @param user    zalogowany użytkownik
     */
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
            int amount;
            try {
                amount = Integer.parseInt(bidField.getText().trim());
                if (amount <= 0) {
                    errorLabel.setText("Kwota musi być większa od 0");
                    return;
                }
            } catch (NumberFormatException ex) {
                errorLabel.setText("Podaj poprawną kwotę całkowitą");
                return;
            }

            ClientQuery query = ClientQueryManager.buildQuery("PLACE_BID", "BID", "0", amount, auction.getId());
            if (query.isValid()) {
                bidField.setText("");
                Connection.sendAsync(query.getMessage(), response -> {
                    if (GUI.isCurrentListener(this)) {
                        this.handleMessage(response);
                    }
                });
            } else {
                errorLabel.setText(query.getMessage());
            }
        });
        
        if (user.isAdmin() || auction.getUserLogin().equals(user.getLogin())){
            actionButtons.add(deleteButton);
            deleteButton.addActionListener(e -> {
                errorLabel.setText(" ");
                ClientQuery query = ClientQueryManager.buildQuery("DELETE_AUCTION", "AUCTION", auction.getId());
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

    /** Zatrzymuje lokalny zegar odświeżania czasu przed usunięciem panelu z okna. */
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

        bidsTable.removeAll();
        if (bids.isEmpty()) {
            bidsTable.add(new Label("Brak ofert"));
        } else {
            addBidsHeader();
            for (int i = bids.size() - 1; i >= 0; i--) {
                Bid bid = bids.get(i);
                addBidRow(String.valueOf(bid.getId()), bid.getUserLogin(), String.valueOf(bid.getAmount()), GUI.formatBidTime(bid.getTime()));
            }
        }
        bidsTable.revalidate();
        bidsTable.repaint();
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

    /** {@inheritDoc} */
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
                String[] parts = message.split("\\|", -1);
                String eventType = parts.length > 1 ? parts[1] : "";
                if (eventType.equals("AUCTION_UPDATED") && parts.length >= 3) {
                    int updatedId = Model.parseInt(parts[2]);
                    String bidder = parts.length >= 4 ? parts[3] : "";
                    if (updatedId == auctionId && !user.getLogin().equals(bidder)) {
                        refreshAuction();
                    }
                } else if (eventType.equals("AUCTION_CLOSED") && parts.length >= 3) {
                    int closedId = Model.parseInt(parts[2]);
                    if (closedId == auctionId) {
                        refreshAuction();
                    }
                } else if (eventType.equals("AUCTION_DELETED") && parts.length >= 3) {
                    int deletedId = Model.parseInt(parts[2]);
                    String deleter = parts.length >= 4 ? parts[3] : "";
                    if (deletedId == auctionId && !user.getLogin().equals(deleter)) {
                        JOptionPane.showMessageDialog(this, "Ta aukcja została usunięta.", "Aukcja usunięta", JOptionPane.WARNING_MESSAGE);
                        GUI.setAuctionsView(user);
                    }
                }
            }
            case "AUCTIONS" -> {
                GUI.setAuctionsView(user);
            }
            case "ERROR" -> {
                ErrorMessage error = new ErrorMessage().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }

    private void refreshAuction() {
        ClientQuery query = ClientQueryManager.buildQuery("VIEW_AUCTION", "AUCTION", auctionId);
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
