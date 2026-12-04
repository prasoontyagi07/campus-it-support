package com.campusitsupport.model;

import com.campusitsupport.state.TicketState;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Ticket {

    private final String id;
    private final String studentId;
    private final String title;
    private final String description;

    private final IssueCategory category;
    private final Impact impact;
    private final Severity severity;
    private final Priority priority;

    private TicketStatus status;

    private String assignedTechnicianId;
    private String resolutionNotes;

    private final Instant createdAt;
    private Instant updatedAt;

    private final List<TicketEvent> history;

    // ==============================
    // Constructor
    // ==============================

    private Ticket(
            String id,
            String studentId,
            String title,
            String description,
            IssueCategory category,
            Impact impact,
            Severity severity,
            Priority priority,
            TicketStatus status,
            String assignedTechnicianId,
            String resolutionNotes,
            Instant createdAt,
            Instant updatedAt,
            List<TicketEvent> history
    ) {
        this.id = requireText(id, "Ticket ID");
        this.studentId = requireText(studentId, "Student ID");
        this.title = requireText(title, "Title");
        this.description = requireText(description, "Description");

        this.category = Objects.requireNonNull(category);
        this.impact = Objects.requireNonNull(impact);
        this.severity = Objects.requireNonNull(severity);
        this.priority = Objects.requireNonNull(priority);
        this.status = Objects.requireNonNull(status);

        this.assignedTechnicianId = assignedTechnicianId;
        this.resolutionNotes = resolutionNotes;

        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);

        this.history = new ArrayList<>(List.copyOf(history));
    }

    // ==============================
    // Create a new ticket
    // ==============================

    public static Ticket create(
            Actor actor,
            String title,
            String description,
            IssueCategory category,
            Impact impact,
            Severity severity,
            Priority priority
    ) {

        Objects.requireNonNull(actor);

        if (!actor.isStudent()) {
            throw new IllegalArgumentException(
                    "Only students can submit tickets."
            );
        }

        String id = "CITS-" + UUID.randomUUID();

        Instant now = currentTime();

        TicketEvent initialEvent = new TicketEvent(
                now,
                "SUBMITTED",
                actor.id(),
                null,
                TicketStatus.OPEN,
                "Support ticket submitted."
        );

        return new Ticket(
                id,
                actor.id(),
                title,
                description,
                category,
                impact,
                severity,
                priority,
                TicketStatus.OPEN,
                null,
                null,
                now,
                now,
                List.of(initialEvent)
        );
    }

    // ==============================
    // Restore an existing ticket
    // Used by repository implementations
    // ==============================

    public static Ticket restore(
            String id,
            String studentId,
            String title,
            String description,
            IssueCategory category,
            Impact impact,
            Severity severity,
            Priority priority,
            TicketStatus status,
            String assignedTechnicianId,
            String resolutionNotes,
            Instant createdAt,
            Instant updatedAt,
            List<TicketEvent> history
    ) {
        return new Ticket(
                id,
                studentId,
                title,
                description,
                category,
                impact,
                severity,
                priority,
                status,
                assignedTechnicianId,
                resolutionNotes,
                createdAt,
                updatedAt,
                history
        );
    }

    // ==============================
    // Assign ticket
    // ==============================

    public void assign(
            Actor actor,
            String technicianId
    ) {

        requireStaff(actor);

        String validTechnicianId = requireText(
                technicianId,
                "Technician ID"
        );

        TicketStatus nextStatus =
                TicketState.from(status).assign();

        assignedTechnicianId = validTechnicianId;

        transition(
                actor,
                "ASSIGNED",
                nextStatus,
                "Assigned to technician "
                        + validTechnicianId
        );
    }

    // ==============================
    // Resolve ticket
    // ==============================

    public void resolve(
            Actor actor,
            String notes
    ) {

        requireStaff(actor);

        TicketStatus nextStatus =
                TicketState.from(status).resolve();

        if (!actor.id().equals(assignedTechnicianId)) {
            throw new IllegalStateException(
                    "Only the assigned technician "
                            + "can resolve this ticket."
            );
        }

        String validNotes = requireText(
                notes,
                "Resolution notes"
        );

        resolutionNotes = validNotes;

        transition(
                actor,
                "RESOLVED",
                nextStatus,
                validNotes
        );
    }

    // ==============================
    // Close ticket
    // ==============================

    public void close(Actor actor) {

        requireOwner(actor);

        TicketStatus nextStatus =
                TicketState.from(status).close();

        transition(
                actor,
                "CLOSED",
                nextStatus,
                "Student confirmed the resolution."
        );
    }

    // ==============================
    // Reopen ticket
    // ==============================

    public void reopen(
            Actor actor,
            String reason
    ) {

        requireOwner(actor);

        TicketStatus nextStatus =
                TicketState.from(status).reopen();

        String validReason = requireText(
                reason,
                "Reopening reason"
        );

        assignedTechnicianId = null;
        resolutionNotes = null;

        transition(
                actor,
                "REOPENED",
                nextStatus,
                validReason
        );
    }

    // ==============================
    // State transition and history
    // ==============================

    private void transition(
            Actor actor,
            String action,
            TicketStatus newStatus,
            String note
    ) {

        TicketStatus previousStatus = status;
        Instant now = currentTime();

        TicketEvent event = new TicketEvent(
                now,
                action,
                actor.id(),
                previousStatus,
                newStatus,
                note
        );

        status = newStatus;
        updatedAt = now;

        history.add(event);
    }

    // ==============================
    // Validation methods
    // ==============================

    private void requireStaff(Actor actor) {

        if (actor == null || !actor.isStaff()) {
            throw new IllegalArgumentException(
                    "This operation requires IT staff access."
            );
        }
    }

    private void requireOwner(Actor actor) {

        if (actor == null
                || !actor.isStudent()
                || !studentId.equals(actor.id())) {

            throw new IllegalArgumentException(
                    "Only the requesting student "
                            + "can perform this operation."
            );
        }
    }

    private static String requireText(
            String value,
            String fieldName
    ) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " cannot be empty."
            );
        }

        return value.trim();
    }

    private static Instant currentTime() {
        return Instant.now()
                .truncatedTo(ChronoUnit.MILLIS);
    }

    // ==============================
    // Independent copy
    // ==============================

    public Ticket copy() {

        return restore(
                id,
                studentId,
                title,
                description,
                category,
                impact,
                severity,
                priority,
                status,
                assignedTechnicianId,
                resolutionNotes,
                createdAt,
                updatedAt,
                history
        );
    }

    // ==============================
    // Getters
    // ==============================

    public String getId() {
        return id;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public IssueCategory getCategory() {
        return category;
    }

    public Impact getImpact() {
        return impact;
    }

    public Severity getSeverity() {
        return severity;
    }

    public Priority getPriority() {
        return priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public String getAssignedTechnicianId() {
        return assignedTechnicianId;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<TicketEvent> getHistory() {
        return List.copyOf(history);
    }
}