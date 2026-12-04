package com.campusitsupport.ui;

import com.campusitsupport.model.*;
import com.campusitsupport.service.TicketService;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.function.Supplier;

/** Ticket forms and details; business rules remain in TicketService and Ticket. */
public final class TicketDialogs {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm").withZone(ZoneId.systemDefault());
    private TicketDialogs() {}

    public static Optional<Ticket> submit(Window owner, TicketService service, Actor actor) {
        Dialog<Ticket> dialog = dialog(owner, "New support ticket", "Tell us what is not working");
        TextField title = new TextField();
        title.setPromptText("e.g. Unable to connect to campus Wi-Fi");
        TextArea description = area("Describe the issue, what you tried, and any error messages.");
        ComboBox<IssueCategory> category = choices(IssueCategory.values(), IssueCategory.NETWORK);
        ComboBox<Impact> impact = choices(Impact.values(), Impact.INDIVIDUAL);
        ComboBox<Severity> severity = choices(Severity.values(), Severity.MINOR);
        Label preview = DashboardView.label("", "dash-priority-preview");
        Runnable update = () -> preview.setText("Calculated priority: " + DashboardView.pretty(service.calculatePriority(impact.getValue(), severity.getValue()).name()));
        impact.valueProperty().addListener((o, a, b) -> update.run());
        severity.valueProperty().addListener((o, a, b) -> update.run());
        update.run();
        Label hint = DashboardView.label("Minor: service still usable. Major: unable to use the affected service.", "dash-muted");
        hint.setWrapText(true);
        Label error = errorLabel();
        VBox fields = new VBox(12, field("Subject", title), field("Description", description), field("Issue category", category),
                field("Who is affected?", impact), field("Severity", severity), hint, preview, error);
        fields.setPadding(new Insets(8, 5, 8, 5));
        ScrollPane formScroll = new ScrollPane(fields);
        formScroll.setFitToWidth(true);
        formScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        formScroll.setPrefViewportHeight(490);
        dialog.getDialogPane().setContent(formScroll);
        ButtonType submit = new ButtonType("Submit ticket", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(submit, ButtonType.CANCEL);
        execute(dialog, submit, error, () -> service.submit(actor, title.getText(), description.getText(), category.getValue(), impact.getValue(), severity.getValue()));
        return dialog.showAndWait();
    }

    public static Optional<String> details(Window owner, TicketService service, Actor actor, Ticket ticket) {
        Dialog<String> dialog = dialog(owner, "Ticket details", ticket.getTitle());
        Label summary = DashboardView.label(DashboardView.pretty(ticket.getStatus().name()) + "   ·   " + DashboardView.pretty(ticket.getPriority().name()) + " priority", "dash-priority-preview");
        Label id = value(ticket.getId());
        id.setStyle("-fx-font-size: 11px;");
        VBox info = new VBox(8, summary, field("Ticket ID", id), field("Description", value(ticket.getDescription())),
                field("Category", value(DashboardView.pretty(ticket.getCategory().name()))),
                field("Impact / severity", value(DashboardView.pretty(ticket.getImpact().name()) + " / " + DashboardView.pretty(ticket.getSeverity().name()))),
                field("Requested by", value(ticket.getStudentId())),
                field("Assigned technician", value(ticket.getAssignedTechnicianId() == null ? "Not yet assigned" : ticket.getAssignedTechnicianId())),
                field("Created / updated", value(DATE.format(ticket.getCreatedAt()) + " / " + DATE.format(ticket.getUpdatedAt()))));
        if (ticket.getResolutionNotes() != null) info.getChildren().add(field("Resolution notes", value(ticket.getResolutionNotes())));
        VBox history = new VBox(8, DashboardView.label("Ticket activity", "dash-section-title"));
        for (TicketEvent event : ticket.getHistory()) {
            String transition = event.previousStatus() == null ? DashboardView.pretty(event.newStatus().name())
                    : DashboardView.pretty(event.previousStatus().name()) + " → " + DashboardView.pretty(event.newStatus().name());
            VBox item = new VBox(4, DashboardView.label(DashboardView.pretty(event.action()) + "  ·  " + transition, "dash-event-title"),
                    DashboardView.label(DATE.format(event.timestamp()) + "  ·  " + event.actorId(), "dash-muted"), value(event.note()));
            item.getStyleClass().add("dash-event");
            history.getChildren().add(item);
        }
        Label error = errorLabel();
        VBox actionPanel = new VBox(8);
        VBox content = new VBox(16, info, actionPanel, error, new Separator(), history);
        content.setPadding(new Insets(8, 10, 12, 5));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(480);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        dialog.getDialogPane().setContent(scroll);
        // Only display actions appropriate for the current role and state.
        if (actor.isStaff() && ticket.getStatus() == TicketStatus.OPEN) {
            TextField technician = new TextField(actor.id());
            actionPanel.getChildren().add(field("Assign to staff ID", technician));
            ButtonType assign = new ButtonType("Assign ticket", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().add(assign);
            execute(dialog, assign, error, () -> { service.assign(actor, ticket.getId(), technician.getText()); return "Ticket assigned successfully."; });
        } else if (actor.isStaff() && ticket.getStatus() == TicketStatus.IN_PROGRESS && actor.id().equals(ticket.getAssignedTechnicianId())) {
            TextArea notes = area("Describe how you resolved the issue.");
            actionPanel.getChildren().add(field("Resolution notes (required)", notes));
            ButtonType resolve = new ButtonType("Resolve ticket", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().add(resolve);
            execute(dialog, resolve, error, () -> { service.resolve(actor, ticket.getId(), notes.getText()); return "Ticket resolved successfully."; });
        } else if (actor.isStudent() && actor.id().equals(ticket.getStudentId()) && ticket.getStatus() == TicketStatus.RESOLVED) {
            TextArea reason = area("If the issue still exists, explain why you need to reopen it.");
            actionPanel.getChildren().add(field("Reopening reason (required only to reopen)", reason));
            ButtonType close = new ButtonType("Confirm & close", ButtonBar.ButtonData.OK_DONE);
            ButtonType reopen = new ButtonType("Reopen ticket", ButtonBar.ButtonData.OTHER);
            dialog.getDialogPane().getButtonTypes().addAll(close, reopen);
            execute(dialog, close, error, () -> {
                Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION, "Closing is permanent. Confirm that your issue has been resolved.", ButtonType.OK, ButtonType.CANCEL);
                confirmation.initOwner(dialog.getDialogPane().getScene().getWindow());
                confirmation.setHeaderText("Close this ticket?");
                if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return null;
                service.close(actor, ticket.getId());
                return "Ticket closed successfully.";
            });
            execute(dialog, reopen, error, () -> { service.reopen(actor, ticket.getId(), reason.getText()); return "Ticket reopened successfully."; });
        } else {
            Label readOnly = DashboardView.label("No lifecycle actions are available for this workspace and ticket status.", "dash-muted");
            readOnly.setWrapText(true);
            actionPanel.getChildren().add(readOnly);
        }
        dialog.getDialogPane().getButtonTypes().add(new ButtonType("Done", ButtonBar.ButtonData.CANCEL_CLOSE));
        return dialog.showAndWait();
    }

    private static <T> Dialog<T> dialog(Window owner, String title, String header) {
        Dialog<T> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("CampusIT | " + title);
        dialog.setHeaderText(header);
        dialog.getDialogPane().setPrefWidth(620);
        dialog.getDialogPane().getStylesheets().addAll(owner.getScene().getStylesheets());
        dialog.getDialogPane().getStyleClass().add("dash-dialog");
        dialog.setResizable(true);
        // All successful action results are set explicitly by execute().
        dialog.setResultConverter(button -> null);
        return dialog;
    }

    private static <T> void execute(Dialog<T> dialog, ButtonType type, Label error, Supplier<T> action) {
        Button button = (Button) dialog.getDialogPane().lookupButton(type);
        button.getStyleClass().add("dash-primary");
        button.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            try {
                T result = action.get();
                if (result == null) return;
                dialog.setResult(result);
                dialog.close();
            } catch (RuntimeException ex) {
                error.setText(DashboardView.errorMessage(ex));
                error.setVisible(true);
                error.setManaged(true);
                if (dialog.getDialogPane().getContent() instanceof ScrollPane scroll) {
                    javafx.application.Platform.runLater(() -> {
                        if (scroll.getContent() instanceof VBox box) {
                            double height = box.getBoundsInLocal().getHeight() - scroll.getViewportBounds().getHeight();
                            if (height > 0) scroll.setVvalue(Math.min(1.0, error.getBoundsInParent().getMinY() / height));
                        }
                    });
                }
            }
        });
    }
    private static Label errorLabel() {
        Label error = DashboardView.label("", "dash-notice-error");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);
        return error;
    }
    private static VBox field(String title, Node input) {
        return new VBox(5, DashboardView.label(title, "dash-field-label"), input);
    }
    private static Label value(String text) {
        Label label = DashboardView.label(text, "dash-value");
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }
    private static TextArea area(String prompt) {
        TextArea field = new TextArea();
        field.setPromptText(prompt);
        field.setWrapText(true);
        field.setPrefRowCount(3);
        return field;
    }
    private static <E extends Enum<E>> ComboBox<E> choices(E[] values, E initial) {
        ComboBox<E> box = new ComboBox<>(FXCollections.observableArrayList(values));
        box.setValue(initial);
        box.setMaxWidth(Double.MAX_VALUE);
        box.setConverter(new StringConverter<>() {
            @Override public String toString(E item) { return item == null ? "" : DashboardView.pretty(item.name()); }
            @Override public E fromString(String text) { throw new UnsupportedOperationException("Selection only"); }
        });
        return box;
    }
}
