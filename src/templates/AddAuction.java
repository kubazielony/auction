package templates;

import java.awt.BorderLayout;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;

import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.Category;
import model.Error;
import model.Model;
import model.User;
import java.util.ArrayList;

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

    public AddAuction(User user) {
        this.categories = new ArrayList<>();
        this.handleMessage(Connection.sendAndReceive("GET_CATEGORIES"));

        this.user = user;
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        for (Category category : categories) {
            categorySelect.addItem(category.getName());
        }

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

            String category = categorySelect.getSelectedItem() != null ? categorySelect.getSelectedItem().toString(): "";
            String price = startingPriceField.getText().trim();
            String query = "CREATE_AUCTION|AUCTION|ID|"
                    + titleField.getText().trim() + "|"
                    + descriptionArea.getText().trim() + "|"
                    + category + "|"
                    + user.getLogin() + "||"
                    + price + "|"
                    + price + "|"
                    + stepField.getText().trim() + "|"
                    + endTime + "|true";

            this.handleMessage(Connection.sendAndReceive(query));
        });

        body.add(new ScrollPane(form), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Dodaj aukcję");
    }

    private void addRow(JComponent component) {
        component.setAlignmentX(LEFT_ALIGNMENT);
        form.add(component);
    }

    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "MY_AUCTIONS" -> {
                GUI.setMyAuctionsView(user);
            }
            case "CATEGORIES" -> {
                List<Model> models = Model.toObjects(message);
                List<Category> categories = new ArrayList<>();
                for (Model model : models){
                    if (model instanceof Category){
                        categories.add((Category)model);
                    }
                }
                this.categories = categories;
            }
            case "ERROR" -> {
                Error error = new Error().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
