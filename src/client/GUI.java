package client;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.util.List;

import client.templates.*;
import model.*;

/**
 * Główny menedżer interfejsu graficznego Swing oraz biblioteka ostylowanych komponentów UI.
 * Odpowiada za przełączanie widoków w oknie aplikacji, dostarczanie zdarzeń z serwera do
 * aktywnego widoku oraz wspólne elementy układu (pasek górny, pasek boczny, wiersze tabel).
 */
public class GUI {
    private GUI() {}

    /** Główny kolor akcentu interfejsu. */
    public static final Color WORD_BLUE = new Color(23, 52, 99);
    private static final Color WORD_BLUE_HOVER = new Color(15, 36, 71);
    private static final Color WHITE = Color.WHITE;
    private static final Color WHITE_HOVER = new Color(185, 200, 225);
    private static final Color BLACK = Color.BLACK;
    private static final Color ERROR_RED = new Color(200, 40, 50);

    private static final Font FONT_SMALL = new Font("Helvetica Neue", Font.PLAIN, 11);
    private static final Font FONT_REGULAR = new Font("Helvetica Neue", Font.PLAIN, 12);
    private static final Font FONT_BOLD = new Font("Helvetica Neue", Font.BOLD, 12);
    private static final DateTimeFormatter BID_TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm:ss");

    private static final Frame frame;
    private static ServerListener currentListener;
    private static User currentUser;

    static {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
        }
        frame = new Frame();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    /** Przełącza okno na ekran logowania bez komunikatu błędu. */
    public static void setViewLogin() {
        setViewLogin(null);
    }

    /**
     * Przełącza okno na ekran logowania i opcjonalnie wyświetla komunikat błędu.
     *
     * @param errorMessage treść komunikatu błędu lub {@code null}
     */
    public static void setViewLogin(String errorMessage) {
        currentUser = null;
        setView("Serwis aukcyjny - Logowanie", new Login(errorMessage));
    }

    /** Przełącza okno na formularz rejestracji. */
    public static void setViewRegister() {
        setView("Serwis aukcyjny - Rejestracja", new Register());
    }

    /**
     * Otwiera widok katalogu aukcji.
     *
     * @param user zalogowany użytkownik
     */
    public static void setAuctionsView(User user) {
        setView("Serwis aukcyjny - Aukcje", new Auctions(user));
    }

    /**
     * Otwiera widok szczegółów pojedynczej aukcji wraz z listą jej ofert.
     *
     * @param auction obiekt aukcji
     * @param bids    lista złożonych ofert
     * @param user    zalogowany użytkownik
     */
    public static void setAuctionView(Auction auction, List<Bid> bids, User user) {
        setView("Serwis aukcyjny - Szczegóły aukcji", new AuctionView(auction, bids, user));
    }

    /**
     * Otwiera widok aukcji wystawionych przez zalogowanego użytkownika.
     *
     * @param user zalogowany użytkownik
     */
    public static void setMyAuctionsView(User user) {
        setView("Serwis aukcyjny - Moje aukcje", new MyAuctions(user));
    }

    /**
     * Otwiera widok aukcji wygranych przez zalogowanego użytkownika.
     *
     * @param user zalogowany użytkownik
     */
    public static void setWonAuctionsView(User user) {
        setView("Serwis aukcyjny - Wygrane aukcje", new WonAuctions(user));
    }

    /**
     * Otwiera widok ofert złożonych przez zalogowanego użytkownika.
     *
     * @param user zalogowany użytkownik
     */
    public static void setMyBidsView(User user) {
        setView("Serwis aukcyjny - Moje oferty", new MyBids(user));
    }

    /**
     * Otwiera formularz wystawiania nowej aukcji.
     *
     * @param user zalogowany użytkownik
     */
    public static void setAddAuctionView(User user) {
        setView("Serwis aukcyjny - Dodaj aukcję", new AddAuction(user));
    }

    /**
     * Otwiera panel zarządzania kategoriami (dla administratora).
     *
     * @param user zalogowany administrator
     */
    public static void setCategoriesView(User user) {
        setView("Serwis aukcyjny - Kategorie aukcji", new Categories(user));
    }

    /**
     * Otwiera panel zarządzania kontami użytkowników (dla administratora).
     *
     * @param user zalogowany administrator
     */
    public static void setUsersView(User user) {
        setView("Serwis aukcyjny - Użytkownicy", new Users(user));
    }

    /**
     * Otwiera widok raportów administratora.
     *
     * @param user zalogowany administrator
     */
    public static void setReportsView(User user) {
        setView("Serwis aukcyjny - Raporty", new Reports(user));
    }
    

    private static void setView(String title, Panel view) {
        boolean wasVisible = frame.isVisible();
        Dimension oldSize = frame.getSize();
        currentListener = (view instanceof ServerListener listener) ? listener : null;
        frame.setTitle(title);
        frame.setContentPane(view);
        frame.pack();
        if (!wasVisible || !frame.getSize().equals(oldSize)) {
            frame.setLocationRelativeTo(null);
        }
        if (!wasVisible) {
            frame.setVisible(true);
        }
        frame.revalidate();
        frame.repaint();
    }

    /**
     * Sprawdza, czy podany widok jest aktualnie aktywnym odbiorcą komunikatów w oknie.
     *
     * @param listener instancja widoku do sprawdzenia
     * @return {@code true}, jeśli to aktualnie wyświetlany widok
     */
    public static boolean isCurrentListener(ServerListener listener) {
        return currentListener == listener;
    }

    /**
     * Przekazuje zdarzenie {@code EVENT|...} z wątku sieciowego do aktywnego widoku na wątku EDT
     * oraz obsługuje globalne powiadomienia (blokada konta, ogłoszenie zakończenia aukcji).
     *
     * @param message komunikat zdarzenia od serwera
     */
    public static void notifyCurrentView(String message) {
        if (message.startsWith("EVENT|USER_BLOCKED|")) {
            String blockedLogin = message.substring("EVENT|USER_BLOCKED|".length());
            if (currentUser != null && currentUser.getLogin().equals(blockedLogin)) {
                currentUser = null;
                Connection.sendAsync("LOGOUT", resp -> setViewLogin("Twoje konto zostało zablokowane"));
                return;
            }
        }
        ServerListener listener = currentListener;
        if (listener != null) {
            SwingUtilities.invokeLater(() -> {
                if (currentListener == listener) {
                    listener.handleMessage(message);
                }
            });
        }
        if (message.startsWith("EVENT|AUCTION_CLOSED|")) {
            String[] parts = message.split("\\|", -1);
            if (parts.length >= 6) {
                String id = parts[2];
                String title = parts[3];
                String price = parts[4];
                String winner = parts[5];
                User activeUser = currentUser;
                SwingUtilities.invokeLater(() -> {
                    String info;
                    if (activeUser != null && activeUser.getLogin().equals(winner)) {
                        info = "Gratulacje! Wygrałeś aukcję \"" + title + "\" (ID: " + id + ") za " + price + " zł!";
                    } else if (!winner.isEmpty()) {
                        info = "Aukcja \"" + title + "\" (ID: " + id + ") została zakończona.\nZwycięzca: " + winner + " (" + price + " zł).";
                    } else {
                        info = "Aukcja \"" + title + "\" (ID: " + id + ") została zakończona bez ofert.";
                    }
                    JOptionPane.showMessageDialog(frame, info, "Zakończenie aukcji", JOptionPane.INFORMATION_MESSAGE);
                });
            }
        }
    }

    /**
     * Zwraca obramowanie oddzielające kolejne wiersze tabeli.
     *
     * @return obramowanie wiersza
     */
    public static Border rowBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, WORD_BLUE),
                BorderFactory.createEmptyBorder(6, 0, 6, 0));
    }

    /**
     * Tworzy wiersz tabeli oparty na {@link GridBagLayout} o zadanych wagach kolumn.
     *
     * @param weights    tablica wag szerokości kolumn
     * @param components komponenty odpowiadające kolejnym kolumnom
     * @return zbudowany panel wiersza
     */
    public static Panel createTableRow(double[] weights, JComponent... components) {
        Panel row = new Panel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weighty = 1.0;
        for (int i = 0; i < components.length; i++) {
            gbc.gridx = i;
            gbc.weightx = weights[i];
            components[i].setPreferredSize(new Dimension(0, components[i].getPreferredSize().height));
            row.add(components[i], gbc);
        }
        return row;
    }

    /**
     * Tworzy wiersz trzech podpisanych pól formularza obok siebie (np. dzień/miesiąc/rok).
     *
     * @param l1 etykieta pierwszego pola
     * @param f1 pierwsze pole tekstowe
     * @param l2 etykieta drugiego pola
     * @param f2 drugie pole tekstowe
     * @param l3 etykieta trzeciego pola
     * @param f3 trzecie pole tekstowe
     * @return panel zawierający trzy pola
     */
    public static Panel createTripleRow(String l1, InputField f1, String l2, InputField f2, String l3, InputField f3) {
        Panel row = new Panel(new GridLayout(1, 3, 8, 0));
        row.add(createLabeledField(l1, f1));
        row.add(createLabeledField(l2, f2));
        row.add(createLabeledField(l3, f3));
        return row;
    }

    /**
     * Tworzy kontener z etykietą nad polem tekstowym.
     *
     * @param text  tekst etykiety
     * @param field pole tekstowe
     * @return panel z etykietą i polem
     */
    public static Panel createLabeledField(String text, InputField field) {
        Panel cell = new Panel(new BorderLayout());
        cell.add(new Label(text), BorderLayout.NORTH);
        cell.add(field, BorderLayout.CENTER);
        return cell;
    }

    /**
     * Formatuje pozostały czas do zakończenia aukcji w czytelnej postaci.
     *
     * @param endTime data i godzina zakończenia aukcji
     * @return sformatowany czas pozostały do końca lub {@code "00h 00m 00s"} po wygaśnięciu
     */
    public static String formatTimeLeft(LocalDateTime endTime) {
        if (endTime == null) {
            return "00h 00m 00s";
        }
        Duration duration = Duration.between(LocalDateTime.now(), endTime);
        if (duration.isNegative() || duration.isZero()) {
            return "00h 00m 00s";
        }
        long days = duration.toDays();
        long hours = duration.toHoursPart();
        long minutes = duration.toMinutesPart();
        long seconds = duration.toSecondsPart();
        if (days == 1) {
            return String.format("1 dzień %02dh %02dm %02ds", hours, minutes, seconds);
        }
        if (days > 1) {
            return String.format("%d dni %02dh %02dm %02ds", days, hours, minutes, seconds);
        }
        return String.format("%02dh %02dm %02ds", hours, minutes, seconds);
    }

    /**
     * Formatuje datę i godzinę w formacie {@code dd.MM.yyyy, HH:mm:ss}.
     *
     * @param time obiekt {@link LocalDateTime}
     * @return sformatowana data lub pusty string dla {@code null}
     */
    public static String formatBidTime(LocalDateTime time) {
        return time == null ? "" : time.format(BID_TIME_FORMAT);
    }

    /**
     * Tworzy element szczegółów aukcji w układzie klucz–wartość.
     *
     * @param key   etykieta pola
     * @param value tekstowa wartość pola
     * @return panel elementu szczegółów
     */
    public static Panel detailItem(String key, String value) {
        return detailItem(key, new Label(value));
    }

    /**
     * Tworzy element szczegółów aukcji w układzie klucz–komponent etykiety.
     *
     * @param key        etykieta pola
     * @param valueLabel komponent etykiety przechowujący wartość (np. aktualizowany licznik czasu)
     * @return panel elementu szczegółów
     */
    public static Panel detailItem(String key, Label valueLabel) {
        Panel item = new Panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        HeaderLabel keyLabel = new HeaderLabel(key);
        keyLabel.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 4));
        valueLabel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 8));
        item.add(keyLabel);
        item.add(valueLabel);
        return item;
    }

    /**
     * Konfiguruje wspólny szkielet widoku zalogowanego użytkownika (pasek górny, pasek boczny i treść).
     *
     * @param panel      główny panel widoku
     * @param body       panel centralnej treści widoku
     * @param user       zalogowany użytkownik
     * @param activeMenu nazwa aktywnej pozycji w menu bocznym
     */
    public static void initializePanel(Panel panel, Panel body, User user, String activeMenu) {
        currentUser = user;
        panel.setLayout(new BorderLayout());
        panel.setPreferredSize(new Dimension(1250, 650));
        body.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        panel.add(createTopBarString(user), BorderLayout.NORTH);
        panel.add(createSideBar(user, activeMenu), BorderLayout.WEST);
        panel.add(body, BorderLayout.CENTER);
    }

    /**
     * Tworzy górny pasek informacji o zalogowanym użytkowniku wraz z przyciskiem wylogowania.
     *
     * @param user zalogowany użytkownik
     * @return panel paska górnego
     */
    public static Panel createTopBarString(User user) {
        String userBar;
        if (user.isAdmin()) {
            userBar = user.getFirstName() + " " + user.getLastName() + ", Administrator";
        } else {
            userBar = user.getFirstName() + " " + user.getLastName() + ", Użytkownik";
        }
        Panel topBar = new Panel(new BorderLayout());
        Border line = BorderFactory.createMatteBorder(0, 0, 1, 0, WORD_BLUE);
        Border padding = BorderFactory.createEmptyBorder(4, 12, 4, 12);
        topBar.setBorder(BorderFactory.createCompoundBorder(line, padding));
        topBar.add(new Label(userBar), BorderLayout.WEST);
        Panel topRight = new Panel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        topRight.add(new Label(user.getLogin()));
        Button logoutButton = new Button("Wyloguj");

        logoutButton.addActionListener(e -> {
            logoutButton.setEnabled(false);
            Connection.sendAsync("LOGOUT", resp -> setViewLogin());
        });
        
        topRight.add(logoutButton);
        topBar.add(topRight, BorderLayout.EAST);
        return topBar;
    }

    /**
     * Tworzy lewy pasek nawigacji z pozycjami zależnymi od roli użytkownika.
     *
     * @param user       zalogowany użytkownik
     * @param activeMenu nazwa aktualnie wybranej zakładki
     * @return panel paska bocznego
     */
    public static Panel createSideBar(User user, String activeMenu) {
        Panel sidebar = new Panel(new BorderLayout());
        sidebar.setBackground(WORD_BLUE);
        sidebar.setPreferredSize(new Dimension(170, 0));

        Panel menu = new Panel(new GridLayout(0, 1));
        menu.setBackground(WORD_BLUE);

        SidebarButton auctionsButton = new SidebarButton("Aukcje", "Aukcje".equals(activeMenu));
        SidebarButton myAuctionsButton = new SidebarButton("Moje aukcje", "Moje aukcje".equals(activeMenu));
        SidebarButton myBidsButton = new SidebarButton("Moje oferty", "Moje oferty".equals(activeMenu));
        SidebarButton wonButton = new SidebarButton("Wygrane", "Wygrane".equals(activeMenu));
        SidebarButton addAuctionButton = new SidebarButton("Dodaj aukcję", "Dodaj aukcję".equals(activeMenu));

        auctionsButton.addActionListener(e -> {
            setAuctionsView(user);
        });
        myAuctionsButton.addActionListener(e -> {
            setMyAuctionsView(user);
        });
        myBidsButton.addActionListener(e -> {
            setMyBidsView(user);
        });
        wonButton.addActionListener(e -> {
            setWonAuctionsView(user);
        });
        addAuctionButton.addActionListener(e -> {
            setAddAuctionView(user);
        });

        menu.add(auctionsButton);
        menu.add(myAuctionsButton);
        menu.add(myBidsButton);
        menu.add(wonButton);
        menu.add(addAuctionButton);

        if (user.isAdmin()) {
            SidebarButton categoriesButton = new SidebarButton("Kategorie", "Kategorie".equals(activeMenu));
            SidebarButton usersButton = new SidebarButton("Użytkownicy", "Użytkownicy".equals(activeMenu));
            SidebarButton reportsButton = new SidebarButton("Raporty", "Raporty".equals(activeMenu));

            categoriesButton.addActionListener(e -> {
                setCategoriesView(user);
            });
            usersButton.addActionListener(e -> {
                setUsersView(user);
            });
            reportsButton.addActionListener(e -> {
                setReportsView(user);
            });

            menu.add(categoriesButton);
            menu.add(usersButton);
            menu.add(reportsButton);
        }

        sidebar.add(menu, BorderLayout.NORTH);
        return sidebar;
    }

    /** Ostylowane główne okno aplikacji. */
    public static class Frame extends JFrame {
        /** Tworzy okno z białym tłem zawartości. */
        public Frame() {
            super();
            getContentPane().setBackground(WHITE);
        }
    }

    /** Ostylowany panel bazowy z białym tłem. */
    public static class Panel extends JPanel {
        /** Tworzy panel z domyślnym układem. */
        public Panel() {
            super();
            style();
        }

        /**
         * Tworzy panel z zadanym menedżerem układu.
         *
         * @param layout menedżer układu
         */
        public Panel(LayoutManager layout) {
            super(layout);
            style();
        }

        private void style() {
            setBackground(WHITE);
        }
    }

    /** Główny ostylowany przycisk z obsługą efektu najechania myszą. */
    public static class Button extends JButton {
        /** Tworzy pusty przycisk. */
        public Button() {
            this("");
        }

        /**
         * Tworzy przycisk z tekstem w domyślnej kolorystyce.
         *
         * @param text etykieta przycisku
         */
        public Button(String text) {
            this(text, WORD_BLUE, WHITE, WORD_BLUE_HOVER, WHITE,
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(WHITE, 2),
                            BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        }

        /**
         * Konstruktor bazowy dla podklas przycisków o niestandardowej kolorystyce.
         *
         * @param text    etykieta przycisku
         * @param bg      kolor tła
         * @param fg      kolor tekstu
         * @param hoverBg kolor tła po najechaniu
         * @param hoverFg kolor tekstu po najechaniu
         * @param border  obramowanie przycisku
         */
        protected Button(String text, Color bg, Color fg, Color hoverBg, Color hoverFg, Border border) {
            super(text);
            setFont(FONT_REGULAR);
            setBackground(bg);
            setForeground(fg);
            setOpaque(true);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(border);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    setBackground(hoverBg);
                    setForeground(hoverFg);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    setBackground(bg);
                    setForeground(fg);
                }
            });
        }
    }

    /** Czerwony przycisk przeznaczony dla operacji destrukcyjnych (np. usuwanie/odblokowanie). */
    public static class RedButton extends Button {
        /**
         * Tworzy czerwony przycisk z zadaną etykietą.
         *
         * @param text etykieta przycisku
         */
        public RedButton(String text) {
            super(text, WHITE, ERROR_RED, ERROR_RED, WHITE,
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(WHITE, 2),
                            BorderFactory.createCompoundBorder(
                                    BorderFactory.createLineBorder(ERROR_RED, 1),
                                    BorderFactory.createEmptyBorder(5, 9, 5, 9))));
        }
    }

    /** Kompaktowy przycisk używany w wierszach tabel i paskach filtrów. */
    public static class SmallButton extends Button {
        /**
         * Tworzy mniejszy przycisk z zadaną etykietą.
         *
         * @param text etykieta przycisku
         */
        public SmallButton(String text) {
            super(text, WORD_BLUE, WHITE, WORD_BLUE_HOVER, WHITE,
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(WHITE, 2),
                            BorderFactory.createEmptyBorder(4, 8, 4, 8)));
            setFont(FONT_SMALL);
        }
    }

    /** Przycisk pozycji menu w lewym pasku nawigacji. */
    public static class SidebarButton extends JButton {
        /**
         * Tworzy przycisk menu bocznego.
         *
         * @param text   etykieta zakładki
         * @param active czy zakładka jest aktualnie wybrana
         */
        public SidebarButton(String text, boolean active) {
            super(text);
            setFont(FONT_REGULAR);
            setOpaque(true);
            setFocusPainted(false);
            setBorderPainted(false);
            setHorizontalAlignment(SwingConstants.LEFT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(9, 20, 9, 20));

            if (active) {
                setBackground(WHITE);
                setForeground(WORD_BLUE);
            } else {
                setBackground(WORD_BLUE);
                setForeground(WHITE);
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        setForeground(WHITE_HOVER);
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        setForeground(WHITE);
                    }
                });
            }
        }
    }

    /** Podstawowa ostylowana etykieta tekstowa. */
    public static class Label extends JLabel {
        /** Tworzy pustą etykietę. */
        public Label() {
            super();
            style();
        }

        /**
         * Tworzy etykietę z zadanym tekstem.
         *
         * @param text treść etykiety
         */
        public Label(String text) {
            super(text);
            style();
        }

        private void style() {
            setFont(FONT_REGULAR);
            setForeground(BLACK);
            setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        }
    }

    /** Pogrubiona etykieta nagłówkowa używana w tabelach i tytułach sekcji. */
    public static class HeaderLabel extends Label {
        /** Tworzy pustą etykietę nagłówkową. */
        public HeaderLabel() {
            super();
            setFont(FONT_BOLD);
        }

        /**
         * Tworzy etykietę nagłówkową z zadanym tekstem.
         *
         * @param text tekst nagłówka
         */
        public HeaderLabel(String text) {
            super(text);
            setFont(FONT_BOLD);
        }
    }

    /** Mniejsza etykieta do wyświetlania identyfikatorów liczbowych. */
    public static class IdLabel extends Label {
        /**
         * Tworzy etykietę identyfikatora.
         *
         * @param text tekst identyfikatora
         */
        public IdLabel(String text) {
            super(text);
            setFont(FONT_SMALL);
        }
    }

    /** Etykieta w kolorze czerwonym służąca do prezentacji komunikatów błędów. */
    public static class ErrorLabel extends Label {
        /** Tworzy pustą etykietę błędu. */
        public ErrorLabel() {
            super();
            setForeground(ERROR_RED);
        }

        /**
         * Tworzy etykietę błędu z zadanym tekstem.
         *
         * @param text treść komunikatu błędu
         */
        public ErrorLabel(String text) {
            super(text);
            setForeground(ERROR_RED);
        }
    }

    /** Pole tekstowe z dolnym podkreśleniem używane w formularzach logowania i rejestracji. */
    public static class TextField extends JTextField {
        /** Tworzy puste pole tekstowe. */
        public TextField() {
            super(18);
            style();
        }

        /**
         * Tworzy pole tekstowe z wartością początkową.
         *
         * @param text wartość początkowa
         */
        public TextField(String text) {
            super(text, 18);
            style();
        }

        private void style() {
            setFont(FONT_REGULAR);
            setForeground(BLACK);
            setBackground(WHITE);
            setCaretColor(WORD_BLUE);
            Border margin = BorderFactory.createLineBorder(WHITE, 4);
            Border line = BorderFactory.createMatteBorder(0, 0, 1, 0, WORD_BLUE);
            Border padding = BorderFactory.createEmptyBorder(5, 6, 5, 6);
            setBorder(BorderFactory.createCompoundBorder(margin, BorderFactory.createCompoundBorder(line, padding)));
        }
    }

    /** Pole tekstowe z pełnym obramowaniem używane w formularzach i filtrach. */
    public static class InputField extends JTextField {
        /** Tworzy puste pole wejściowe. */
        public InputField() {
            super(18);
            style();
        }

        /**
         * Tworzy pole wejściowe z wartością początkową.
         *
         * @param text wartość początkowa
         */
        public InputField(String text) {
            super(text, 18);
            style();
        }

        private void style() {
            setFont(FONT_REGULAR);
            setForeground(BLACK);
            setBackground(WHITE);
            setCaretColor(WORD_BLUE);
            Border margin = BorderFactory.createLineBorder(WHITE, 3);
            Border line = BorderFactory.createLineBorder(WORD_BLUE, 1);
            Border padding = BorderFactory.createEmptyBorder(5, 8, 5, 8);
            setBorder(BorderFactory.createCompoundBorder(margin, BorderFactory.createCompoundBorder(line, padding)));
        }
    }

    /** Wieloliniowe pole tekstowe z zawijaniem wierszy dla opisów aukcji. */
    public static class TextArea extends JTextArea {
        /** Tworzy puste pole wieloliniowe. */
        public TextArea() {
            super(3, 18);
            style();
        }

        /**
         * Tworzy pole wieloliniowe z wartością początkową.
         *
         * @param text wartość początkowa
         */
        public TextArea(String text) {
            super(text, 3, 18);
            style();
        }

        private void style() {
            setFont(FONT_REGULAR);
            setForeground(BLACK);
            setBackground(WHITE);
            setCaretColor(WORD_BLUE);
            setLineWrap(true);
            setWrapStyleWord(true);
            Border margin = BorderFactory.createLineBorder(WHITE, 3);
            Border line = BorderFactory.createLineBorder(WORD_BLUE, 1);
            Border padding = BorderFactory.createEmptyBorder(5, 8, 5, 8);
            setBorder(BorderFactory.createCompoundBorder(margin, BorderFactory.createCompoundBorder(line, padding)));
        }
    }

    /**
     * Ostylowana lista rozwijana.
     *
     * @param <T> typ elementów na liście rozwijanej
     */
    public static class ComboBox<T> extends JComboBox<T> {
        /** Tworzy pustą listę rozwijaną. */
        public ComboBox() {
            super();
            style();
        }

        private void style() {
            setFont(FONT_REGULAR);
            setForeground(BLACK);
            setBackground(WHITE);
            Border margin = BorderFactory.createLineBorder(WHITE, 3);
            Border line = BorderFactory.createLineBorder(WORD_BLUE, 1);
            setBorder(BorderFactory.createCompoundBorder(margin, line));
        }
    }

    /** Ostylowane pole hasła z dolnym podkreśleniem. */
    public static class PasswordField extends JPasswordField {
        /** Tworzy puste pole hasła. */
        public PasswordField() {
            super(18);
            style();
        }

        private void style() {
            setFont(FONT_REGULAR);
            setForeground(BLACK);
            setBackground(WHITE);
            setCaretColor(WORD_BLUE);
            Border margin = BorderFactory.createLineBorder(WHITE, 4);
            Border line = BorderFactory.createMatteBorder(0, 0, 1, 0, WORD_BLUE);
            Border padding = BorderFactory.createEmptyBorder(5, 6, 5, 6);
            setBorder(BorderFactory.createCompoundBorder(margin, BorderFactory.createCompoundBorder(line, padding)));
        }
    }

    /** Ostylowany kontener przewijany z pionowym paskiem przewijania. */
    public static class ScrollPane extends JScrollPane {
        /**
         * Tworzy kontener przewijany dla przekazanego panelu zawartości.
         *
         * @param content panel zawartości do przewijania
         */
        public ScrollPane(Panel content) {
            super();
            Panel wrapper = new Panel(new BorderLayout());
            wrapper.add(content, BorderLayout.NORTH);
            setViewportView(wrapper);
            getViewport().setBackground(WHITE);
            setBackground(WHITE);
            setBorder(BorderFactory.createEmptyBorder());
            setHorizontalScrollBarPolicy(HORIZONTAL_SCROLLBAR_NEVER);
            setVerticalScrollBarPolicy(VERTICAL_SCROLLBAR_AS_NEEDED);
            getVerticalScrollBar().setUnitIncrement(16);
            getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
            getVerticalScrollBar().setUI(new BasicScrollBarUI() {
                @Override
                protected void configureScrollBarColors() {
                    this.thumbColor = WORD_BLUE;
                    this.trackColor = WHITE;
                }

                @Override
                protected JButton createDecreaseButton(int orientation) {
                    return emptyButton();
                }

                @Override
                protected JButton createIncreaseButton(int orientation) {
                    return emptyButton();
                }

                private JButton emptyButton() {
                    JButton button = new JButton();
                    button.setPreferredSize(new Dimension(0, 0));
                    return button;
                }
            });
        }
    }
}
