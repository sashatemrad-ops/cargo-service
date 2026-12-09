package org.cargo.service.repository;
import org.cargo.service.model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import org.cargo.service.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class VanRepository {

    private final String url;

    public VanRepository(String url) {
        this.url = url;
    }// з адр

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
    public Optional<Van> findByEmail(String email) {
        String vanSql = "SELECT * FROM vans WHERE email = ?";
        try (Connection connection = getConnection();
             PreparedStatement vanStmt = connection.prepareStatement(vanSql)) {
            vanStmt.setString(1, email);
            try (ResultSet rs = vanStmt.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(readVan(connection, email, rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка чтения клиента " + email, e);
        }
    }
    public boolean existsByEmail(String email) {
        String sql = "SELECT 1 FROM vans WHERE email = ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка проверки клиента " + email, e);
        }
    }

    public void updateBalance(String email, double newBalance) {
        String sql = "UPDATE vans SET client_balance = ? WHERE email = ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDouble(1, newBalance);
            statement.setString(2, email);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка обновления баланса " + email, e);
        }
    }
    public List<Van> findAll() {
        String sql = "SELECT * FROM vans";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Van> result = new ArrayList<>();
            while (rs.next()) {
                result.add(readVan(connection, rs.getString("email"), rs));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка чтения списка клиентов", e);
        }
    }

    private Van readVan(Connection connection, String email, ResultSet rs) throws SQLException {
        String name = rs.getString("van_name");
        double price = rs.getDouble("base_price");
        String size = rs.getString("van_size");

        Van van;
        if ("CORPORATE".equals(rs.getString("van_type"))) {
            van = new CorporateVan(name, price, size, rs.getInt("licenses_count"));
        } else {
            van = new UserVan(name, price, size);
        }
        van.setEmail(email);
        van.setContact(rs.getString("owner_name"), rs.getString("phone"));
        van.setClientBalance(rs.getDouble("client_balance"));

        String promoCode = rs.getString("promo_code");
        if (promoCode != null) {
            van.applyPromo(new PromoCode(promoCode, rs.getDouble("promo_discount")));
        }

        String loaderSql = "SELECT * FROM van_loaders WHERE van_email = ?";
        try (PreparedStatement loaderStmt = connection.prepareStatement(loaderSql)) {
            loaderStmt.setString(1, email);
            try (ResultSet loaderRs = loaderStmt.executeQuery()) {
                while (loaderRs.next()) {
                    van.addLoader(new LoaderService(
                            loaderRs.getString("loader_name"),
                            loaderRs.getDouble("price_per_hour"),
                            loaderRs.getInt("hours"),
                            loaderRs.getDate("expiration_date").toLocalDate()));
                }
            }
        }
        return van;
    }
}
