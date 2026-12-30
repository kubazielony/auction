package model;

import java.time.LocalDateTime;

/**
 * Reprezentuje aukcję internetową z ceną wywoławczą, aktualną ceną, minimalnym krokiem
 * przebicia, czasem zakończenia oraz stanem aktywności.
 */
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

    /**
     * Tworzy aukcję ze wszystkimi polami.
     *
     * @param id            unikalny identyfikator aukcji
     * @param title         tytuł aukcji
     * @param description   opis przedmiotu
     * @param category      nazwa kategorii
     * @param userLogin     login wystawiającego
     * @param winnerLogin   login aktualnego prowadzącego lub zwycięzcy (pusty przy braku ofert)
     * @param startingPrice cena wywoławcza w złotych
     * @param currentPrice  bieżąca cena w złotych
     * @param step          minimalna kwota przebicia w złotych
     * @param endTime       data i godzina zakończenia aukcji
     * @param isActive      czy aukcja jest nadal aktywna
     */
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

    /**
     * Tworzy pusty obiekt aukcji na potrzeby deserializacji.
     */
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

    /** {@inheritDoc} */
    @Override
    public int fieldCount() {
        return 11;
    }

    /** {@inheritDoc} */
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

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "AUCTION|" + id + "|" + title + "|" + description + "|"
                + (category == null ? "" : category) + "|"
                + (userLogin == null ? "" : userLogin) + "|"
                + (winnerLogin == null ? "" : winnerLogin) + "|"
                + startingPrice + "|" + currentPrice + "|" + step + "|"
                + (endTime == null ? "" : endTime) + "|" + isActive;
    }

    /** Zwraca identyfikator aukcji. @return identyfikator aukcji */
    public int getId() {
        return id;
    }

    /** Ustawia identyfikator aukcji. @param id nowy identyfikator aukcji */
    public void setId(int id) {
        this.id = id;
    }

    /** Zwraca tytuł aukcji. @return tytuł aukcji */
    public String getTitle() {
        return title;
    }

    /** Ustawia tytuł aukcji. @param title nowy tytuł aukcji */
    public void setTitle(String title) {
        this.title = title;
    }

    /** Zwraca opis przedmiotu. @return opis przedmiotu */
    public String getDescription() {
        return description;
    }

    /** Ustawia opis przedmiotu. @param description nowy opis przedmiotu */
    public void setDescription(String description) {
        this.description = description;
    }

    /** Zwraca nazwę kategorii aukcji. @return nazwa kategorii aukcji */
    public String getCategory() {
        return category;
    }

    /** Ustawia nazwę kategorii aukcji. @param category nowa kategoria aukcji */
    public void setCategory(String category) {
        this.category = category;
    }

    /** Zwraca login twórcy aukcji. @return login twórcy aukcji */
    public String getUserLogin() {
        return userLogin;
    }

    /** Ustawia login twórcy aukcji. @param userLogin nowy login twórcy aukcji */
    public void setUserLogin(String userLogin) {
        this.userLogin = userLogin;
    }

    /** Zwraca login prowadzącego lub zwycięzcy aukcji. @return login prowadzącego lub zwycięzcy aukcji */
    public String getWinnerLogin() {
        return winnerLogin;
    }

    /** Ustawia login prowadzącego lub zwycięzcy aukcji. @param winnerLogin nowy login prowadzącego lub zwycięzcy */
    public void setWinnerLogin(String winnerLogin) {
        this.winnerLogin = winnerLogin;
    }

    /** Zwraca cenę wywoławczą. @return cena wywoławcza w złotych */
    public int getStartingPrice() {
        return startingPrice;
    }

    /** Ustawia cenę wywoławczą. @param startingPrice nowa cena wywoławcza */
    public void setStartingPrice(int startingPrice) {
        this.startingPrice = startingPrice;
    }

    /** Zwraca aktualną cenę. @return aktualna cena w złotych */
    public int getCurrentPrice() {
        return currentPrice;
    }

    /** Ustawia aktualną cenę. @param currentPrice nowa cena bieżąca */
    public void setCurrentPrice(int currentPrice) {
        this.currentPrice = currentPrice;
    }

    /** Zwraca minimalną kwotę przebicia. @return minimalna kwota przebicia w złotych */
    public int getStep() {
        return step;
    }

    /** Ustawia minimalną kwotę przebicia. @param step nowa minimalna kwota przebicia */
    public void setStep(int step) {
        this.step = step;
    }

    /** Zwraca datę zakończenia aukcji. @return data i godzina zakończenia aukcji */
    public LocalDateTime getEndTime() {
        return endTime;
    }

    /** Ustawia datę zakończenia aukcji. @param endTime nowa data zakończenia aukcji */
    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    /** Zwraca stan aktywności aukcji. @return {@code true}, jeśli aukcja jest aktywna */
    public boolean isActive() {
        return isActive;
    }

    /** Ustawia stan aktywności aukcji. @param active nowy stan aktywności aukcji */
    public void setActive(boolean active) {
        isActive = active;
    }
}
