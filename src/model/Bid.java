package model;

import java.time.LocalDateTime;

public class Bid implements Model {

    private int id;
    private int amount;
    private int auctionId;
    private String auctionTitle;
    private String userLogin;
    private LocalDateTime time;

    public Bid(int id, int amount, int auctionId, String auctionTitle, String userLogin, LocalDateTime time) {
        this.id = id;
        this.amount = amount;
        this.auctionId = auctionId;
        this.auctionTitle = auctionTitle;
        this.userLogin = userLogin;
        this.time = time;
    }

    public Bid(int id, int amount, int auctionId, String userLogin, LocalDateTime time) {
        this(id, amount, auctionId, "", userLogin, time);
    }

    public Bid() {
        this(0, 0, 0, "", "", null);
    }

    @Override
    public int fieldCount() {
        return 6;
    }

    @Override
    public Bid toObject(String message) {
        if (message == null) {
            return new Bid();
        }
        String[] m = message.split("\\|", -1);
        int start = -1;
        for (int i = 0; i < m.length; i++) {
            if (m[i].equals("BID")) {
                start = i + 1;
                break;
            }
        }
        if (start == -1) {
            return new Bid();
        }
        String[] data = new String[fieldCount()];
        for (int i = 0; i < data.length; i++) {
            data[i] = (start + i < m.length) ? m[start + i] : "";
        }

        return new Bid(
            Model.parseInt(data[0]),
            Model.parseInt(data[1]),
            Model.parseInt(data[2]),
            data[3],
            data[4],
            Model.parseDateTime(data[5])
        );
    }

    @Override
    public String toString() {
        return "BID|" + id + "|" + amount + "|" + auctionId + "|"
                + (auctionTitle == null ? "" : auctionTitle) + "|"
                + (userLogin == null ? "" : userLogin) + "|"
                + (time == null ? "" : time);
    }

    @Override
    public boolean isValid() {
        return true;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public int getAuctionId() {
        return auctionId;
    }

    public void setAuctionId(int auctionId) {
        this.auctionId = auctionId;
    }

    public String getAuctionTitle() {
        return auctionTitle;
    }

    public void setAuctionTitle(String auctionTitle) {
        this.auctionTitle = auctionTitle;
    }

    public String getUserLogin() {
        return userLogin;
    }

    public void setUserLogin(String userLogin) {
        this.userLogin = userLogin;
    }

    public LocalDateTime getTime() {
        return time;
    }

    public void setTime(LocalDateTime time) {
        this.time = time;
    }
}
