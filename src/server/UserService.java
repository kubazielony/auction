package server;

import java.util.List;

import model.User;

public class UserService {
    private final AppService appService;

    public UserService(AppService appService) {
        this.appService = appService;
    }

    public String handleMessage(String command, String message, User sessionUser) {
        return switch (command) {
            case "LOGIN" -> login(message, sessionUser);
            case "REGISTER" -> register(message, sessionUser);
            case "GET_USERS" -> getUsers(sessionUser);
            case "BLOCK_USER" -> blockUser(message, sessionUser);
            case "UNBLOCK_USER" -> unblockUser(message, sessionUser);
            case "LOGOUT" -> "LOGOUT_OK";
            default -> "ERROR|Nieznana komenda";
        };
    }

    private synchronized String login(String message, User sessionUser) {
        User user = new User().toObject(message);
        if (user.getLogin().isEmpty() || user.getPassword().isEmpty()) {
            return "ERROR|Wypełnij pola";
        }
        for (User u : appService.users){
            if (user.getLogin().equals(u.getLogin()) && user.getPassword().equals(u.getPassword())){
                if (u.isBlocked()) {
                    return "ERROR|Konto jest zablokowane";
                }
                return "LOGIN_OK|" + u.toString();
            }
        }
        return "ERROR|Logowanie nie powiodło się";
    }

    private synchronized String register(String message, User sessionUser) {
        User user = new User().toObject(message);
        if (user.getLogin().isEmpty() || user.getPassword().isEmpty() || user.getFirstName().isEmpty() || user.getLastName().isEmpty()) {
            return "ERROR|Wypełnij pola";
        }
        for (User u : appService.users){
            if (user.getLogin().equals(u.getLogin())){
                return "ERROR|Login zajęty";
            }
        }
        appService.users.add(user);
        appService.save();
        return "REGISTER_OK|" + user.toString();
    }

    public synchronized String getUsers(User sessionUser) {
        if (!sessionUser.isAdmin()) {
            return "ERROR|Brak uprawnień";
        }
        String result = "USERS";
        List<User> users = appService.users;
        for (User user : users) {
            if (user.getLogin().equals(sessionUser.getLogin())){
                continue;
            }
            result += "|" + user.toStringSafe();
        }
        return result;
    }

    public synchronized String blockUser(String message, User sessionUser){
        if (!sessionUser.isAdmin()) {
            return "ERROR|Brak uprawnień";
        }
        User user = new User().toObject(message);
        for (User u : appService.users){
            if (user.getLogin().equals(u.getLogin())){
                if (u.isBlocked()){
                    return "ERROR|Użytkownik już zablokowany";
                }
                if (u.isAdmin()){
                    return "ERROR|Brak uprawnień";
                }
                u.setBlocked(true);
                appService.save();
                Connection.broadcast("EVENT|USER_BLOCKED|" + u.getLogin());
                return getUsers(sessionUser);
            }
        }
        return "ERROR|Nieznaleziony użytkownik"  ; 
    }

    public synchronized String unblockUser(String message, User sessionUser){
        if (!sessionUser.isAdmin()) {
            return "ERROR|Brak uprawnień";
        }
        User user = new User().toObject(message);
        for (User u : appService.users){
            if (user.getLogin().equals(u.getLogin())){
                if (!u.isBlocked()){
                    return "ERROR|Użytkownik nie jest zablokowany";
                }
                u.setBlocked(false);
                appService.save();
                return getUsers(sessionUser);
            }
        }
        return "ERROR|Nieznaleziony użytkownik"  ; 
    }


}
