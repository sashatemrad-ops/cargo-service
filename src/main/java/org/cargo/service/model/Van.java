package org.cargo.service.model;
import lombok.Getter;
import lombok.ToString;
import org.cargo.service.exception.InvalidVanException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import lombok.Setter;
@Setter

@Getter
@ToString
public abstract class Van {
    private String email;
    private boolean paid = false;
    private final String name;
    private double price;
    private final String size;
    private static final double SMALL_COEFFICIENT = 1.0;
    private static final double MEDIUM_COEFFICIENT = 1.35;
    private static final double LARGE_COEFFICIENT = 1.8;
    private double clientBalance = 0;
    private PromoCode promoCode;
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?\\d{10,15}$");
    private String ownerName;
    private String phone;

    public void applyPromo(PromoCode promo) {
        if (promo == null || promo.getDiscountPercent() < 0 || promo.getDiscountPercent() > 100) {
            throw new InvalidVanException("Неверный промокод");
        }
        this.promoCode = promo;
    }
    public void setContact(String ownerName, String phone) {
        if (ownerName == null || ownerName.isBlank()) {
            throw new InvalidVanException("Имя владельца не может быть пустым");
        }
        if (phone == null || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new InvalidVanException("Некорректный телефон: " + phone);
        }
        this.ownerName = ownerName;
        this.phone = phone;
    }

    protected double applyDiscount(double total) {
        if (promoCode == null) {
            return total;
        }
        return total * (1 - promoCode.getDiscountPercent() / 100);
    }



    public Van(String name, double price, String size) {
        if (name == null || name.isBlank()) {
            throw new InvalidVanException("Название фургона не может быть пустым");
        }
        if (price <= 0) {
            throw new InvalidVanException("Цена должна быть больше 0, получено: " + price);
        }
        if (size == null || (!size.equals("Малый фургон")
                && !size.equals("Средний фургон") && !size.equals("Большая фура"))) {
            throw new InvalidVanException("Неизвестный размер: '" + size + "'");
        }
        this.name = name;
        this.price = price;
        this.size = size;
    }

    public void setClientBalance(double clientBalance) {
        if (clientBalance < 0) {
            throw new InvalidVanException("Баланс клиента не может быть отрицательным");
        }
        this.clientBalance = clientBalance;
    }

    public void withdraw(double amount) {
        this.clientBalance -= amount;
    }




    protected double getSizeMultiplier() {
        return switch (this.size) {
            case "Малый фургон" -> SMALL_COEFFICIENT;
            case "Средний фургон" -> MEDIUM_COEFFICIENT;
            case "Большая фура" -> LARGE_COEFFICIENT;
            default -> throw new InvalidVanException("Неизвестный размер: '" + size + "'");
        };
    }

    public abstract double calculateFinalPrice();

    private final List<LoaderService> appliedLoaders = new ArrayList<>();

    public void addLoader(LoaderService loader) {
        if (loader == null) {
            throw new IllegalArgumentException("Услуга грузчика не может быть null");
        }
        appliedLoaders.add(loader);
    }

}


