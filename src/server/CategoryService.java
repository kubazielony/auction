package server;

import java.util.List;

import model.Auction;
import model.Category;
import model.User;

/**
 * Serwis zarządzający kategoriami aukcji (pobieranie listy, dodawanie oraz usuwanie
 * przez administratora z ochroną kategorii zawierających aktywne aukcje).
 */
public class CategoryService implements Service {
    private final AppService appService;

    /**
     * Tworzy serwis kategorii powiązany z {@link AppService}.
     *
     * @param appService centralny serwis aplikacji
     */
    public CategoryService(AppService appService) {
        this.appService = appService;
    }

    /** {@inheritDoc} */
    @Override
    public ServiceResponse handleMessage(String command, String message, User sessionUser) {
        return switch (command) {
            case "GET_CATEGORIES" -> getCategories(message, sessionUser);
            case "ADD_CATEGORY" -> addCategory(message, sessionUser);
            case "DELETE_CATEGORY" -> deleteCategory(message, sessionUser);
            default -> new ServiceResponse("ERROR|Nieznana komenda");
        };
    }

    private ServiceResponse getCategories(String message, User sessionUser) {
        String[] parts = message.split("\\|", -1);
        if (parts.length != 1) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        return new ServiceResponse(buildCategoriesResponse());
    }

    private String buildCategoriesResponse() {
        String result = "CATEGORIES";
        List<Category> categories = appService.getCategories();
        for (Category category : categories) {
            result += "|" + category.toString();
        }
        return result;
    }

    private ServiceResponse deleteCategory(String message, User sessionUser) {
        if (!sessionUser.isAdmin()) {
            return new ServiceResponse("ERROR|Brak uprawnień");
        }
        String[] parts = message.split("\\|", -1);
        if (parts.length != 3 || !parts[1].equals("CATEGORY")) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        String name = parts[2].trim();
        if (name.isEmpty()) {
            return new ServiceResponse("ERROR|Nieprawidłowa nazwa kategorii");
        }
        for (Category c : appService.getCategories()) {
            if (c.getName().equals(name)) {
                for (Auction a : appService.getAuctions()) {
                    if (a.isActive() && name.equals(a.getCategory())) {
                        return new ServiceResponse("ERROR|Nie można usunąć kategorii z aktywnymi aukcjami");
                    }
                }
                appService.getCategories().remove(c);
                appService.save();
                return new ServiceResponse(buildCategoriesResponse(), "EVENT|CATEGORIES_CHANGED");
            }
        }
        return new ServiceResponse("ERROR|Nie znaleziono kategorii do usunięcia");
    }

    private ServiceResponse addCategory(String message, User sessionUser) {
        if (!sessionUser.isAdmin()) {
            return new ServiceResponse("ERROR|Brak uprawnień");
        }
        String[] parts = message.split("\\|", -1);
        if (parts.length != 3 || !parts[1].equals("CATEGORY")) {
            return new ServiceResponse("ERROR|Nieprawidłowy format komunikatu");
        }
        String name = parts[2].trim();
        if (name.isEmpty()) {
            return new ServiceResponse("ERROR|Podaj nazwę kategorii");
        }
        if (name.length() > 30) {
            return new ServiceResponse("ERROR|Nazwa kategorii może mieć maksymalnie 30 znaków");
        }
        for (Category c : appService.getCategories()) {
            if (c.getName().equalsIgnoreCase(name)) {
                return new ServiceResponse("ERROR|Kategoria o tej nazwie już istnieje");
            }
        }
        appService.getCategories().add(new Category(name));
        appService.save();
        return new ServiceResponse(buildCategoriesResponse(), "EVENT|CATEGORIES_CHANGED");
    }
}
