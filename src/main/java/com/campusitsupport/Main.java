package com.campusitsupport;

import com.campusitsupport.model.Actor;
import com.campusitsupport.model.UserRole;
import com.campusitsupport.config.MongoConfig;
import com.campusitsupport.repository.MongoTicketRepository;
import com.campusitsupport.service.TicketService;
import com.campusitsupport.ui.DashboardView;
import com.campusitsupport.ui.WelcomeView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.util.Objects;

public class Main extends Application {
    private Stage stage;
    private Scene scene;
    // One shared service across both simulated workspaces.
    private TicketService service;
    private MongoConfig mongo;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        try {
            mongo = MongoConfig.connect();
            service = new TicketService(new MongoTicketRepository(mongo.database()));
            System.out.println("MongoDB connected: " + MongoConfig.DATABASE_NAME);
        } catch (RuntimeException ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("CampusIT | Database connection");
            alert.setHeaderText("Unable to start CampusIT");
            alert.setContentText(ex.getMessage());
            alert.showAndWait();
            Platform.exit();
            return;
        }
        scene = new Scene(new WelcomeView(this::enterWorkspace).getView(), 1180, 760);
        scene.getStylesheets().addAll(
                Objects.requireNonNull(getClass().getResource("/css/styles.css")).toExternalForm(),
                Objects.requireNonNull(getClass().getResource("/css/dashboard.css")).toExternalForm());
        stage.setTitle("CampusIT | Support Center");
        stage.setMinWidth(1000);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
    }

    private void showWelcome() {
        scene.setRoot(new WelcomeView(this::enterWorkspace).getView());
    }

    private void enterWorkspace(UserRole role) {
        boolean student = role == UserRole.STUDENT;
        TextInputDialog dialog = new TextInputDialog(student ? "ST1001" : "IT2001");
        dialog.initOwner(stage);
        dialog.setTitle("CampusIT | Workspace");
        dialog.setHeaderText(student ? "Enter your student workspace" : "Enter your IT staff workspace");
        dialog.setContentText(student ? "Student ID:" : "Staff ID:");
        dialog.getDialogPane().getStylesheets().addAll(scene.getStylesheets());
        dialog.getDialogPane().lookupButton(javafx.scene.control.ButtonType.OK)
                .disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                        () -> dialog.getEditor().getText().isBlank(), dialog.getEditor().textProperty()));
        dialog.showAndWait().filter(id -> !id.isBlank()).ifPresent(id -> {
            Actor actor = new Actor(id, role);
            scene.setRoot(new DashboardView(service, actor, this::showWelcome).getView());
        });
    }

    @Override
    public void stop() {
        if (mongo != null) mongo.close();
    }

    public static void main(String[] args) { launch(args); }
}
