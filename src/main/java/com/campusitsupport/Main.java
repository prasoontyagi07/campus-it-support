package com.campusitsupport;

import com.campusitsupport.ui.WelcomeView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {

        WelcomeView welcomeView = new WelcomeView();

        Scene scene = new Scene(
                welcomeView.getView(), 1100, 700
        );

        scene.getStylesheets().add(
                getClass()
                    .getResource("/css/styles.css")
                    .toExternalForm()
        );

        stage.setTitle("CampusIT | Support Center");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
