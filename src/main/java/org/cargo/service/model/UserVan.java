package org.cargo.service.model;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
@ToString
@Getter
public class UserVan extends Van {

    // Полный конструктор обращается к родителю
    @Builder//обьект собирается по шагам по названию полей
    public UserVan(String name, double price, String size) {
        super(name, price, size);
    }

    // обращается к полному конструктору этого же класса
    public UserVan(String name, double price) {
        this(name, price, "Малый фургон");
    }

    @Override
    public double calculateFinalPrice() {
        double total = getPrice() * getSizeMultiplier();
        for (LoaderService loader : getAppliedLoaders()) {
            total += loader.getTotalCost();
        }
        return applyDiscount(total);
    }
}


