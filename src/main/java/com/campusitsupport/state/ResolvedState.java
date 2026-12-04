package com.campusitsupport.state;

import com.campusitsupport.model.TicketStatus;

public class ResolvedState implements TicketState {

    @Override
    public TicketStatus close() {
        return TicketStatus.CLOSED;
    }

    @Override
    public TicketStatus reopen() {
        return TicketStatus.OPEN;
    }
}