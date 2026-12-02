package org.cargo.service.billing;

import org.cargo.service.exception.DuplicateVanException;
import org.cargo.service.exception.InvalidEmailException;
import org.cargo.service.exception.VanNotFoundException;
import org.cargo.service.model.UserVan;
import org.cargo.service.model.Van;
import org.cargo.service.repository.VanRepository;
import org.cargo.service.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VanLogisticsTest {

    private VanLogistics logistics;
    private VanRepository repository;

    @BeforeEach
    void setUp() {
        repository = new VanRepository("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        repository.initDatabase();
        NotificationService silent = (message, email) -> { };
        logistics = new VanLogistics(silent, repository);
    }

    private Van createVan(String name, double price, String size) {
        UserVan van = new UserVan(name, price, size);
        van.setClientBalance(5000.0);
        van.setContact("Иван Иванов", "+79991234567");
        return van;
    }

    @Test
    void paymentForUnknownEmailThrows() {
        assertThrows(VanNotFoundException.class, () -> logistics.processPaymentByEmail("nobody@mail.ru"));
    }

    @Test
    void findVipClientsReturnsOnlyExpensive() throws Exception {
        logistics.registerSubscription("cheap@mail.ru", createVan("Дешёвый", 1000.0, "Малый фургон"));
        logistics.registerSubscription("rich@mail.ru", createVan("Дорогой", 9000.0, "Большая фура"));

        assertEquals(1, logistics.findVipClients(5000).size());
    }

    @Test
    void calculateTotalRevenueSumsAllClients() throws Exception {
        logistics.registerSubscription("a@mail.ru", createVan("Первый", 1000.0, "Малый фургон"));
        logistics.registerSubscription("b@mail.ru", createVan("Второй", 2000.0, "Малый фургон"));

        assertEquals(3000.0, logistics.calculateTotalRevenue(), 0.001);
    }

    @Test
    void countBySizeCountsMatchingClients() throws Exception {
        logistics.registerSubscription("a@mail.ru", createVan("Первый", 1000.0, "Малый фургон"));
        logistics.registerSubscription("b@mail.ru", createVan("Второй", 1000.0, "Малый фургон"));
        logistics.registerSubscription("c@mail.ru", createVan("Третий", 1000.0, "Большая фура"));

        assertEquals(2, logistics.countBySize("Малый фургон"));
    }

    @Test
    void duplicateRegistrationThrows() throws Exception {
        logistics.registerSubscription("a@mail.ru", createVan("Первый", 1000.0, "Малый фургон"));

        assertThrows(DuplicateVanException.class,
                () -> logistics.registerSubscription("a@mail.ru", createVan("Копия", 1000.0, "Малый фургон")));
    }

    @Test
    void invalidEmailThrows() {
        assertThrows(InvalidEmailException.class,
                () -> logistics.registerSubscription("bademail.com", createVan("Тест", 1000.0, "Малый фургон")));
    }

    @Test
    void paymentWithdrawsMoneyAndSavesBalance() throws Exception {
        logistics.registerSubscription("a@mail.ru", createVan("Первый", 1000.0, "Малый фургон"));

        logistics.processPaymentByEmail("a@mail.ru");

        assertEquals(4000.0, repository.findByEmail("a@mail.ru").orElseThrow().getClientBalance(), 0.001);
    }
}
