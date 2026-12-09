package org.cargo.service;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.cargo.service.billing.VanLogistics;
import org.cargo.service.repository.VanRepository;
import org.cargo.service.service.impl.EmailNotification;
import org.cargo.service.ui.MainController;

public class CargoVanApp extends Application {

    private static final String JDBC_URL = "jdbc:h2:./data/cargo_db";

    private VanLogistics logistics;

    @Override
    public void init() {
        VanRepository repository = new VanRepository(JDBC_URL);
        repository.initDatabase();
        this.logistics = new VanLogistics(new EmailNotification(), repository);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/main_view.fxml"));
        Parent root = loader.load();
        MainController controller = loader.getController();
        controller.setLogistics(logistics);

        primaryStage.setTitle("CargoVan: управление клиентами");
        primaryStage.setScene(new Scene(root));
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
