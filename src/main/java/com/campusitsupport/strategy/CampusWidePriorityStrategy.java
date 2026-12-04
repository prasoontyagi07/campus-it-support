package com.campusitsupport.strategy;

import com.campusitsupport.model.Priority;
import com.campusitsupport.model.Severity;

import java.util.Objects;

public class CampusWidePriorityStrategy
        implements PriorityStrategy {

    @Override
    public Priority calculate(Severity severity) {

        Objects.requireNonNull(severity,
                "Severity is required.");

        return switch (severity) {
            case MINOR -> Priority.HIGH;
            case MAJOR -> Priority.CRITICAL;
        };
    }
}