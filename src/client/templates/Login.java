package client.templates;

import java.awt.GridLayout;
import javax.swing.BorderFactory;

import client.ClientQueryManager;
import client.ClientQuery;
import client.Connection;
import client.GUI;
import client.GUI.*;
import client.ServerListener;
import model.ErrorMessage;
import model.Model;
import model.User;

/**
 * Widok ekranu logowania do systemu aukcyjnego.
 */
public class Login extends Panel implements ServerListener {
    private final TextField loginField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Button loginButton = new Button("Zaloguj się");
    private final Button registerButton = new Button("Zarejestruj się");
    private final ErrorLabel errorLabel = new ErrorLabel();

    /** Tworzy formularz logowania bez komunikatu błędu. */
    public Login() {
        this(null);
    }

    /**
     * Tworzy formularz logowania z opcjonalnym początkowym komunikatem błędu.
     *
     * @param initialError treść komunikatu do wyświetlenia (np. po blokadzie konta) lub {@code null}
     */
    public Login(String initialError) {
        setLayout(new GridLayout(0, 1));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        if (initialError != null && !initialError.isEmpty()) {
            errorLabel.setText(initialError);
        }

        add(new Label("Login:"));
        add(loginField);
        add(new Label("Hasło:"));
        add(passwordField);
        add(errorLabel);
        add(loginButton);
        add(registerButton);

        loginButton.addActionListener(e -> {
            errorLabel.setText(" ");
            String login = loginField.getText().trim();
            String password = new String(passwordField.getPassword());
            if (login.isEmpty() || password.isEmpty()) {
                errorLabel.setText("Wypełnij wszystkie pola");
                return;
            }
            ClientQuery query = ClientQueryManager.buildQuery("LOGIN", "USER", login, password);
            if (query.isValid()){
                Connection.sendAsync(query.getMessage(), response -> {
                    if (GUI.isCurrentListener(this)) {
                        this.handleMessage(response);
                    }
                });
            }
            else{
                errorLabel.setText(query.getMessage());
            }
        });

        registerButton.addActionListener(e -> {
            GUI.setViewRegister();
        });
    }

    /** {@inheritDoc} */
    @Override
    public void handleMessage(String message) {
        String command = Model.parseCommand(message);
        switch (command) {
            case "LOGIN_OK" -> {
                User user = new User().toObject(message);
                GUI.setAuctionsView(user);
            }
            case "ERROR" -> {
                ErrorMessage error = new ErrorMessage().toObject(message);
                errorLabel.setText(error.getName());
            }
        }
    }
}
