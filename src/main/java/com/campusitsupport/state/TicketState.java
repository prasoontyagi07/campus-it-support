package com.campusitsupport.state;

import com.campusitsupport.model.TicketStatus;

public interface TicketState {

    default TicketStatus assign() {
        throw new IllegalStateException(
                "Only open tickets can be assigned."
        );
    }

    default TicketStatus resolve() {
        throw new IllegalStateException(
                "Only in-progress tickets can be resolved."
        );
    }

    default TicketStatus close() {
        throw new IllegalStateException(
                "Only resolved tickets can be closed."
        );
    }

    default TicketStatus reopen() {
        throw new IllegalStateException(
                "Only resolved tickets can be reopened."
        );
    }

    static TicketState from(TicketStatus status) {

        return switch (status) {
            case OPEN -> new OpenState();
            case IN_PROGRESS -> new InProgressState();
            case RESOLVED -> new ResolvedState();
            case CLOSED -> new ClosedState();
        };
    }
}