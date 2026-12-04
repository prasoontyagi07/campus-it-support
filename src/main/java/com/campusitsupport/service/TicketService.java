package com.campusitsupport.service;

import com.campusitsupport.model.*;
import com.campusitsupport.repository.TicketRepository;
import com.campusitsupport.strategy.*;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class TicketService {

    private final TicketRepository repository;

    private final Map<Impact, PriorityStrategy> strategies =
            Map.of(
                Impact.INDIVIDUAL,
                new IndividualPriorityStrategy(),

                Impact.CAMPUS_WIDE,
                new CampusWidePriorityStrategy()
            );

    // Constructor dependency injection

    public TicketService(TicketRepository repository) {

        this.repository = Objects.requireNonNull(
                repository,
                "Ticket repository is required."
        );
    }

    // Calculate automatic ticket priority


    public Priority calculatePriority(
            Impact impact,
            Severity severity
    ) {

        if (impact == null || severity == null) {
            throw new IllegalArgumentException(
                    "Impact and severity are required."
            );
        }

        PriorityStrategy strategy = strategies.get(impact);

        return strategy.calculate(severity);
    }


    // F1 - Submit support ticket

    public Ticket submit(
            Actor actor,
            String title,
            String description,
            IssueCategory category,
            Impact impact,
            Severity severity
    ) {

        requireStudent(actor);

        if (category == null) {
            throw new IllegalArgumentException(
                    "Issue category is required."
            );
        }

        Priority priority = calculatePriority(
                impact,
                severity
        );

        Ticket ticket = Ticket.create(
                actor,
                title,
                description,
                category,
                impact,
                severity,
                priority
        );

        repository.save(ticket);

        return ticket;
    }

    // F2 - Assign support ticket

    public Ticket assign(
            Actor actor,
            String ticketId,
            String technicianId
    ) {

        requireStaff(actor);

        Ticket ticket = requireTicket(ticketId);

        ticket.assign(actor, technicianId);

        repository.save(ticket);

        return ticket;
    }

    // F3 - Resolve support ticket

    public Ticket resolve(
            Actor actor,
            String ticketId,
            String notes
    ) {

        requireStaff(actor);

        Ticket ticket = requireTicket(ticketId);

        ticket.resolve(actor, notes);

        repository.save(ticket);

        return ticket;
    }

    // F4 - Close support ticket


    public Ticket close(
            Actor actor,
            String ticketId
    ) {

        requireStudent(actor);

        Ticket ticket = requireTicket(ticketId);

        ticket.close(actor);

        repository.save(ticket);

        return ticket;
    }

    // F5 - Reopen support ticket

    public Ticket reopen(
            Actor actor,
            String ticketId,
            String reason
    ) {

        requireStudent(actor);

        Ticket ticket = requireTicket(ticketId);

        ticket.reopen(actor, reason);

        repository.save(ticket);

        return ticket;
    }

    // Find a specific ticket

    public Ticket find(
            Actor actor,
            String ticketId
    ) {

        Objects.requireNonNull(actor);

        Ticket ticket = requireTicket(ticketId);

        if (!canView(actor, ticket)) {
            throw new IllegalArgumentException(
                    "You do not have access to this ticket."
            );
        }

        return ticket;
    }

    // List visible tickets

    public List<Ticket> list(Actor actor) {

        Objects.requireNonNull(actor);

        return repository.findAll()
                .stream()
                .filter(ticket -> canView(actor, ticket))
                .sorted(
                    Comparator.comparing(
                        Ticket::getUpdatedAt
                    ).reversed()
                    .thenComparing(Ticket::getId)
                )
                .toList();
    }


    // Filter tickets by status

    public List<Ticket> listByStatus(
            Actor actor,
            TicketStatus status
    ) {

        Objects.requireNonNull(status);

        return list(actor)
                .stream()
                .filter(ticket -> ticket.getStatus() == status)
                .toList();
    }

    // Search tickets


    public List<Ticket> search(
            Actor actor,
            String query
    ) {

        if (query == null || query.isBlank()) {
            return list(actor);
        }

        String keyword = query.trim()
                .toLowerCase(java.util.Locale.ROOT);

        return list(actor)
                .stream()
                .filter(ticket ->
                    contains(ticket.getId(), keyword)
                    || contains(ticket.getTitle(), keyword)
                    || contains(ticket.getDescription(), keyword)
                    || contains(ticket.getStudentId(), keyword)
                    || contains(
                        ticket.getAssignedTechnicianId(),
                        keyword
                    )
                )
                .toList();
    }

    // ========================================
    // Ticket history
    // ========================================

    public List<TicketEvent> history(
            Actor actor,
            String ticketId
    ) {

        return find(actor, ticketId).getHistory();
    }

    // ========================================
    // Private helper methods
    // ========================================

    private Ticket requireTicket(String ticketId) {

        if (ticketId == null || ticketId.isBlank()) {
            throw new IllegalArgumentException(
                    "Ticket ID is required."
            );
        }

        return repository.findById(ticketId.trim())
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "Support ticket not found."
                    )
                );
    }

    private boolean canView(
            Actor actor,
            Ticket ticket
    ) {

        return actor.isStaff()
                || (
                    actor.isStudent()
                    && actor.id().equals(ticket.getStudentId())
                );
    }

    private void requireStudent(Actor actor) {

        if (actor == null || !actor.isStudent()) {
            throw new IllegalArgumentException(
                    "This operation requires student access."
            );
        }
    }

    private void requireStaff(Actor actor) {

        if (actor == null || !actor.isStaff()) {
            throw new IllegalArgumentException(
                    "This operation requires IT staff access."
            );
        }
    }

    private boolean contains(
            String value,
            String keyword
    ) {

        return value != null
                && value.toLowerCase(java.util.Locale.ROOT)
                        .contains(keyword);
    }
}