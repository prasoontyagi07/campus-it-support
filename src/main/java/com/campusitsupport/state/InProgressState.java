package com.campusitsupport.state;

import com.campusitsupport.model.TicketStatus;

public class InProgressState implements TicketState {

    @Override
    public TicketStatus resolve() {
        return TicketStatus.RESOLVED;
    }
}
