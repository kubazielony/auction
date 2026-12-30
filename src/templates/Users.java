package templates;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.Error;
import model.Model;
import model.User;
import java.util.List;
import java.util.ArrayList;

public class Users extends Panel implements ServerListener {
    private final Panel body = new Panel(new BorderLayout());
    private final Panel table = new Panel(new GridLayout(0, 1, 0, 4));
    private final ErrorLabel errorLabel = new ErrorLabel();

    public Users(User user) {
        this.handleMessage(Connection.sendAndReceive("GET_USERS"));
        body.add(new ScrollPane(table), BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);

        GUI.initializePanel(this, body, user, "Użytkownicy");
    }

    private void addHeader() {
        Panel row = new Panel(new GridLayout(1, 6));
        row.add(new HeaderLabel("Login"));
        row.add(new HeaderLabel("Imię"));
        row.add(new HeaderLabel("Nazwisko"));
        row.add(new HeaderLabel("Rodzaj konta"));
        row.add(new HeaderLabel("Status"));
        row.add(new HeaderLabel(""));
        table.add(row);
    }

    private void addRow(String login, String firstName, String lastName, String admin, String blocked) {
        Panel row = new Panel(new GridLayout(1, 6));
        row.setBorder(GUI.rowBorder());

        Label loginText, firstNameText, lastNameText, adminText, blockedText;

        if (blocked.equals("true")){
            loginText = new ErrorLabel(login);
            firstNameText = new ErrorLabel(firstName);
            lastNameText = new ErrorLabel(lastName);
            adminText = new ErrorLabel(admin.equals("true") ? "Administrator" : "Użytkownik");
            blockedText = new ErrorLabel("Zablokowane");
        } else {
            loginText = new Label(login);
            firstNameText = new Label(firstName);
            lastNameText = new Label(lastName);
            adminText = new Label(admin.equals("true") ? "Administrator" : "Użytkownik");
            blockedText = new Label("Aktywne");
        }
        
        row.add(loginText);
        row.add(firstNameText);
        row.add(lastNameText);
        row.add(adminText);
        row.add(blockedText);

        if (!admin.equals("true")){
            Button blockButton;
            if (blocked.equals("true")) {
                blockButton = new RedButton("Odblokuj");
            }
            else {
                blockButton = new Button("Zablokuj");
            }
            blockButton.addActionListener(e -> {
                if (blocked.equals("true")){
                    this.handleMessage(Connection.sendAndReceive("UNBLOCK_USER|USER|" + login));
                }
                else{
                    this.handleMessage(Connection.sendAndReceive("BLOCK_USER|USER|" + login));
                }
            });
            row.add(blockButton);
        }
        else{
            row.add(new Label(""));
        }
        table.add(row);
    }

    private void buildRows(List<User> users) {
        table.removeAll();
        addHeader();
        for (User user : users){
            addRow(
                user.getLogin(),
                user.getFirstName(),
                user.getLastName(),
                String.valueOf(user.isAdmin()),
                String.valueOf(user.isBlocked())
            );
        }
        table.revalidate();
        table.repaint();
    }

    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "USERS" -> {
                List<Model> models = Model.toObjects(message);
                List<User> users = new ArrayList<>();
                for (Model model : models){
                    if (model instanceof User){
                        users.add((User)model);
                    }
                }
                buildRows(users);
            }
            case "ERROR" -> {
                Error error = new Error().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
