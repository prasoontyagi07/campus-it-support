package com.campusitsupport.strategy;

import com.campusitsupport.model.Priority;
import com.campusitsupport.model.Severity;

public interface PriorityStrategy {

    Priority calculate(Severity severity);
}