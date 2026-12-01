package org.cargo.service.model;

import org.cargo.service.exception.InvalidVanException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VanTest {

    @Test
    void calculatesPriceWithLoadersAndPromo() {
        // Arrange
        LocalDate validUntil = LocalDate.of(2030, 12, 31);
        UserVan van = UserVan.builder()
                .name("Газель")
                .price(2000)
                .size("Малый фургон")
                .build();
        van.addLoader(new LoaderService("Грузчик", 500, 2, validUntil));
        van.addLoader(new LoaderService("Упаковка", 300, 1, validUntil));
        van.applyPromo(new PromoCode("SALE10", 10));

        // Act
        double price = van.calculateFinalPrice();

        // Assert: (2000 + 500*2 + 300*1) = 3300, минус 10% = 2970
        assertEquals(2970.0, price, 0.001);
    }

    @Test
    void throwsOnNegativePrice() {
        // Arrange + Act + Assert
        assertThrows(InvalidVanException.class, () ->
                UserVan.builder()
                        .name("Газель")
                        .price(-500)
                        .size("Малый фургон")
                        .build());
    }
}
