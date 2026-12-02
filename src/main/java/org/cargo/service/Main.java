
package org.cargo.service;

import org.cargo.service.billing.VanLogistics;
import org.cargo.service.model.LoaderService;
import org.cargo.service.model.UserVan;
import org.cargo.service.model.Van;
import org.cargo.service.repository.VanRepository;
import org.cargo.service.service.impl.EmailNotification;

import java.time.LocalDate;

import org.cargo.service.exception.*;
import net.datafaker.Faker;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.cargo.service.exception.DuplicateVanException;
import org.cargo.service.exception.InvalidEmailException;

public class Main {


    // Оплата с обработкой всех проверяемых ошибок
    private static void pay(VanLogistics logistics, String email) {
        try {
            logistics.processPaymentByEmail(email);
        } catch (VanNotFoundException e) {
            System.out.println("Клиент не найден: " + e.getMessage());
        } catch (LoaderServiceExpiredException e) {
            System.out.println("Услуга просрочена: " + e.getMessage());
        } catch (InsufficientFundsException e) {
            System.out.println("Не хватает денег: " + e.getMessage());
        } finally {
            System.out.println("Обработка оплаты для " + email + " завершена\n");
        }
    }
    private static List<String> generateClients(VanLogistics logistics, int count) {
        Faker faker = new Faker();
        List<String> emails = new ArrayList<>();
        LocalDate validUntil = LocalDate.of(2030, 12, 31);
        String[] sizes = {"Малый фургон", "Средний фургон", "Большая фура"};
        String[] loaderNames = {"Грузчик-Стандарт", "Упаковка", "Разгрузка", "Сборка-мебели"};

        while (emails.size() < count) {
            String email = faker.internet().emailAddress();
            try {
                UserVan van = UserVan.builder()
                        .name(faker.vehicle().makeAndModel())
                        .price(faker.number().numberBetween(1000, 8000))
                        .size(faker.options().option(sizes))
                        .build();
                van.setClientBalance(faker.number().numberBetween(5000, 150000));
                van.setContact(faker.name().fullName(), "+7" + faker.number().digits(10));

                int loadersCount = faker.number().numberBetween(0, 4);
                for (int i = 0; i < loadersCount; i++) {
                    van.addLoader(new LoaderService(
                            faker.options().option(loaderNames),
                            faker.number().numberBetween(200, 800),
                            faker.number().numberBetween(1, 5),
                            validUntil));
                }

                logistics.registerSubscription(email, van);
                emails.add(email);
            } catch (DuplicateVanException | InvalidEmailException e) {
                System.out.println("Адрес пропущен: " + e.getMessage());
            }
        }
        return emails;
    }

    public static void main(String[] args) {
        VanRepository repository = new VanRepository("jdbc:h2:./data/cargo_db");
        repository.initDatabase();
        Optional<Van> found = repository.findByEmail("test@mail.ru");
        if (found.isPresent()) {
            Van v = found.get();
            System.out.println("Найден: " + v.getName() + ", баланс " + v.getClientBalance()
                    + ", услуг " + v.getAppliedLoaders().size()
                    + ", итог " + v.calculateFinalPrice());
        } else {
            System.out.println("Не найден");
        }
        System.out.println(repository.findByEmail("nobody@mail.ru").isPresent());
        System.out.println("Клиент сохранён");
        System.out.println("База данных создана");
        VanLogistics logistics = new VanLogistics(new EmailNotification());
        LocalDate validUntil = LocalDate.of(2030, 12, 31);

        // Заполняем "базу данных"
        List<String> emails = generateClients(logistics, 50);
        System.out.println("Создано клиентов: " + emails.size());



        System.out.println("--- Сценарий 1: успешная оплата ---");
        pay(logistics, emails.get(0));

        System.out.println("--- Сценарий 2: несуществующий email ---");
        pay(logistics, "fake@mail.com");

        System.out.println("--- Сценарий 3: отрицательная цена ---");
        try {
            Van broken = new UserVan("Тест", -500.0, "Малый фургон");
            System.out.println("Создан: " + broken.getName());   // сюда не дойдёт
        } catch (InvalidVanException e) {
            System.out.println("Ошибка создания: " + e.getMessage());
        } finally {
            System.out.println("Сценарий 3 завершён\n");
        }
        System.out.println("--- Сценарий 4: просроченная услуга ---");
        try {
            Van old = new UserVan("Старый заказ", 1000.0, "Малый фургон");
            old.addLoader(new LoaderService("Грузчик-Акция", 500.0, 1, LocalDate.of(2020, 1, 1)));
            old.setClientBalance(5000.0);
            logistics.registerSubscription("old@mail.ru", old);
        } catch (DuplicateVanException e) {
            System.out.println("Ошибка регистрации: " + e.getMessage());
        }
        pay(logistics, "old@mail.ru");

        System.out.println("--- Сценарий 5: не хватает денег ---");
        try {
            Van poor = new UserVan("Дорогой", 9000.0, "Большая фура");
            poor.setClientBalance(100.0);
            logistics.registerSubscription("poor@mail.ru", poor);
        } catch (DuplicateVanException e) {
            System.out.println("Ошибка регистрации: " + e.getMessage());
        }
        pay(logistics, "poor@mail.ru");

        System.out.println("--- Сценарий 6: повторная регистрация ---");
        try {
            String existing = emails.get(0);
            logistics.registerSubscription(existing, new UserVan("Копия", 1000.0, "Малый фургон"));
        } catch (DuplicateVanException e) {
            System.out.println("Дубликат: " + e.getMessage());
        }

        System.out.println("\n--- Сценарий 7: неверный email ---");
        try {
            logistics.registerSubscription("bademail.com", new UserVan("Тест", 1000.0, "Малый фургон"));
        } catch (InvalidEmailException | DuplicateVanException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("\n--- Сценарий 8: неверное название услуги ---");
        try {
            new LoaderService("Грузчик Стандарт", 500.0, 1, validUntil);
        } catch (InvalidLoaderServiceException e) {
            System.out.println("Ошибка услуги: " + e.getMessage());
        }
        System.out.println();
        System.out.println("VIP-клиентов (дороже 5000): " + logistics.findVipClients(5000).size());
        System.out.println("Общая стоимость всех подписок: " + logistics.calculateTotalRevenue());
        System.out.println("Малых фургонов: " + logistics.countBySize("Малый фургон"));
        System.out.println("Клиентов по размерам: " + logistics.groupBySize());
        VanLogistics.printGlobalStats();
    }
}
