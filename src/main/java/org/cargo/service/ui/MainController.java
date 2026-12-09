package org.cargo.service.ui;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.TableCell;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.cargo.service.billing.VanLogistics;
import org.cargo.service.exception.DataAccessException;
import org.cargo.service.exception.DuplicateVanException;
import org.cargo.service.exception.InsufficientFundsException;
import org.cargo.service.exception.InvalidEmailException;
import org.cargo.service.exception.InvalidLoaderServiceException;
import org.cargo.service.exception.InvalidVanException;
import org.cargo.service.exception.LoaderServiceExpiredException;
import org.cargo.service.exception.VanNotFoundException;
import org.cargo.service.model.CorporateVan;
import org.cargo.service.model.LoaderService;
import org.cargo.service.model.UserVan;
import org.cargo.service.model.Van;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public class MainController {

    @FXML private TableView<Van> vansTable;
    @FXML private TableColumn<Van, String> emailCol;
    @FXML private TableColumn<Van, String> phoneCol;
    @FXML private TableColumn<Van, String> ownerCol;
    @FXML private TableColumn<Van, String> typeCol;
    @FXML private TableColumn<Van, String> sizeCol;
    @FXML private TableColumn<Van, Double> priceCol;
    @FXML private TableColumn<Van, String> loadersCol;

    @FXML private TextField payEmailField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField ownerField;
    @FXML private TextField vanNameField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private ComboBox<String> sizeCombo;
    @FXML private TextField priceField;
    @FXML private TextField balanceField;
    @FXML private TextField licensesField;
    @FXML private CheckBox cbPacking;
    @FXML private CheckBox cbUnloading;
    @FXML private CheckBox cbAssembly;
    @FXML private Label totalClientsLabel;
    @FXML private Label totalRevenueLabel;
    @FXML private TableColumn<Van, Void> indexCol;
    @FXML private TableColumn<Van, String> statusCol;

    private VanLogistics logistics;
    private final ObservableList<Van> tableData = FXCollections.observableArrayList();

    public void setLogistics(VanLogistics logistics) {
        this.logistics = logistics;
        refreshData();
    }

    @FXML
    public void initialize() {
        // 1. Выпадающие списки
        typeCombo.setItems(FXCollections.observableArrayList("USER", "CORPORATE"));
        typeCombo.setValue("USER");
        sizeCombo.setItems(FXCollections.observableArrayList("Малый фургон", "Средний фургон", "Большая фура"));
        sizeCombo.setValue("Малый фургон");

        // Поле лицензий активно только для CORPORATE
        typeCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean isCorporate = "CORPORATE".equals(newVal);
            licensesField.setDisable(!isCorporate);
            if (!isCorporate) {
                licensesField.setText("1");
            }
        });

        // Клик по строке таблицы подставляет email в поле оплаты
        vansTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null && newSel.getEmail() != null) {
                payEmailField.setText(newSel.getEmail());
            }
        });

        // 2. Колонки таблицы: откуда брать значение для каждой строки
        emailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        phoneCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        ownerCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOwnerName()));
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue() instanceof CorporateVan ? "Корпоративный" : "Личный"));
        sizeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSize()));
        priceCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().calculateFinalPrice()));
        loadersCol.setCellValueFactory(c -> {
            List<LoaderService> loaders = c.getValue().getAppliedLoaders();
            String text = loaders.isEmpty()
                    ? "-"
                    : loaders.stream().map(LoaderService::getName).collect(Collectors.joining(", "));
            return new SimpleStringProperty(text);
        });

        vansTable.setItems(tableData);
        // 1. Нумерация строк: 1, 2, 3...
        indexCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : String.valueOf(getIndex() + 1));
            }
        });

// 2. Статус оплаты с цветом
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().isPaid() ? "Оплачено" : "Не оплачено"));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    setStyle("Оплачено".equals(status)
                            ? "-fx-text-fill: #2e7d32; -fx-font-weight: bold;"
                            : "-fx-text-fill: #c62828;");
                }
            }
        });
    }

    @FXML
    private void handleRegister() {
        try {
            String email = emailField.getText().trim();
            String owner = ownerField.getText().trim();
            String phone = phoneField.getText().trim();
            String vanName = vanNameField.getText().trim();
            String size = sizeCombo.getValue();
            double price = Double.parseDouble(priceField.getText().trim());
            double balance = Double.parseDouble(balanceField.getText().trim());

            Van van;
            if ("CORPORATE".equals(typeCombo.getValue())) {
                int licenses = Integer.parseInt(licensesField.getText().trim());
                van = new CorporateVan(vanName, price, size, licenses);
            } else {
                van = new UserVan(vanName, price, size);
            }
            van.setContact(owner, phone);
            van.setClientBalance(balance);

            LocalDate validUntil = LocalDate.now().plusYears(1);
            if (cbPacking.isSelected()) {
                van.addLoader(new LoaderService("Упаковка", 300.0, 1, validUntil));
            }
            if (cbUnloading.isSelected()) {
                van.addLoader(new LoaderService("Разгрузка", 400.0, 1, validUntil));
            }
            if (cbAssembly.isSelected()) {
                van.addLoader(new LoaderService("Сборка-мебели", 500.0, 1, validUntil));
            }

            logistics.registerSubscription(email, van);
            clearForm();
            refreshData();
            showAlert(Alert.AlertType.INFORMATION, "Успех", "Клиент " + email + " успешно зарегистрирован!");
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Ошибка ввода",
                    "Проверьте корректность чисел (стоимость, баланс и количество лицензий).");
        } catch (DuplicateVanException | InvalidEmailException | InvalidVanException
                 | InvalidLoaderServiceException | DataAccessException e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка регистрации", e.getMessage());
        }
    }

    @FXML
    private void handlePay() {
        try {
            String email = payEmailField.getText().trim();
            if (email.isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Внимание", "Выберите клиента в таблице или введите Email.");
                return;
            }
            double amount = logistics.processPaymentByEmail(email);
            refreshData();
            showAlert(Alert.AlertType.INFORMATION, "Оплата проведена",
                    String.format("С клиента %s списано %.2f руб. Уведомление отправлено!", email, amount));
        } catch (VanNotFoundException | LoaderServiceExpiredException
                 | InsufficientFundsException | DataAccessException e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка оплаты", e.getMessage());
        }
    }

    private void refreshData() {
        if (logistics == null) {
            return;
        }
        tableData.setAll(logistics.getAllVans());
        totalClientsLabel.setText("Активных клиентов: " + logistics.getTotalClientsCount());
        totalRevenueLabel.setText(String.format("Прогнозируемая выручка: %.2f руб.", logistics.calculateTotalRevenue()));
    }

    private void clearForm() {
        emailField.clear();
        phoneField.clear();
        ownerField.clear();
        vanNameField.clear();
        priceField.clear();
        balanceField.clear();
        licensesField.setText("1");
        cbPacking.setSelected(false);
        cbUnloading.setSelected(false);
        cbAssembly.setSelected(false);
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
