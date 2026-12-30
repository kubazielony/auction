package templates;

import java.awt.GridLayout;
import javax.swing.BorderFactory;

import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.Error;
import model.Model;

public class Register extends Panel implements ServerListener {
    private final TextField firstNameField = new TextField();
    private final TextField lastNameField = new TextField();
    private final TextField loginField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Button registerButton = new Button("Zarejestruj się");
    private final Button loginButton = new Button("Zaloguj się");
    private final ErrorLabel errorLabel = new ErrorLabel();

    public Register() {
        setLayout(new GridLayout(0, 1));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        add(new Label("Imię:"));
        add(firstNameField);
        add(new Label("Nazwisko:"));
        add(lastNameField);
        add(new Label("Login:"));
        add(loginField);
        add(new Label("Hasło:"));
        add(passwordField);
        add(errorLabel);
        add(registerButton);
        add(loginButton);

        registerButton.addActionListener(e -> {
            String firstName = firstNameField.getText();
            String lastName = lastNameField.getText();
            String login = loginField.getText();
            String password = new String(passwordField.getPassword());
            this.handleMessage(Connection.sendAndReceive("REGISTER|USER|" + login + "|" + password + "|" + firstName + "|" + lastName));
        });

        loginButton.addActionListener(e -> {
            GUI.setViewLogin();
        });
    }

    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "REGISTER_OK" -> {
                GUI.setViewLogin();
            }
            case "ERROR" -> {
                Error error = new Error().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
