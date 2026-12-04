package com.campusitsupport;

import com.campusitsupport.model.*;
import com.campusitsupport.repository.InMemoryTicketRepository;
import com.campusitsupport.service.TicketService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TicketServiceTest {

    private TicketService service;

    private Actor student;
    private Actor otherStudent;
    private Actor technician;
    private Actor otherTechnician;

    @BeforeEach
    void setUp() {

        service = new TicketService(
                new InMemoryTicketRepository()
        );

        student = new Actor("ST1001", UserRole.STUDENT);

        otherStudent = new Actor("ST1002", UserRole.STUDENT);

        technician = new Actor("IT2001", UserRole.STAFF);

        otherTechnician = new Actor("IT2002", UserRole.STAFF);
    }

    // Helper: create a valid ticket

    private Ticket createTicket() {

        return service.submit(
                student,
                "Campus Wi-Fi issue",
                "Unable to connect to campus Wi-Fi",
                IssueCategory.NETWORK,
                Impact.CAMPUS_WIDE,
                Severity.MAJOR
        );
    }

    // Helper: create a resolved ticket

    private Ticket createResolvedTicket() {

        Ticket ticket = createTicket();

        service.assign(
                technician,
                ticket.getId(),
                technician.id()
        );

        return service.resolve(
                technician,
                ticket.getId(),
                "Network configuration corrected."
        );
    }

    @Test
    void submitValidTicket() {

        Ticket ticket = createTicket();

        assertNotNull(ticket.getId());
        assertEquals(TicketStatus.OPEN, ticket.getStatus());
        assertEquals(Priority.CRITICAL, ticket.getPriority());
        assertEquals(student.id(), ticket.getStudentId());
        assertEquals(1, ticket.getHistory().size());

        assertEquals(
                ticket.getId(),
                service.find(student, ticket.getId()).getId()
        );
    }

    @Test
    void rejectBlankTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.submit(
                        student,
                        " ",
                        "Test description",
                        IssueCategory.NETWORK,
                        Impact.INDIVIDUAL,
                        Severity.MINOR
                )
        );

        assertTrue(service.list(student).isEmpty());
    }

    @Test
    void assignOpenTicket() {

        Ticket ticket = createTicket();

        Ticket assigned = service.assign(
                technician,
                ticket.getId(),
                technician.id()
        );

        assertEquals(
                TicketStatus.IN_PROGRESS,
                assigned.getStatus()
        );

        assertEquals(
                technician.id(),
                assigned.getAssignedTechnicianId()
        );

        assertEquals(2, assigned.getHistory().size());
    }

    @Test
    void rejectDuplicateAssignment() {

        Ticket ticket = createTicket();

        service.assign(
                technician,
                ticket.getId(),
                technician.id()
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.assign(
                        technician,
                        ticket.getId(),
                        otherTechnician.id()
                )
        );

        Ticket stored = service.find(
                technician, ticket.getId()
        );

        assertEquals(
                technician.id(),
                stored.getAssignedTechnicianId()
        );

        assertEquals(2, stored.getHistory().size());
    }

    @Test
    void rejectResolvingOpenTicket() {

        Ticket ticket = createTicket();

        assertThrows(
                IllegalStateException.class,
                () -> service.resolve(
                        technician,
                        ticket.getId(),
                        "Fixed"
                )
        );

        assertEquals(
                TicketStatus.OPEN,
                service.find(
                    student, ticket.getId()
                ).getStatus()
        );
    }

    @Test
    void resolveAssignedTicket() {

        Ticket ticket = createResolvedTicket();

        assertEquals(
                TicketStatus.RESOLVED,
                ticket.getStatus()
        );

        assertEquals(
                "Network configuration corrected.",
                ticket.getResolutionNotes()
        );

        assertEquals(3, ticket.getHistory().size());
    }

    @Test
    void rejectBlankResolutionNotes() {

        Ticket ticket = createTicket();

        service.assign(
                technician,
                ticket.getId(),
                technician.id()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.resolve(
                        technician,
                        ticket.getId(),
                        " "
                )
        );

        Ticket stored = service.find(
                technician, ticket.getId()
        );

        assertEquals(
                TicketStatus.IN_PROGRESS,
                stored.getStatus()
        );

        assertNull(stored.getResolutionNotes());
    }

    @Test
    void rejectWrongTechnician() {

        Ticket ticket = createTicket();

        service.assign(
                technician,
                ticket.getId(),
                technician.id()
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.resolve(
                        otherTechnician,
                        ticket.getId(),
                        "Fixed"
                )
        );
    }

    @Test
    void closeResolvedTicket() {

        Ticket ticket = createResolvedTicket();

        Ticket closed = service.close(
                student,
                ticket.getId()
        );

        assertEquals(
                TicketStatus.CLOSED,
                closed.getStatus()
        );

        assertEquals(4, closed.getHistory().size());
    }

    @Test
    void rejectClosingUnresolvedTicket() {

        Ticket ticket = createTicket();

        assertThrows(
                IllegalStateException.class,
                () -> service.close(
                        student,
                        ticket.getId()
                )
        );
    }

    @Test
    void reopenResolvedTicket() {

        Ticket ticket = createResolvedTicket();

        Ticket reopened = service.reopen(
                student,
                ticket.getId(),
                "The network issue still exists."
        );

        assertEquals(
                TicketStatus.OPEN,
                reopened.getStatus()
        );

        assertNull(reopened.getAssignedTechnicianId());
        assertNull(reopened.getResolutionNotes());

        assertEquals(4, reopened.getHistory().size());

        assertEquals(
                "REOPENED",
                reopened.getHistory().get(3).action()
        );

        assertEquals(
                "Network configuration corrected.",
                reopened.getHistory().get(2).note()
        );
    }

    @Test
    void rejectOtherStudentReopeningTicket() {

        Ticket ticket = createResolvedTicket();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.reopen(
                        otherStudent,
                        ticket.getId(),
                        "Issue exists"
                )
        );
    }

    @Test
    void rejectReopeningClosedTicket() {

        Ticket ticket = createResolvedTicket();

        service.close(student, ticket.getId());

        assertThrows(
                IllegalStateException.class,
                () -> service.reopen(
                        student,
                        ticket.getId(),
                        "Issue returned"
                )
        );
    }

    @Test
    void studentsCanOnlyViewTheirOwnTickets() {

        Ticket ticket = createTicket();

        assertEquals(1, service.list(student).size());
        assertEquals(1, service.list(technician).size());
        assertTrue(service.list(otherStudent).isEmpty());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.find(
                        otherStudent,
                        ticket.getId()
                )
        );
    }

    @Test
    void searchAndFilterTickets() {

        createTicket();

        assertEquals(
                1,
                service.search(student, "wi-fi").size()
        );

        assertTrue(
                service.search(student, "printer").isEmpty()
        );

        assertEquals(
                1,
                service.listByStatus(
                    student, TicketStatus.OPEN
                ).size()
        );

        assertTrue(
                service.listByStatus(
                    student, TicketStatus.CLOSED
                ).isEmpty()
        );
    }

    @Test
    void rejectStudentAssigningTicket() {

        Ticket ticket = createTicket();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.assign(
                        student,
                        ticket.getId(),
                        technician.id()
                )
        );
    }

    @Test
    void repositoryProtectsStoredTicket() {

        InMemoryTicketRepository repository =
                new InMemoryTicketRepository();

        Ticket ticket = createTicket();

        repository.save(ticket);

        Ticket retrieved = repository
                .findById(ticket.getId())
                .orElseThrow();

        retrieved.assign(technician, technician.id());

        Ticket stored = repository
                .findById(ticket.getId())
                .orElseThrow();

        assertEquals(
                TicketStatus.OPEN,
                stored.getStatus()
        );
    }
}