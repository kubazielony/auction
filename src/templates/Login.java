package templates;

import java.awt.GridLayout;
import javax.swing.BorderFactory;

import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.Error;
import model.Model;
import model.User;

public class Login extends Panel implements ServerListener {
    private final TextField loginField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Button loginButton = new Button("Zaloguj się");
    private final Button registerButton = new Button("Zarejestruj się");
    private final ErrorLabel errorLabel = new ErrorLabel();

    public Login() {
        setLayout(new GridLayout(0, 1));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        add(new Label("Login:"));
        add(loginField);
        add(new Label("Hasło:"));
        add(passwordField);
        add(errorLabel);
        add(loginButton);
        add(registerButton);

        loginButton.addActionListener(e -> {
            String login = loginField.getText();
            String password = new String(passwordField.getPassword());
            this.handleMessage(Connection.sendAndReceive("LOGIN|USER|" + login + "|" + password));
        });

        registerButton.addActionListener(e -> {
            GUI.setViewRegister();
        });
    }

    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "LOGIN_OK" -> {
                User user = new User().toObject(message);
                GUI.setAuctionsView(user);
            }
            case "ERROR" -> {
                Error error = new Error().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
