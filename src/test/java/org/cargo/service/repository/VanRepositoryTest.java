package org.cargo.service.repository;

import org.cargo.service.exception.DataAccessException;
import org.cargo.service.model.LoaderService;
import org.cargo.service.model.PromoCode;
import org.cargo.service.model.UserVan;
import org.cargo.service.model.Van;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VanRepositoryTest {

    private VanRepository repository;

    @BeforeEach
    void setUp() {
        repository = new VanRepository("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        repository.initDatabase();
    }

    private UserVan createVan() {
        UserVan van = new UserVan("Газель", 1000.0, "Малый фургон");
        van.setClientBalance(5000.0);
        van.setContact("Иван Иванов", "+79991234567");
        return van;
    }

    @Test
    void savesAndLoadsVanWithLoadersAndPromo() {
        UserVan van = createVan();
        van.addLoader(new LoaderService("Упаковка", 300.0, 2, LocalDate.of(2030, 12, 31)));
        van.addLoader(new LoaderService("Разгрузка", 200.0, 1, LocalDate.of(2030, 12, 31)));
        van.applyPromo(new PromoCode("SALE10", 10));

        repository.save("a@mail.ru", van);
        Van loaded = repository.findByEmail("a@mail.ru").orElseThrow();

        assertEquals(van.calculateFinalPrice(), loaded.calculateFinalPrice(), 0.001);
        assertEquals(2, loaded.getAppliedLoaders().size());
        assertEquals("Иван Иванов", loaded.getOwnerName());
        assertEquals(5000.0, loaded.getClientBalance(), 0.001);
        assertEquals("SALE10", loaded.getPromoCode().getCode());
    }

    @Test
    void findByEmailReturnsEmptyForUnknownClient() {
        assertTrue(repository.findByEmail("nobody@mail.ru").isEmpty());
    }

    @Test
    void existsByEmailReflectsSavedClients() {
        repository.save("a@mail.ru", createVan());

        assertTrue(repository.existsByEmail("a@mail.ru"));
        assertFalse(repository.existsByEmail("b@mail.ru"));
    }

    @Test
    void updateBalanceChangesStoredBalance() {
        repository.save("a@mail.ru", createVan());

        repository.updateBalance("a@mail.ru", 1234.0);

        assertEquals(1234.0, repository.findByEmail("a@mail.ru").orElseThrow().getClientBalance(), 0.001);
    }

    @Test
    void savingSameEmailTwiceThrowsDataAccessException() {
        repository.save("a@mail.ru", createVan());

        assertThrows(DataAccessException.class, () -> repository.save("a@mail.ru", createVan()));
    }

    @Test
    void findAllReturnsAllSavedClients() {
        repository.save("a@mail.ru", createVan());
        repository.save("b@mail.ru", createVan());

        assertEquals(2, repository.findAll().size());
    }
}
