package client.templates;

import java.awt.BorderLayout;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;

import client.ClientQuery;
import client.ClientQueryManager;
import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.Category;
import model.ErrorMessage;
import model.Model;
import model.User;
import java.util.ArrayList;

/**
 * Widok formularza wystawiania nowej aukcji wraz z walidacją danych i wyborem kategorii.
 */
public class AddAuction extends Panel implements ServerListener {
    private final Panel body = new Panel(new BorderLayout());
    private final Panel form = new Panel();
    private List<Category> categories;

    private final InputField titleField = new InputField();
    private final TextArea descriptionArea = new TextArea();
    private final ComboBox<String> categorySelect = new ComboBox<>();
    private final InputField startingPriceField = new InputField();
    private final InputField stepField = new InputField();

    private final InputField dayField = new InputField();
    private final InputField monthField = new InputField();
    private final InputField yearField = new InputField();
    private final InputField hourField = new InputField();
    private final InputField minuteField = new InputField();
    private final InputField secondField = new InputField();

    private final Button addButton = new Button("Dodaj");
    private final ErrorLabel errorLabel = new ErrorLabel(" ");
    private final User user;

    /**
     * Tworzy widok dodawania aukcji dla zalogowanego użytkownika.
     *
     * @param user zalogowany użytkownik
     */
    public AddAuction(User user) {
        this.categories = new ArrayList<>();
        this.user = user;
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        addRow(new Label("Tytuł"));
        addRow(titleField);

        addRow(new Label("Opis"));
        addRow(descriptionArea);

        addRow(new Label("Kategoria"));
        addRow(categorySelect);

        addRow(new Label("Cena wywoławcza"));
        addRow(startingPriceField);

        addRow(new Label("Min. kwota przebicia"));
        addRow(stepField);

        addRow(new Label("Czas zakończenia aukcji"));
        addRow(GUI.createTripleRow("Dzień", dayField, "Miesiąc", monthField, "Rok", yearField));
        addRow(GUI.createTripleRow("Godzina", hourField, "Minuta", minuteField, "Sekunda", secondField));

        form.add(Box.createVerticalStrut(10));
        addRow(addButton);

        addButton.addActionListener(e -> {
            errorLabel.setText(" ");

            String title = titleField.getText().trim();
            if (title.isEmpty()) {
                errorLabel.setText("Podaj tytuł aukcji");
                return;
            }
            if (title.length() > 50) {
                errorLabel.setText("Tytuł może mieć maksymalnie 50 znaków");
                return;
            }

            String description = descriptionArea.getText().trim();
            if (description.isEmpty()) {
                errorLabel.setText("Podaj opis aukcji");
                return;
            }
            if (description.length() > 150) {
                errorLabel.setText("Opis może mieć maksymalnie 150 znaków");
                return;
            }

            String category = categorySelect.getSelectedItem() != null
                    ? categorySelect.getSelectedItem().toString().trim()
                    : "";
            if (category.isEmpty() || category.length() > 30) {
                errorLabel.setText("Nieprawidłowa kategoria");
                return;
            }

            int price;
            try {
                price = Integer.parseInt(startingPriceField.getText().trim());
                if (price <= 0) {
                    errorLabel.setText("Cena wywoławcza musi być większa od 0");
                    return;
                }
            } catch (NumberFormatException ex) {
                errorLabel.setText("Cena wywoławcza musi być liczbą całkowitą");
                return;
            }

            int step;
            try {
                step = Integer.parseInt(stepField.getText().trim());
                if (step <= 0) {
                    errorLabel.setText("Min. kwota przebicia musi być większa od 0");
                    return;
                }
            } catch (NumberFormatException ex) {
                errorLabel.setText("Min. kwota przebicia musi być liczbą całkowitą");
                return;
            }

            LocalDateTime endTime;
            try {
                endTime = LocalDateTime.of(
                    Integer.parseInt(yearField.getText().trim()),
                    Integer.parseInt(monthField.getText().trim()),
                    Integer.parseInt(dayField.getText().trim()),
                    Integer.parseInt(hourField.getText().trim()),
                    Integer.parseInt(minuteField.getText().trim()),
                    Integer.parseInt(secondField.getText().trim())
                );
            } catch (Exception ex) {
                errorLabel.setText("Nieprawidłowa data lub godzina");
                return;
            }
            if (!endTime.isAfter(LocalDateTime.now())) {
                errorLabel.setText("Data zakończenia musi być w przyszłości");
                return;
            }

            ClientQuery query2 = ClientQueryManager.buildQuery(
                "CREATE_AUCTION",
                "AUCTION", "0", title,
                description, category,
                user.getLogin(), "", price, price, step,
                endTime.toString(), "true"
            );

            if (query2.isValid()) {
                Connection.sendAsync(query2.getMessage(), response -> {
                    if (GUI.isCurrentListener(this)) {
                        this.handleMessage(response);
                    }
                });
            } else {
                errorLabel.setText(query2.getMessage());
            }
        });

        body.add(new ScrollPane(form), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Dodaj aukcję");

        ClientQuery query1 = ClientQueryManager.buildQuery("GET_CATEGORIES");
        if (query1.isValid()) {
            Connection.sendAsync(query1.getMessage(), response -> {
                if (GUI.isCurrentListener(this)) {
                    this.handleMessage(response);
                }
            });
        } else {
            errorLabel.setText(query1.getMessage());
        }
    }

    private void addRow(JComponent component) {
        component.setAlignmentX(LEFT_ALIGNMENT);
        form.add(component);
    }

    /** {@inheritDoc} */
    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "MY_AUCTIONS" -> {
                GUI.setMyAuctionsView(user);
            }
            case "CATEGORIES" -> {
                List<Model> models = Model.toObjects(message);
                List<Category> loaded = new ArrayList<>();
                for (Model model : models){
                    if (model instanceof Category){
                        loaded.add((Category)model);
                    }
                }
                this.categories = loaded;
                String selected = categorySelect.getSelectedItem() != null
                        ? categorySelect.getSelectedItem().toString()
                        : null;
                categorySelect.removeAllItems();
                for (Category category : this.categories) {
                    categorySelect.addItem(category.getName());
                }
                if (selected != null) {
                    categorySelect.setSelectedItem(selected);
                }
            }
            case "EVENT" -> {
                if (message.startsWith("EVENT|CATEGORIES_CHANGED")) {
                    ClientQuery query = ClientQueryManager.buildQuery("GET_CATEGORIES");
                    if (query.isValid()) {
                        Connection.sendAsync(query.getMessage(), response -> {
                            if (GUI.isCurrentListener(this)) {
                                this.handleMessage(response);
                            }
                        });
                    }
                }
            }
            case "ERROR" -> {
                ErrorMessage error = new ErrorMessage().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
