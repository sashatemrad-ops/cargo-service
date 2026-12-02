package org.cargo.service.model;
import lombok.Getter;
import lombok.ToString;
import java.sql.ResultSet;
import java.util.Optional;
import org.cargo.service.model.UserVan;
import org.cargo.service.exception.InvalidVanException;
@ToString
@Getter
public class CorporateVan extends Van {
    private final int activeLicensesCount;

    // 1. Полный конструктор (передали 4 параметра)
    public CorporateVan(String name, double price, String size, int activeLicensesCount) {
        super(name, price, size); // Передаем три параметра родителю

        if (activeLicensesCount < 1) {
            throw new InvalidVanException("Количество машин должно быть не меньше 1");
        }
        this.activeLicensesCount = activeLicensesCount;
    }

    // 2. Укороченный конструктор (размер не передали, передали 3 параметра)
    public CorporateVan(String name, double price, int activeLicensesCount) {
        this(name, price,"Малый фургон", activeLicensesCount); // Передаем два параметра родителю. Он сам подставит Малый
    }

    @Override
    public double calculateFinalPrice() {
        double total = getPrice() * getSizeMultiplier() * activeLicensesCount;
        for (LoaderService loader : getAppliedLoaders()) {
            total += loader.getTotalCost();
        }
        return applyDiscount(total);
    }
}