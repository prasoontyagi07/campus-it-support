package com.campusitsupport.model;

public record Actor(String id, UserRole role) {

    public Actor {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "User ID cannot be empty."
            );
        }

        if (role == null) {
            throw new IllegalArgumentException(
                    "User role is required."
            );
        }

        id = id.trim();
    }

    public boolean isStudent() {
        return role == UserRole.STUDENT;
    }

    public boolean isStaff() {
        return role == UserRole.STAFF;
    }
}
