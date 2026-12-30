package client.templates;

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

/**
 * Widok formularza rejestracji nowego konta użytkownika z walidacją siły hasła i długości pól.
 */
public class Register extends Panel implements ServerListener {
    private final TextField firstNameField = new TextField();
    private final TextField lastNameField = new TextField();
    private final TextField loginField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Button registerButton = new Button("Zarejestruj się");
    private final Button loginButton = new Button("Zaloguj się");
    private final ErrorLabel errorLabel = new ErrorLabel();

    /** Tworzy panel formularza rejestracji. */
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
            errorLabel.setText(" ");
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String login = loginField.getText().trim();
            String password = new String(passwordField.getPassword());

            if (firstName.isEmpty() || lastName.isEmpty() || login.isEmpty() || password.isEmpty()) {
                errorLabel.setText("Wypełnij wszystkie pola");
                return;
            }
            if (firstName.length() > 30 || lastName.length() > 30 || login.length() > 30 || password.length() > 30) {
                errorLabel.setText("Każde pole może mieć maksymalnie 30 znaków");
                return;
            }
            if (login.length() < 3) {
                errorLabel.setText("Login musi mieć min. 3 znaki");
                return;
            }
            if (password.length() < 8) {
                errorLabel.setText("Hasło musi mieć min. 8 znaków");
                return;
            }
            boolean hasUpper = false;
            boolean hasDigit = false;
            for (int i = 0; i < password.length(); i++) {
                char c = password.charAt(i);
                if (Character.isUpperCase(c)) {
                    hasUpper = true;
                }
                if (Character.isDigit(c)) {
                    hasDigit = true;
                }
            }
            if (!hasUpper) {
                errorLabel.setText("Hasło musi zawierać min. 1 wielką literę");
                return;
            }
            if (!hasDigit) {
                errorLabel.setText("Hasło musi zawierać min. 1 cyfrę");
                return;
            }

            ClientQuery query = ClientQueryManager.buildQuery("REGISTER", "USER", login, password, firstName, lastName);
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

        loginButton.addActionListener(e -> {
            GUI.setViewLogin();
        });
    }

    /** {@inheritDoc} */
    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "REGISTER_OK" -> {
                GUI.setViewLogin();
            }
            case "ERROR" -> {
                ErrorMessage error = new ErrorMessage().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
