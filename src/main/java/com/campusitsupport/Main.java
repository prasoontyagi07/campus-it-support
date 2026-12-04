package com.campusitsupport;

import com.campusitsupport.model.Actor;
import com.campusitsupport.model.UserRole;
import com.campusitsupport.repository.InMemoryTicketRepository;
import com.campusitsupport.service.TicketService;
import com.campusitsupport.ui.DashboardView;
import com.campusitsupport.ui.WelcomeView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Stage;

import java.util.Objects;

public class Main extends Application {
    private Stage stage;
    private Scene scene;
    // One shared service across both simulated workspaces.
    private TicketService service;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        service = new TicketService(new InMemoryTicketRepository());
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

    public static void main(String[] args) { launch(args); }
}
