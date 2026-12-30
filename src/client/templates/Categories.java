package client.templates;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;

import client.ClientQuery;
import client.ClientQueryManager;
import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.ErrorMessage;
import model.Model;
import model.Category;
import model.User;
import java.util.List;
import java.util.ArrayList;

/**
 * Panel administratora do zarządzania kategoriami aukcji (dodawanie i usuwanie).
 */
public class Categories extends Panel implements ServerListener {
    private final Panel body = new Panel(new BorderLayout());
    private final Panel table = new Panel(new GridLayout(0, 1, 0, 4));
    private final InputField nameField = new InputField();
    private final Button addButton = new Button("Dodaj");
    private final ErrorLabel errorLabel = new ErrorLabel();

    /**
     * Tworzy widok zarządzania kategoriami dla administratora.
     *
     * @param user zalogowany administrator
     */
    public Categories(User user) {
        Panel addPanel = new Panel(new BorderLayout(8, 0));
        addPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        addPanel.add(nameField, BorderLayout.CENTER);
        addPanel.add(addButton, BorderLayout.EAST);

        addButton.addActionListener(e -> {
            errorLabel.setText(" ");
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                errorLabel.setText("Podaj nazwę kategorii");
                return;
            }
            if (name.length() > 30) {
                errorLabel.setText("Nazwa kategorii może mieć maksymalnie 30 znaków");
                return;
            }
            ClientQuery query = ClientQueryManager.buildQuery("ADD_CATEGORY", "CATEGORY", name);
            if (query.isValid()) {
                nameField.setText("");
                Connection.sendAsync(query.getMessage(), response -> {
                    if (GUI.isCurrentListener(this)) {
                        this.handleMessage(response);
                    }
                });
            } else {
                errorLabel.setText(query.getMessage());
            }
        });

        ClientQuery getQuery = ClientQueryManager.buildQuery("GET_CATEGORIES");
        if (getQuery.isValid()) {
            Connection.sendAsync(getQuery.getMessage(), response -> {
                if (GUI.isCurrentListener(this)) {
                    this.handleMessage(response);
                }
            });
        } else {
            errorLabel.setText(getQuery.getMessage());
        }
        body.add(addPanel, BorderLayout.NORTH);
        body.add(new ScrollPane(table), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Kategorie");
    }

    private static final double[] COL_WEIGHTS = { 5.0, 0.8 };

    private void addHeader() {
        Panel row = GUI.createTableRow(COL_WEIGHTS,
                new HeaderLabel("Nazwa"),
                new HeaderLabel(""));
        table.add(row);
    }

    private void addRow(String name) {
        RedButton deleteButton = new RedButton("Usuń");

        deleteButton.addActionListener(e -> {
            errorLabel.setText(" ");
            ClientQuery query = ClientQueryManager.buildQuery("DELETE_CATEGORY", "CATEGORY", name);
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

        Panel row = GUI.createTableRow(COL_WEIGHTS,
                new Label(name),
                deleteButton);
        row.setBorder(GUI.rowBorder());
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

    /** {@inheritDoc} */
    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "CATEGORIES" -> {
                errorLabel.setText(" ");
                List<Model> models = Model.toObjects(message);
                List<Category> categories = new ArrayList<>();
                for (Model model : models){
                    if (model instanceof Category){
                        categories.add((Category)model);
                    }
                }
                buildRows(categories);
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
                    } else {
                        errorLabel.setText(query.getMessage());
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
