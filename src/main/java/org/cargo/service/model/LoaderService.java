
package org.cargo.service.model;
import lombok.Getter;
import lombok.ToString;
import java.time.LocalDate;
import java.util.regex.Pattern;
import org.cargo.service.exception.InvalidLoaderServiceException;


@Getter
@ToString
public class LoaderService {
    private final String name;
    private double pricePerHour;
    private final int hours;
    private final LocalDate expirationDate;
    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-zА-Яа-яЁё0-9_-]+$");

    public LoaderService(String name, double pricePerHour, int hours, LocalDate expirationDate) {
        if (name == null || name.isEmpty()) {
            throw new InvalidLoaderServiceException("Название услуги не может быть пустым");
        }
        if (!NAME_PATTERN.matcher(name).matches()) {
            throw new InvalidLoaderServiceException("Название содержит недопустимые символы (например, пробелы): " + name);
        }
        if (hours < 1) {
            throw new InvalidLoaderServiceException("Количество часов должно быть не меньше 1");
        }
        if (expirationDate == null) {
            throw new InvalidLoaderServiceException("Не указан срок действия услуги");
        }
        setPricePerHour(pricePerHour);
        this.name = name;
        this.hours = hours;
        this.expirationDate = expirationDate;
    }


    public double getTotalCost() {
        return pricePerHour * hours;           // цена за час × часы
    }

    public boolean isExpired(LocalDate today) {
        return today.isAfter(expirationDate);  // срок вышел?
    }



    public void setPricePerHour(double pricePerHour) {
        if (pricePerHour <= 0) {
            throw new InvalidLoaderServiceException("Цена за час должна быть больше 0");
        }
        this.pricePerHour = pricePerHour;
    }



}
