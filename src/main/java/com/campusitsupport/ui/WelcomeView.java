package com.campusitsupport.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class WelcomeView {

    public Parent getView() {

        VBox brandingPanel = createBrandingPanel();
        VBox portalPanel = createPortalPanel();

        HBox root = new HBox(
                brandingPanel, portalPanel
        );

        HBox.setHgrow(brandingPanel, Priority.ALWAYS);
        HBox.setHgrow(portalPanel, Priority.ALWAYS);

        brandingPanel.setMaxWidth(Double.MAX_VALUE);
        portalPanel.setMaxWidth(Double.MAX_VALUE);

        return root;
    }

    private VBox createBrandingPanel() {

        Label logo = new Label("IT");
        logo.getStyleClass().add("brand-logo");

        Label brand = new Label("CampusIT.");
        brand.getStyleClass().add("brand-name");

        Label headline = new Label(
                "Technology support,\nsimplified."
        );
        headline.getStyleClass().add("brand-headline");

        Label description = new Label(
                "Your central workspace for reporting, "
                + "managing and resolving campus IT issues."
        );
        description.getStyleClass().add("brand-description");
        description.setWrapText(true);
        description.setMaxWidth(360);

        Label footer = new Label(
                "CAMPUS SERVICES  /  IT SUPPORT"
        );
        footer.getStyleClass().add("brand-footer");

        VBox panel = new VBox(
                24,
                logo,
                brand,
                headline,
                description,
                footer
        );

        panel.getStyleClass().add("branding-panel");
        panel.setAlignment(Pos.CENTER_LEFT);
        panel.setPadding(new Insets(55));
        panel.setPrefWidth(520);

        return panel;
    }

    private VBox createPortalPanel() {

        Label heading = new Label("Welcome to CampusIT");
        heading.getStyleClass().add("welcome-heading");
        heading.setWrapText(true);

        Label description = new Label(
                "Select your workspace to continue."
        );
        description.getStyleClass().add("muted-text");

        Button studentButton = createPortalButton(
                "Student portal",
                "Submit and track support requests"
        );

        Button staffButton = createPortalButton(
                "IT staff portal",
                "Manage and resolve support tickets"
        );

        studentButton.setOnAction(
                event -> showComingSoon("Student portal")
        );

        staffButton.setOnAction(
                event -> showComingSoon("IT staff portal")
        );

        Label footer = new Label(
                "CampusIT Support Center  •  Version 1.0"
        );
        footer.getStyleClass().add("portal-footer");

        VBox panel = new VBox(
                22,
                heading,
                description,
                studentButton,
                staffButton,
                footer
        );

        panel.getStyleClass().add("portal-panel");
        panel.setAlignment(Pos.CENTER_LEFT);
        panel.setPadding(new Insets(50));
        panel.setPrefWidth(580);

        return panel;
    }

    private Button createPortalButton(
            String title, String description) {

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("portal-title");

        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass()
                .add("portal-description");
        descriptionLabel.setWrapText(true);

        VBox content = new VBox(
                6, titleLabel, descriptionLabel
        );

        content.setAlignment(Pos.CENTER_LEFT);

        Button button = new Button();
        button.setGraphic(content);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.getStyleClass().add("portal-button");

        return button;
    }

    private void showComingSoon(String portal) {

        Alert alert = new Alert(
                Alert.AlertType.INFORMATION
        );

        alert.setTitle("CampusIT");
        alert.setHeaderText(portal);
        alert.setContentText(
                "This workspace is currently under development."
        );

        alert.showAndWait();
    }
}
