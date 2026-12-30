package model;

import java.time.LocalDateTime;

public class Auction implements Model {

    private int id;
    private String title;
    private String description;
    private String category;
    private String userLogin;
    private String winnerLogin;
    private int startingPrice;
    private int currentPrice;
    private int step;
    private LocalDateTime endTime;
    private boolean isActive;

    public Auction(int id, String title, String description, String category, String userLogin, String winnerLogin, int startingPrice, int currentPrice, int step, LocalDateTime endTime, boolean isActive) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.userLogin = userLogin;
        this.winnerLogin = winnerLogin;
        this.startingPrice = startingPrice;
        this.currentPrice = currentPrice;
        this.step = step;
        this.endTime = endTime;
        this.isActive = isActive;
    }

    public Auction() {
        this.id = 0;
        this.title = "";
        this.description = "";
        this.category = "";
        this.userLogin = "";
        this.winnerLogin = "";
        this.startingPrice = 0;
        this.currentPrice = 0;
        this.step = 0;
        this.endTime = null;
        this.isActive = false;
    }

    @Override
    public int fieldCount() {
        return 11;
    }

    @Override
    public Auction toObject(String message) {
        if (message == null) {
            return new Auction();
        }
        String[] m = message.split("\\|", -1);
        int start = -1;
        for (int i = 0; i < m.length; i++) {
            if (m[i].equals("AUCTION")) {
                start = i + 1;
                break;
            }
        }
        if (start == -1) {
            return new Auction();
        }
        String[] data = new String[fieldCount()];
        for (int i = 0; i < data.length; i++) {
            data[i] = (start + i < m.length) ? m[start + i] : "";
        }

        return new Auction(
            Model.parseInt(data[0]),
            data[1],
            data[2],
            data[3],
            data[4],
            data[5],
            Model.parseInt(data[6]),
            Model.parseInt(data[7]),
            Model.parseInt(data[8]),
            Model.parseDateTime(data[9]),
            Boolean.parseBoolean(data[10])
        );
    }

    @Override
    public String toString() {
        return "AUCTION|" + id + "|" + title + "|" + description + "|"
                + (category == null ? "" : category) + "|"
                + (userLogin == null ? "" : userLogin) + "|"
                + (winnerLogin == null ? "" : winnerLogin) + "|"
                + startingPrice + "|" + currentPrice + "|" + step + "|"
                + (endTime == null ? "" : endTime) + "|" + isActive;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getUserLogin() {
        return userLogin;
    }

    public void setUserLogin(String userLogin) {
        this.userLogin = userLogin;
    }

    public String getWinnerLogin() {
        return winnerLogin;
    }

    public void setWinnerLogin(String winnerLogin) {
        this.winnerLogin = winnerLogin;
    }

    public int getStartingPrice() {
        return startingPrice;
    }

    public void setStartingPrice(int startingPrice) {
        this.startingPrice = startingPrice;
    }

    public int getCurrentPrice() {
        return currentPrice;
    }

    public void setCurrentPrice(int currentPrice) {
        this.currentPrice = currentPrice;
    }

    public int getStep() {
        return step;
    }

    public void setStep(int step) {
        this.step = step;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }
}
