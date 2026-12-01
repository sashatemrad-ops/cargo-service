package org.cargo.service.repository;
import org.cargo.service.model.CorporateVan;
import org.cargo.service.model.LoaderService;
import org.cargo.service.model.PromoCode;
import org.cargo.service.model.Van;
import java.sql.PreparedStatement;
import java.sql.Types;
import org.cargo.service.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class VanRepository {

    private final String url;

    public VanRepository(String url) {
        this.url = url;
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url);
    }

    public void initDatabase() {
        try (InputStream in = getClass().getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new DataAccessException("Файл schema.sql не найден в resources");
            }
            String script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection connection = getConnection();
                 Statement statement = connection.createStatement()) {
                for (String sql : script.split(";")) {
                    if (!sql.isBlank()) {
                        statement.execute(sql);
                    }
                }
            }
        } catch (IOException | SQLException e) {
            throw new DataAccessException("Ошибка инициализации базы данных", e);
        }
    }
    public void save(String email, Van van) {
        String vanSql = "INSERT INTO vans (email, owner_name, phone, van_type, van_name, van_size, "
                + "base_price, licenses_count, client_balance, promo_code, promo_discount) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String loaderSql = "INSERT INTO van_loaders (van_email, loader_name, price_per_hour, hours, expiration_date) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement vanStmt = connection.prepareStatement(vanSql);
                 PreparedStatement loaderStmt = connection.prepareStatement(loaderSql)) {

                vanStmt.setString(1, email);
                vanStmt.setString(2, van.getOwnerName());
                vanStmt.setString(3, van.getPhone());
                if (van instanceof CorporateVan corporate) {
                    vanStmt.setString(4, "CORPORATE");
                    vanStmt.setInt(8, corporate.getActiveLicensesCount());
                } else {
                    vanStmt.setString(4, "USER");
                    vanStmt.setNull(8, Types.INTEGER);
                }
                vanStmt.setString(5, van.getName());
                vanStmt.setString(6, van.getSize());
                vanStmt.setDouble(7, van.getPrice());
                vanStmt.setDouble(9, van.getClientBalance());

                PromoCode promo = van.getPromoCode();
                if (promo != null) {
                    vanStmt.setString(10, promo.getCode());
                    vanStmt.setDouble(11, promo.getDiscountPercent());
                } else {
                    vanStmt.setNull(10, Types.VARCHAR);
                    vanStmt.setNull(11, Types.DOUBLE);
                }
                vanStmt.executeUpdate();

                for (LoaderService loader : van.getAppliedLoaders()) {
                    loaderStmt.setString(1, email);
                    loaderStmt.setString(2, loader.getName());
                    loaderStmt.setDouble(3, loader.getPricePerHour());
                    loaderStmt.setInt(4, loader.getHours());
                    loaderStmt.setDate(5, java.sql.Date.valueOf(loader.getExpirationDate()));
                    loaderStmt.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка сохранения клиента " + email, e);
        }
    }
}
