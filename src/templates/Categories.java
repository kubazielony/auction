package templates;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;

import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.Error; 
import model.Model;
import model.Category;
import model.User;
import java.util.List;
import java.util.ArrayList;

public class Categories extends Panel implements ServerListener {
    private final Panel body = new Panel(new BorderLayout());
    private final Panel table = new Panel(new GridLayout(0, 1, 0, 4));
    private final InputField nameField = new InputField();
    private final Button addButton = new Button("Dodaj");
    private final ErrorLabel errorLabel = new ErrorLabel();

    public Categories(User user) {
        Panel addPanel = new Panel(new BorderLayout(8, 0));
        addPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        addPanel.add(nameField, BorderLayout.CENTER);
        addPanel.add(addButton, BorderLayout.EAST);

        addButton.addActionListener(e -> {
            this.handleMessage(Connection.sendAndReceive("ADD_CATEGORY|CATEGORY|" + nameField.getText()));
            nameField.setText("");
        });

        this.handleMessage(Connection.sendAndReceive("GET_CATEGORIES"));
        body.add(addPanel, BorderLayout.NORTH);
        body.add(new ScrollPane(table), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Kategorie");
    }

    private void addHeader() {
        Panel row = new Panel(new GridLayout(1, 6));
        row.add(new HeaderLabel("Nazwa"));
        row.add(new HeaderLabel(""));
        row.add(new HeaderLabel(""));
        row.add(new HeaderLabel(""));
        row.add(new HeaderLabel(""));
        row.add(new HeaderLabel(""));
        table.add(row);
    }

    private void addRow(String name) {
        Panel row = new Panel(new GridLayout(1, 6));
        row.setBorder(GUI.rowBorder());
        row.add(new Label(name));
        row.add(new Label(""));
        row.add(new Label(""));
        row.add(new Label(""));
        row.add(new Label(""));
        row.add(new Label(""));

        RedButton deleteButton = new RedButton("Usuń");

        deleteButton.addActionListener(e -> {
            this.handleMessage(Connection.sendAndReceive("DELETE_CATEGORY|CATEGORY|" + name));
        });

        row.add(deleteButton);
        table.add(row);
    }

    private void buildRows(List<Category> categories) {
        table.removeAll();
        addHeader();
        for (Category category : categories){
            String name = category.getName();
            addRow(name);
        }
        table.revalidate();
        table.repaint();
    }

    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "CATEGORIES" -> {
                List<Model> models = Model.toObjects(message);
                List<Category> categories = new ArrayList<>();
                for (Model model : models){
                    if (model instanceof Category){
                        categories.add((Category)model);
                    }
                }
                buildRows(categories);
            }
            case "ERROR" -> {
                Error error = new Error().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
