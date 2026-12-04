package com.campusitsupport.repository;

import com.campusitsupport.model.*;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MongoTicketMappingTest {
    private final Actor student = new Actor("ST1001", UserRole.STUDENT);
    private final Actor technician = new Actor("IT2001", UserRole.STAFF);

    private Ticket newTicket() {
        return Ticket.create(student, "Wi-Fi issue", "No network access",
                IssueCategory.NETWORK, Impact.CAMPUS_WIDE, Severity.MAJOR, Priority.CRITICAL);
    }

    @Test
    void resolvedTicketRoundTripPreservesAllFieldsAndHistory() {
        Ticket original = newTicket();
        original.assign(technician, technician.id());
        original.resolve(technician, "Network restored");
        Document document = MongoTicketRepository.toDocument(original);
        Ticket restored = MongoTicketRepository.fromDocument(Document.parse(document.toJson()));
        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getStudentId(), restored.getStudentId());
        assertEquals(original.getTitle(), restored.getTitle());
        assertEquals(original.getDescription(), restored.getDescription());
        assertEquals(original.getCategory(), restored.getCategory());
        assertEquals(original.getImpact(), restored.getImpact());
        assertEquals(original.getSeverity(), restored.getSeverity());
        assertEquals(original.getPriority(), restored.getPriority());
        assertEquals(TicketStatus.RESOLVED, restored.getStatus());
        assertEquals(original.getAssignedTechnicianId(), restored.getAssignedTechnicianId());
        assertEquals(original.getResolutionNotes(), restored.getResolutionNotes());
        assertEquals(original.getCreatedAt(), restored.getCreatedAt());
        assertEquals(original.getUpdatedAt(), restored.getUpdatedAt());
        assertEquals(original.getHistory(), restored.getHistory());
        restored.close(student);
        assertEquals(TicketStatus.CLOSED, restored.getStatus());
    }

    @Test
    void reopenedTicketRoundTripPreservesNullsAndPreviousResolution() {
        Ticket original = newTicket();
        original.assign(technician, technician.id());
        original.resolve(technician, "First solution");
        original.reopen(student, "Issue returned");
        Ticket restored = MongoTicketRepository.fromDocument(
                Document.parse(MongoTicketRepository.toDocument(original).toJson()));
        assertEquals(TicketStatus.OPEN, restored.getStatus());
        assertNull(restored.getAssignedTechnicianId());
        assertNull(restored.getResolutionNotes());
        assertNull(restored.getHistory().get(0).previousStatus());
        assertEquals("First solution", restored.getHistory().get(2).note());
        assertEquals(original.getHistory(), restored.getHistory());
    }
}
