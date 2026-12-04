package com.campusitsupport.repository;

import com.campusitsupport.model.Ticket;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class InMemoryTicketRepository
        implements TicketRepository {

    private final Map<String, Ticket> tickets =
            new LinkedHashMap<>();

    @Override
    public void save(Ticket ticket) {

        Objects.requireNonNull(ticket);

        tickets.put(ticket.getId(), ticket.copy());
    }

    @Override
    public Optional<Ticket> findById(String id) {

        return Optional.ofNullable(tickets.get(id))
                .map(Ticket::copy);
    }

    @Override
    public List<Ticket> findAll() {

        List<Ticket> result = new ArrayList<>();

        for (Ticket ticket : tickets.values()) {
            result.add(ticket.copy());
        }

        return result;
    }
}