package server;

import java.util.List;

import model.User;

/**
 * Serwis obsługujący uwierzytelnianie, rejestrację oraz zarządzanie kontami użytkowników
 * (lista użytkowników, blokowanie i odblokowywanie przez administratora).
 */
public class UserService implements Service {
    private final AppService appService;

    /**
     * Tworzy serwis użytkowników powiązany z {@link AppService}.
     *
     * @param appService centralny serwis aplikacji
     */
    public UserService(AppService appService) {
        this.appService = appService;
    }

    /** {@inheritDoc} */
    @Override
    public ServiceResponse handleMessage(String command, String message, User sessionUser) {
        return switch (command) {
            case "LOGIN" -> login(message, sessionUser);
            case "REGISTER" -> register(message, sessionUser);
            case "GET_USERS" -> getUsers(message, sessionUser);
            case "BLOCK_USER" -> blockUser(message, sessionUser);
            case "UNBLOCK_USER" -> unblockUser(message, sessionUser);
            case "LOGOUT" -> logout(message);
            default -> new ServiceResponse("ERROR|Nieznana komenda");
        };
    }

    private ServiceResponse logout(String message) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 1) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        return new ServiceResponse("LOGOUT_OK");
    }

    private ServiceResponse login(String message, User sessionUser) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 4 || !parts[1].equals("USER")) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        String login = parts[2].trim();
        String password = parts[3];
        if (login.isEmpty() || password.isEmpty()) {
            return new ServiceResponse("ERROR|Wypełnij wszystkie pola");
        }
        for (User u : appService.getUsers()) {
            if (login.equals(u.getLogin()) && password.equals(u.getPassword())) {
                if (u.isBlocked()) {
                    return new ServiceResponse("ERROR|Konto jest zablokowane");
                }
                return new ServiceResponse("LOGIN_OK|" + u.toStringSafe());
            }
        }
        return new ServiceResponse("ERROR|Logowanie nie powiodło się");
    }

    private ServiceResponse register(String message, User sessionUser) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 6 || !parts[1].equals("USER")) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        String login = parts[2].trim();
        String password = parts[3];
        String firstName = parts[4].trim();
        String lastName = parts[5].trim();

        if (login.isEmpty() || password.isEmpty() || firstName.isEmpty() || lastName.isEmpty()) {
            return new ServiceResponse("ERROR|Wypełnij wszystkie pola");
        }
        if (firstName.length() > 30 || lastName.length() > 30 || login.length() > 30 || password.length() > 30) {
            return new ServiceResponse("ERROR|Każde pole może mieć maksymalnie 30 znaków");
        }
        if (login.length() < 3) {
            return new ServiceResponse("ERROR|Login musi mieć min. 3 znaki");
        }
        if (password.length() < 8) {
            return new ServiceResponse("ERROR|Hasło musi mieć min. 8 znaków");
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
            return new ServiceResponse("ERROR|Hasło musi zawierać min. 1 wielką literę");
        }
        if (!hasDigit) {
            return new ServiceResponse("ERROR|Hasło musi zawierać min. 1 cyfrę");
        }
        for (User u : appService.getUsers()) {
            if (login.equalsIgnoreCase(u.getLogin())) {
                return new ServiceResponse("ERROR|Login zajęty");
            }
        }
        User user = new User(login, password, firstName, lastName, false, false);
        appService.getUsers().add(user);
        appService.save();
        return new ServiceResponse("REGISTER_OK|" + user.toStringSafe(), "EVENT|USERS_CHANGED");
    }

    private ServiceResponse getUsers(String message, User sessionUser) {
        if (!sessionUser.isAdmin()) {
            return new ServiceResponse("ERROR|Brak uprawnień");
        }
        String[] parts = message.split("\\|", -1);
        if (parts.length != 1) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        return new ServiceResponse(buildUsersResponse(sessionUser));
    }

    private String buildUsersResponse(User sessionUser) {
        String result = "USERS";
        List<User> users = appService.getUsers();
        for (User user : users) {
            if (user.getLogin().equals(sessionUser.getLogin())) {
                continue;
            }
            result += "|" + user.toStringSafe();
        }
        return result;
    }

    private ServiceResponse blockUser(String message, User sessionUser) {
        if (!sessionUser.isAdmin()) {
            return new ServiceResponse("ERROR|Brak uprawnień");
        }
        String[] parts = message.split("\\|", -1);
        if (parts.length != 3 || !parts[1].equals("USER")) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        String login = parts[2].trim();
        if (login.isEmpty()) {
            return new ServiceResponse("ERROR|Nieprawidłowy login");
        }
        for (User u : appService.getUsers()) {
            if (login.equals(u.getLogin())) {
                if (u.isBlocked()) {
                    return new ServiceResponse("ERROR|Użytkownik już zablokowany");
                }
                if (u.isAdmin()) {
                    return new ServiceResponse("ERROR|Brak uprawnień");
                }
                u.setBlocked(true);
                appService.save();
                return new ServiceResponse(buildUsersResponse(sessionUser), "EVENT|USER_BLOCKED|" + u.getLogin());
            }
        }
        return new ServiceResponse("ERROR|Nie znaleziono użytkownika");
    }

    private ServiceResponse unblockUser(String message, User sessionUser) {
        if (!sessionUser.isAdmin()) {
            return new ServiceResponse("ERROR|Brak uprawnień");
        }
        String[] parts = message.split("\\|", -1);
        if (parts.length != 3 || !parts[1].equals("USER")) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        String login = parts[2].trim();
        if (login.isEmpty()) {
            return new ServiceResponse("ERROR|Nieprawidłowy login");
        }
        for (User u : appService.getUsers()) {
            if (login.equals(u.getLogin())) {
                if (!u.isBlocked()) {
                    return new ServiceResponse("ERROR|Użytkownik nie jest zablokowany");
                }
                u.setBlocked(false);
                appService.save();
                return new ServiceResponse(buildUsersResponse(sessionUser), "EVENT|USERS_CHANGED");
            }
        }
        return new ServiceResponse("ERROR|Nie znaleziono użytkownika");
    }


}
