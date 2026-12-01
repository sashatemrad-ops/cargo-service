package org.cargo.service.billing;
import java.util.List;
import java.util.regex.Pattern;
import org.cargo.service.exception.InvalidEmailException;
import org.cargo.service.model.Van;
import org.cargo.service.service.NotificationService;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.cargo.service.exception.DuplicateVanException;
import org.cargo.service.exception.LoaderServiceExpiredException;
import org.cargo.service.exception.VanNotFoundException;
import org.cargo.service.model.LoaderService;
import org.cargo.service.exception.InsufficientFundsException;



public class VanLogistics {

    // СТАТИЧЕСКАЯ ЧАСТЬ (Глобальный учет для всех менеджеров)
    private static int totalOrdersCount = 0;
    private static double totalRevenue = 0.0;

    // Статический метод для вывода итогов в конце
    public static void printGlobalStats() {
        System.out.println("=== Глобальная статистика системы ===");
        System.out.println("Всего выполнено заказов: " + totalOrdersCount);
        System.out.println("Общая выручка: " + totalRevenue + " руб.");
        System.out.println("=====================================");
    }





    private final NotificationService notificationService;
    private final Map<String, Van> database = new HashMap<>();
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");
    // Конструктор, принимающий сервис извне
    public VanLogistics(NotificationService notificationService) {
        this.notificationService = notificationService;
    }
    public List<Van> findVipClients(double minPrice) {
        return database.values().stream()
                .filter(van -> van.calculateFinalPrice() > minPrice)
                .toList();
    }

    public double calculateTotalRevenue() {
        return database.values().stream()
                .mapToDouble(Van::calculateFinalPrice)
                .sum();
    }

    public long countBySize(String size) {
        return database.values().stream()
                .filter(van -> van.getSize().equals(size))
                .count();
    }

    public Map<String, Long> groupBySize() {
        Collectors Col2lectors;
        return database.values().stream()
                .collect(Collectors.groupingBy(Van::getSize, Collectors.counting()));
    }
    // Метод оформления заказа и проведения оплаты
    public void registerSubscription(String email, Van van) throws DuplicateVanException {
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidEmailException("Некорректный Email: " + email);
        }
        if (van == null) {
            throw new IllegalArgumentException("Фургон не может быть null");
        }
        if (database.containsKey(email)) {//проверяет, есть ли уже такой ключ. Нужно, чтобы второй клиент с тем же email не затёр первого.
            throw new DuplicateVanException("Клиент с email " + email + " уже зарегистрирован!");
        }
        database.put(email, van);//сохраняем фургон под этим email
    }

    public void processPaymentByEmail(String email)
            throws VanNotFoundException, LoaderServiceExpiredException, InsufficientFundsException {
        Van van = database.get(email);//достаёт фургон по ключу. Если ключа нет, вернёт null
        if (van == null) {
            throw new VanNotFoundException("Пользователь с email " + email + " не зарегистрирован в CargoVan!");
        }
        LocalDate today = LocalDate.now();
        for (LoaderService loader : van.getAppliedLoaders()) {
            if (loader.isExpired(today)) {
                throw new LoaderServiceExpiredException(
                        "Срок услуги '" + loader.getName() + "' истёк " + loader.getExpirationDate());
            }
        }
        double finalPrice = van.calculateFinalPrice();
        if (van.getClientBalance() < finalPrice) {
            throw new InsufficientFundsException(
                    "Недостаточно средств: нужно " + finalPrice + ", на балансе " + van.getClientBalance());
        }
        van.withdraw(finalPrice);
        totalOrdersCount++;
        totalRevenue += finalPrice;
        String message = "Оформлен заказ на фургон: " + van.getName() + ". К оплате: " + finalPrice;
        notificationService.sendNotification(message, email);
    }
}
