package model;

import java.time.LocalDateTime;

/**
 * Reprezentuje pojedynczą ofertę złożoną w ramach aukcji.
 */
public class Bid implements Model {

    private int id;
    private int amount;
    private int auctionId;
    private String auctionTitle;
    private String userLogin;
    private LocalDateTime time;

    /**
     * Tworzy ofertę ze wszystkimi polami.
     *
     * @param id           unikalny identyfikator oferty
     * @param amount       kwota oferty w złotych
     * @param auctionId    identyfikator aukcji
     * @param auctionTitle tytuł aukcji w momencie złożenia oferty
     * @param userLogin    login użytkownika składającego ofertę
     * @param time         czas złożenia oferty
     */
    public Bid(int id, int amount, int auctionId, String auctionTitle, String userLogin, LocalDateTime time) {
        this.id = id;
        this.amount = amount;
        this.auctionId = auctionId;
        this.auctionTitle = auctionTitle;
        this.userLogin = userLogin;
        this.time = time;
    }

    /**
     * Tworzy ofertę bez tytułu aukcji.
     *
     * @param id        identyfikator oferty
     * @param amount    kwota oferty w złotych
     * @param auctionId identyfikator aukcji
     * @param userLogin login użytkownika składającego ofertę
     * @param time      czas złożenia oferty
     */
    public Bid(int id, int amount, int auctionId, String userLogin, LocalDateTime time) {
        this(id, amount, auctionId, "", userLogin, time);
    }

    /**
     * Tworzy pusty obiekt oferty na potrzeby deserializacji.
     */
    public Bid() {
        this(0, 0, 0, "", "", null);
    }

    /** {@inheritDoc} */
    @Override
    public int fieldCount() {
        return 6;
    }

    /** {@inheritDoc} */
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

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "BID|" + id + "|" + amount + "|" + auctionId + "|"
                + (auctionTitle == null ? "" : auctionTitle) + "|"
                + (userLogin == null ? "" : userLogin) + "|"
                + (time == null ? "" : time);
    }

    /** Zwraca identyfikator oferty. @return identyfikator oferty */
    public int getId() {
        return id;
    }

    /** Ustawia identyfikator oferty. @param id nowy identyfikator oferty */
    public void setId(int id) {
        this.id = id;
    }

    /** Zwraca kwotę oferty. @return kwota oferty w złotych */
    public int getAmount() {
        return amount;
    }

    /** Ustawia kwotę oferty. @param amount nowa kwota oferty */
    public void setAmount(int amount) {
        this.amount = amount;
    }

    /** Zwraca identyfikator aukcji. @return identyfikator aukcji */
    public int getAuctionId() {
        return auctionId;
    }

    /** Ustawia identyfikator aukcji. @param auctionId nowy identyfikator aukcji */
    public void setAuctionId(int auctionId) {
        this.auctionId = auctionId;
    }

    /** Zwraca tytuł aukcji. @return tytuł aukcji */
    public String getAuctionTitle() {
        return auctionTitle;
    }

    /** Ustawia tytuł aukcji. @param auctionTitle nowy tytuł aukcji */
    public void setAuctionTitle(String auctionTitle) {
        this.auctionTitle = auctionTitle;
    }

    /** Zwraca login licytującego. @return login użytkownika składającego ofertę */
    public String getUserLogin() {
        return userLogin;
    }

    /** Ustawia login licytującego. @param userLogin nowy login licytującego */
    public void setUserLogin(String userLogin) {
        this.userLogin = userLogin;
    }

    /** Zwraca czas złożenia oferty. @return data i godzina złożenia oferty */
    public LocalDateTime getTime() {
        return time;
    }

    /** Ustawia czas złożenia oferty. @param time nowy czas złożenia oferty */
    public void setTime(LocalDateTime time) {
        this.time = time;
    }
}
