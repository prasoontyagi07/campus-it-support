package com.campusitsupport.ui;

import com.campusitsupport.model.Actor;
import com.campusitsupport.model.Ticket;
import com.campusitsupport.model.TicketStatus;
import com.campusitsupport.service.TicketService;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/** Shared presentation layer for the two simulated roles. */
public class DashboardView {
    private final TicketService service;
    private final Actor actor;
    private final Runnable onSwitch;
    private final BorderPane root = new BorderPane();
    private final TableView<Ticket> table = new TableView<>();
    private final TextField search = new TextField();
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final Label resultCount = new Label();
    private final Label notice = new Label();
    private final Label heading = new Label();
    private final Label subtitle = new Label();
    private final HBox stats = new HBox(10);
    private final Label[] counts = new Label[5];
    private final Button overviewNav = new Button("Overview");
    private final Button ticketsNav = new Button();
    private final Button details = new Button("View details");
    private List<Ticket> visibleTickets = List.of();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault());

    public DashboardView(TicketService service, Actor actor, Runnable onSwitch) {
        this.service = Objects.requireNonNull(service);
        this.actor = Objects.requireNonNull(actor);
        this.onSwitch = Objects.requireNonNull(onSwitch);
        build();
    }

    public Parent getView() { return root; }

    private void build() {
        root.getStyleClass().add("dashboard-root");
        root.setLeft(sidebar());
        root.setCenter(workspace());
        selectPage(true);
        refresh();
    }

    private VBox sidebar() {
        Label logo = label("IT", "dash-logo");
        Label name = label("CampusIT.", "dash-brand");
        Label tag = label("SUPPORT CENTER", "dash-sidebar-muted");
        VBox brandText = new VBox(2, name, tag);
        HBox branding = new HBox(10, logo, brandText);
        branding.setAlignment(Pos.CENTER_LEFT);
        Label section = label("WORKSPACE", "dash-sidebar-section");
        ticketsNav.setText(actor.isStudent() ? "My tickets" : "All tickets");
        styleNav(overviewNav);
        styleNav(ticketsNav);
        overviewNav.setOnAction(e -> selectPage(true));
        ticketsNav.setOnAction(e -> selectPage(false));
        VBox nav = new VBox(7, section, overviewNav, ticketsNav);
        if (actor.isStudent()) {
            Button newTicket = new Button("+ Submit ticket");
            styleNav(newTicket);
            newTicket.setOnAction(e -> createTicket());
            nav.getChildren().add(newTicket);
        }
        Button refresh = new Button("Refresh tickets");
        styleNav(refresh);
        refresh.setOnAction(e -> refresh());
        nav.getChildren().add(refresh);
        Region spacer = new Region();
        VBox.setVgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        Label role = label(actor.isStudent() ? "STUDENT PORTAL" : "IT STAFF PORTAL", "dash-sidebar-section");
        Label identity = label(actor.id(), "dash-identity");
        identity.setWrapText(true);
        Label mode = label("Simulated workspace", "dash-sidebar-muted");
        Button switchRole = new Button("Switch workspace");
        switchRole.getStyleClass().add("dash-switch");
        switchRole.setMaxWidth(Double.MAX_VALUE);
        switchRole.setOnAction(e -> onSwitch.run());
        VBox box = new VBox(24, branding, nav, spacer, new VBox(7, role, identity, mode, switchRole));
        box.getStyleClass().add("dash-sidebar");
        box.setPadding(new Insets(24, 16, 24, 16));
        box.setPrefWidth(205);
        box.setMinWidth(205);
        return box;
    }

    private VBox workspace() {
        Label breadcrumb = label((actor.isStudent() ? "Student portal" : "IT staff portal") + "  /  Support workspace", "dash-breadcrumb");
        heading.getStyleClass().add("dash-heading");
        subtitle.getStyleClass().add("dash-muted");
        subtitle.setWrapText(true);
        VBox headingBox = new VBox(5, heading, subtitle);
        HBox.setHgrow(headingBox, javafx.scene.layout.Priority.ALWAYS);
        Button primary = button(actor.isStudent() ? "+ New ticket" : "Refresh queue", "dash-primary");
        primary.setOnAction(e -> { if (actor.isStudent()) createTicket(); else refresh(); });
        HBox header = new HBox(12, headingBox, primary);
        header.setAlignment(Pos.CENTER_LEFT);
        String[] names = {"Total tickets", "Open", "In progress", "Resolved", "Closed"};
        String[] colors = {"total", "open", "in-progress", "resolved", "closed"};
        for (int i = 0; i < names.length; i++) {
            counts[i] = label("0", "dash-stat-value");
            counts[i].getStyleClass().add("stat-" + colors[i]);
            Label name = label(names[i], "dash-stat-label");
            VBox card = new VBox(9, name, counts[i]);
            card.getStyleClass().add("dash-stat");
            card.setMinWidth(0);
            card.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
            stats.getChildren().add(card);
        }
        notice.getStyleClass().add("dash-notice");
        notice.setWrapText(true);
        notice.setVisible(false);
        notice.setManaged(false);
        VBox body = new VBox(17, breadcrumb, header, stats, notice, tablePanel());
        body.getStyleClass().add("dash-content");
        body.setPadding(new Insets(26));
        return body;
    }

    private VBox tablePanel() {
        Label title = label(actor.isStudent() ? "Your support requests" : "Support ticket queue", "dash-section-title");
        search.setPromptText("Search tickets by ID or subject...");
        search.getStyleClass().add("dash-field");
        search.setMinWidth(130);
        HBox.setHgrow(search, javafx.scene.layout.Priority.ALWAYS);
        statusFilter.getItems().add("All statuses");
        for (TicketStatus status : TicketStatus.values()) statusFilter.getItems().add(pretty(status.name()));
        statusFilter.setValue("All statuses");
        statusFilter.getStyleClass().add("dash-field");
        statusFilter.setPrefWidth(145);
        Button clear = button("Clear", "dash-secondary");
        clear.setOnAction(e -> { search.clear(); statusFilter.setValue("All statuses"); });
        HBox filters = new HBox(10, search, statusFilter, clear);
        filters.setAlignment(Pos.CENTER_LEFT);
        search.textProperty().addListener((obs, old, value) -> applyFilter());
        statusFilter.valueProperty().addListener((obs, old, value) -> applyFilter());
        table.getStyleClass().add("dash-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(label("No tickets match this view.", "dash-muted"));
        table.getColumns().add(textColumn("Ticket ID", t -> shortId(t.getId()), 110));
        table.getColumns().add(textColumn("Subject", Ticket::getTitle, 210));
        table.getColumns().add(pillColumn("Priority", t -> t.getPriority().name(), 95));
        table.getColumns().add(pillColumn("Status", t -> t.getStatus().name(), 120));
        table.getColumns().add(textColumn("Updated", t -> DATE.format(t.getUpdatedAt()), 110));
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> details.setDisable(selected == null));
        table.setRowFactory(tv -> {
            TableRow<Ticket> row = new TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) openDetails(row.getItem()); });
            return row;
        });
        VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);
        details.getStyleClass().add("dash-primary");
        details.setDisable(true);
        details.setOnAction(e -> openDetails(table.getSelectionModel().getSelectedItem()));
        resultCount.getStyleClass().add("dash-muted");
        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        HBox footer = new HBox(10, resultCount, spacer, details);
        footer.setAlignment(Pos.CENTER_LEFT);
        VBox panel = new VBox(12, title, filters, table, footer);
        panel.getStyleClass().add("dash-panel");
        panel.setPadding(new Insets(18));
        VBox.setVgrow(panel, javafx.scene.layout.Priority.ALWAYS);
        return panel;
    }

    private TableColumn<Ticket, String> textColumn(String title, Function<Ticket, String> value, double width) {
        TableColumn<Ticket, String> col = new TableColumn<>(title);
        col.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        col.setPrefWidth(width);
        return col;
    }

    private TableColumn<Ticket, String> pillColumn(String title, Function<Ticket, String> value, double width) {
        TableColumn<Ticket, String> col = textColumn(title, value, width);
        col.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) { setGraphic(null); return; }
                Label pill = label(pretty(item), "dash-pill");
                pill.getStyleClass().add("pill-" + item.toLowerCase(Locale.ROOT).replace('_', '-'));
                setGraphic(pill);
            }
        });
        return col;
    }

    private void selectPage(boolean overview) {
        stats.setVisible(overview);
        stats.setManaged(overview);
        overviewNav.getStyleClass().remove("dash-nav-active");
        ticketsNav.getStyleClass().remove("dash-nav-active");
        (overview ? overviewNav : ticketsNav).getStyleClass().add("dash-nav-active");
        heading.setText(overview ? (actor.isStudent() ? "Support dashboard" : "IT support dashboard") : (actor.isStudent() ? "My tickets" : "All support tickets"));
        subtitle.setText(overview ? (actor.isStudent() ? "Report issues and follow your support requests in one place." : "Review, assign and resolve campus IT requests.") : "Search, filter and open a ticket to view its details and available actions.");
    }

    private boolean refresh() {
        try {
            visibleTickets = service.list(actor);
            counts[0].setText(Integer.toString(visibleTickets.size()));
            for (int i = 0; i < TicketStatus.values().length; i++) {
                TicketStatus status = TicketStatus.values()[i];
                counts[i + 1].setText(Long.toString(visibleTickets.stream().filter(t -> t.getStatus() == status).count()));
            }
            applyFilter();
            return true;
        } catch (RuntimeException ex) {
            showNotice("Unable to load tickets: " + errorMessage(ex), true);
            return false;
        }
    }

    private void applyFilter() {
        String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        String status = statusFilter.getValue();
        List<Ticket> matches = visibleTickets.stream()
                .filter(t -> status == null || status.equals("All statuses") || pretty(t.getStatus().name()).equals(status))
                .filter(t -> contains(t.getId(), query) || contains(t.getTitle(), query) || contains(t.getDescription(), query)
                        || contains(t.getStudentId(), query) || contains(t.getAssignedTechnicianId(), query))
                .toList();
        table.setItems(FXCollections.observableArrayList(matches));
        resultCount.setText(matches.size() + " of " + visibleTickets.size() + " tickets  •  Double-click a row to open");
    }

    private void createTicket() {
        TicketDialogs.submit(root.getScene().getWindow(), service, actor).ifPresent(ticket -> {
            if (!refresh()) return;
            showNotice("Ticket submitted successfully. Priority: " + pretty(ticket.getPriority().name()) + ".", false);
        });
    }

    private void openDetails(Ticket selected) {
        if (selected == null) return;
        try {
            Ticket latest = service.find(actor, selected.getId());
            TicketDialogs.details(root.getScene().getWindow(), service, actor, latest).ifPresent(message -> {
                if (refresh()) showNotice(message, false);
            });
        } catch (RuntimeException ex) {
            showNotice(errorMessage(ex), true);
        }
    }

    private void showNotice(String message, boolean error) {
        notice.setText(message);
        notice.getStyleClass().removeAll("dash-notice-error", "dash-notice-success");
        notice.getStyleClass().add(error ? "dash-notice-error" : "dash-notice-success");
        notice.setManaged(true);
        notice.setVisible(true);
    }

    static Label label(String text, String cssClass) {
        Label l = new Label(text);
        l.getStyleClass().add(cssClass);
        return l;
    }
    static Button button(String text, String cssClass) {
        Button b = new Button(text);
        b.getStyleClass().add(cssClass);
        return b;
    }
    private static void styleNav(Button b) {
        b.getStyleClass().add("dash-nav");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAlignment(Pos.CENTER_LEFT);
    }
    static String pretty(String text) {
        String lower = text.replace('_', ' ').toLowerCase(Locale.ROOT);
        return lower.isEmpty() ? lower : Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
    private static String shortId(String id) { return id.length() > 13 ? id.substring(0, 13) : id; }
    private static boolean contains(String value, String query) { return value != null && value.toLowerCase(Locale.ROOT).contains(query); }
    static String errorMessage(Throwable ex) { return ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage(); }
}
