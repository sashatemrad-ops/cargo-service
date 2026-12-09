package org.cargo.service.billing;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.cargo.service.exception.DuplicateVanException;
import org.cargo.service.exception.InsufficientFundsException;
import org.cargo.service.exception.InvalidEmailException;
import org.cargo.service.exception.LoaderServiceExpiredException;
import org.cargo.service.exception.VanNotFoundException;
import org.cargo.service.model.LoaderService;
import org.cargo.service.model.Van;
import org.cargo.service.repository.VanRepository;
import org.cargo.service.service.NotificationService;

public class VanLogistics {

    // СТАТИЧЕСКАЯ ЧАСТЬ (Глобальный учет для всех менеджеров)
    private static int totalOrdersCount = 0;
    private static double totalRevenue = 0.0;

    private final Set<String> paidEmails = new HashSet<>();

    // Статический метод для вывода итогов в конце
    public static void printGlobalStats() {
        System.out.println("=== Глобальная статистика системы ===");
        System.out.println("Всего выполнено заказов: " + totalOrdersCount);
        System.out.println("Общая выручка: " + totalRevenue + " руб.");
        System.out.println("=====================================");
    }

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");

    private final NotificationService notificationService;
    private final VanRepository repository;

    // Конструктор, принимающий сервисы извне
    public VanLogistics(NotificationService notificationService, VanRepository repository) {
        this.notificationService = notificationService;
        this.repository = repository;
    }

    public List<Van> findVipClients(double minPrice) {
        return repository.findAll().stream()
                .filter(van -> van.calculateFinalPrice() > minPrice)
                .toList();
    }

    public double calculateTotalRevenue() {
        return repository.findAll().stream()
                .mapToDouble(Van::calculateFinalPrice)
                .sum();
    }

    public long countBySize(String size) {
        return repository.findAll().stream()
                .filter(van -> van.getSize().equals(size))
                .count();
    }

    public Map<String, Long> groupBySize() {
        return repository.findAll().stream()
                .collect(Collectors.groupingBy(Van::getSize, Collectors.counting()));
    }
    public List<Van> getAllVans() {
        List<Van> list = repository.findAll();
        for (Van van : list) {
            if (van.getEmail() != null && paidEmails.contains(van.getEmail().toLowerCase())) {
                van.setPaid(true);
            }
        }
        return list;
    }

    public int getTotalClientsCount() {
        return repository.findAll().size();
    }

    // Регистрация клиента: проверки, затем сохранение в базу
    public void registerSubscription(String email, Van van) throws DuplicateVanException {
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidEmailException("Некорректный Email: " + email);
        }
        if (van == null) {
            throw new IllegalArgumentException("Фургон не может быть null");
        }
        if (repository.existsByEmail(email)) { // есть ли уже клиент с таким email в базе
            throw new DuplicateVanException("Клиент с email " + email + " уже зарегистрирован!");
        }
        repository.save(email, van); // записываем клиента и его услуги в базу
    }

    // Оформление заказа и проведение оплаты
    public double processPaymentByEmail(String email)
            throws VanNotFoundException, LoaderServiceExpiredException, InsufficientFundsException {
        Van van = repository.findByEmail(email)
                .orElseThrow(() -> new VanNotFoundException(
                        "Пользователь с email " + email + " не зарегистрирован в CargoVan!"));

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
        repository.updateBalance(email, van.getClientBalance()); // новый баланс записываем в базу
        totalOrdersCount++;
        totalRevenue += finalPrice;
        String message = "Оформлен заказ на фургон: " + van.getName() + ". К оплате: " + finalPrice;
        notificationService.sendNotification(message, email);
        paidEmails.add(email.toLowerCase());
        return finalPrice;
    }
}
