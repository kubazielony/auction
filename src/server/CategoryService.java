package server;

import java.util.List;

import model.Category;
import model.User;

public class CategoryService {
    private final AppService appService;

    public CategoryService(AppService appService) {
        this.appService = appService;
    }

    public String handleMessage(String command, String message, User sessionUser) {
        return switch (command) {
            case "GET_CATEGORIES" -> getCategories(sessionUser);
            case "ADD_CATEGORY" -> addCategory(message, sessionUser);
            case "DELETE_CATEGORY" -> deleteCategory(message, sessionUser);
            default -> "ERROR|Nieznana komenda";
        };
    }

    public synchronized String getCategories(User sessionUser) {
        String result = "CATEGORIES";
        List<Category> categories = appService.categories;
        for (Category category : categories) {
            result += "|" + category.toString();
        }
        return result;
    }

    public synchronized String deleteCategory(String message, User sessionUser) {
        if (!sessionUser.isAdmin()) {
            return "ERROR|Brak uprawnień";
        }
        Category category = new Category().toObject(message);
        for (Category c : appService.categories){
            if (c.getName().equals(category.getName())){
                appService.categories.remove(c);
                appService.save();
                return getCategories(sessionUser);
            }
        }
        return "ERROR|Nie znaleziono kategorii do usunięcia";
    }

    public synchronized String addCategory(String message, User sessionUser) {
        if (!sessionUser.isAdmin()) {
            return "ERROR|Brak uprawnień";
        }
        Category category = new Category().toObject(message);
        for (Category c : appService.categories){
            if (c.getName().equals(category.getName())){
                return "ERROR|Kategoria o tej nazwie już istnieje";
            }
        }
        appService.categories.add(category);
        appService.save();
        return getCategories(sessionUser);
    }
}
