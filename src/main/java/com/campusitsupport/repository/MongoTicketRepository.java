package com.campusitsupport.repository;

import com.campusitsupport.model.*;
import com.mongodb.MongoException;
import com.mongodb.WriteConcern;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.mongodb.client.model.Filters.eq;

/** Persists each ticket and its history as one MongoDB document. */
public final class MongoTicketRepository implements TicketRepository {
    private final MongoCollection<Document> tickets;

    public MongoTicketRepository(MongoDatabase database) {
        tickets = Objects.requireNonNull(database).getCollection("tickets")
                .withWriteConcern(WriteConcern.MAJORITY);
    }

    @Override
    public void save(Ticket ticket) {
        Objects.requireNonNull(ticket);
        try {
            tickets.replaceOne(eq("_id", ticket.getId()), toDocument(ticket),
                    new ReplaceOptions().upsert(true));
        } catch (MongoException ex) {
            throw storageError("save ticket", ex);
        }
    }

    @Override
    public Optional<Ticket> findById(String id) {
        try {
            return Optional.ofNullable(tickets.find(eq("_id", id)).first())
                    .map(MongoTicketRepository::fromDocument);
        } catch (MongoException ex) {
            throw storageError("retrieve ticket", ex);
        }
    }

    @Override
    public List<Ticket> findAll() {
        try {
            List<Ticket> result = new ArrayList<>();
            for (Document document : tickets.find()) {
                result.add(fromDocument(document));
            }
            return result;
        } catch (MongoException ex) {
            throw storageError("load tickets", ex);
        }
    }

    // Package-private mapping methods can be tested without a running database.
    static Document toDocument(Ticket t) {
        List<Document> history = t.getHistory().stream().map(e ->
                new Document("timestamp", Date.from(e.timestamp()))
                        .append("action", e.action())
                        .append("actorId", e.actorId())
                        .append("previousStatus", e.previousStatus() == null ? null : e.previousStatus().name())
                        .append("newStatus", e.newStatus().name())
                        .append("note", e.note())).toList();

        return new Document("_id", t.getId())
                .append("studentId", t.getStudentId())
                .append("title", t.getTitle())
                .append("description", t.getDescription())
                .append("category", t.getCategory().name())
                .append("impact", t.getImpact().name())
                .append("severity", t.getSeverity().name())
                .append("priority", t.getPriority().name())
                .append("status", t.getStatus().name())
                .append("assignedTechnicianId", t.getAssignedTechnicianId())
                .append("resolutionNotes", t.getResolutionNotes())
                .append("createdAt", Date.from(t.getCreatedAt()))
                .append("updatedAt", Date.from(t.getUpdatedAt()))
                .append("history", history);
    }

    static Ticket fromDocument(Document d) {
        List<TicketEvent> history = new ArrayList<>();
        for (Document e : d.getList("history", Document.class)) {
            String previous = e.getString("previousStatus");
            history.add(new TicketEvent(e.getDate("timestamp").toInstant(),
                    e.getString("action"), e.getString("actorId"),
                    previous == null ? null : TicketStatus.valueOf(previous),
                    TicketStatus.valueOf(e.getString("newStatus")), e.getString("note")));
        }
        return Ticket.restore(d.getString("_id"), d.getString("studentId"),
                d.getString("title"), d.getString("description"),
                IssueCategory.valueOf(d.getString("category")),
                Impact.valueOf(d.getString("impact")),
                Severity.valueOf(d.getString("severity")),
                Priority.valueOf(d.getString("priority")),
                TicketStatus.valueOf(d.getString("status")),
                d.getString("assignedTechnicianId"), d.getString("resolutionNotes"),
                d.getDate("createdAt").toInstant(), d.getDate("updatedAt").toInstant(), history);
    }

    private static IllegalStateException storageError(String action, MongoException ex) {
        return new IllegalStateException("Could not " + action + " in MongoDB ("
                + ex.getClass().getSimpleName() + "). Check your connection and refresh before retrying.");
    }
}
