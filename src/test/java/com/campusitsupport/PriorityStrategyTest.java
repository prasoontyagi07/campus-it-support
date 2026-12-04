package com.campusitsupport;

import com.campusitsupport.model.Priority;
import com.campusitsupport.model.Severity;
import com.campusitsupport.strategy.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PriorityStrategyTest {

    private final PriorityStrategy individual =
            new IndividualPriorityStrategy();

    private final PriorityStrategy campus =
            new CampusWidePriorityStrategy();

    @Test
    void individualMinorIssueHasLowPriority() {

        assertEquals(
                Priority.LOW,
                individual.calculate(Severity.MINOR)
        );
    }

    @Test
    void individualMajorIssueHasMediumPriority() {

        assertEquals(
                Priority.MEDIUM,
                individual.calculate(Severity.MAJOR)
        );
    }

    @Test
    void campusMinorIssueHasHighPriority() {

        assertEquals(
                Priority.HIGH,
                campus.calculate(Severity.MINOR)
        );
    }

    @Test
    void campusMajorIssueHasCriticalPriority() {

        assertEquals(
                Priority.CRITICAL,
                campus.calculate(Severity.MAJOR)
        );
    }

    @Test
    void missingSeverityIsRejected() {

        assertThrows(
                NullPointerException.class,
                () -> individual.calculate(null)
        );

        assertThrows(
                NullPointerException.class,
                () -> campus.calculate(null)
        );
    }
}