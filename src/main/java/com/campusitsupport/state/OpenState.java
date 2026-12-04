
package com.campusitsupport.state;

import com.campusitsupport.model.TicketStatus;

public class OpenState implements TicketState {

    @Override
    public TicketStatus assign() {
        return TicketStatus.IN_PROGRESS;
    }
}