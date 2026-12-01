package org.cargo.service.billing;

import org.cargo.service.exception.DuplicateVanException;
import org.cargo.service.exception.VanNotFoundException;
import org.cargo.service.model.UserVan;
import org.cargo.service.model.Van;
import org.cargo.service.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VanLogisticsTest {

    private VanLogistics logistics;

    private Van makeVan(double price, String size) {
        return UserVan.builder().name("Тест").price(price).size(size).build();
    }

    @BeforeEach
    void setUp() {
        NotificationService silent = (message, email) -> { };
        logistics = new VanLogistics(silent);
    }

    @Test
    void throwsWhenPayingForUnknownEmail() {
        // Arrange: база пустая
        // Act + Assert
        assertThrows(VanNotFoundException.class,
                () -> logistics.processPaymentByEmail("fake@mail.com"));
    }

    @Test
    void findVipClientsReturnsOnlyExpensive() throws Exception {
        // Arrange
        logistics.registerSubscription("a@mail.ru", makeVan(1000, "Малый фургон"));
        logistics.registerSubscription("b@mail.ru", makeVan(3000, "Малый фургон"));
        logistics.registerSubscription("c@mail.ru", makeVan(5000, "Малый фургон"));

        // Act
        List<Van> vip = logistics.findVipClients(2000);

        // Assert
        assertEquals(2, vip.size());
    }

    @Test
    void calculateTotalRevenueSumsAllPrices() throws Exception {
        // Arrange
        logistics.registerSubscription("a@mail.ru", makeVan(1000, "Малый фургон"));
        logistics.registerSubscription("b@mail.ru", makeVan(2000, "Малый фургон"));
        logistics.registerSubscription("c@mail.ru", makeVan(3000, "Малый фургон"));

        // Act
        double total = logistics.calculateTotalRevenue();

        // Assert
        assertEquals(6000.0, total, 0.001);
    }

    @Test
    void countBySizeCountsOnlyGivenSize() throws Exception {
        // Arrange
        logistics.registerSubscription("a@mail.ru", makeVan(1000, "Малый фургон"));
        logistics.registerSubscription("b@mail.ru", makeVan(1000, "Малый фургон"));
        logistics.registerSubscription("c@mail.ru", makeVan(1000, "Средний фургон"));

        // Act
        long count = logistics.countBySize("Малый фургон");

        // Assert
        assertEquals(2, count);
    }

    @Test
    void throwsOnDuplicateEmail() throws Exception {
        // Arrange
        logistics.registerSubscription("a@mail.ru", makeVan(1000, "Малый фургон"));

        // Act + Assert
        assertThrows(DuplicateVanException.class,
                () -> logistics.registerSubscription("a@mail.ru", makeVan(2000, "Малый фургон")));
    }
}
