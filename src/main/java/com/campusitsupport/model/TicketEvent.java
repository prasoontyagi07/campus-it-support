package com.campusitsupport.model;

import java.time.Instant;
import java.util.Objects;

public record TicketEvent(
        Instant timestamp,
        String action,
        String actorId,
        TicketStatus previousStatus,
        TicketStatus newStatus,
        String note
) {

    public TicketEvent {
        Objects.requireNonNull(timestamp);
        Objects.requireNonNull(action);
        Objects.requireNonNull(actorId);
        Objects.requireNonNull(newStatus);
        Objects.requireNonNull(note);
    }
}