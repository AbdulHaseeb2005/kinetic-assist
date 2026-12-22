package com.kineticassist.backend.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Request lifecycle. Transitions are validated on the server so a request
 * can never jump backwards or skip a step.
 */
public enum RequestStatus {
    PENDING,
    ACCEPTED,
    ON_THE_WAY,
    ARRIVED,
    COMPLETED,
    CANCELLED,
    REJECTED;

    public Set<RequestStatus> allowedNextStatuses() {
        return switch (this) {
            case PENDING -> EnumSet.of(ACCEPTED, CANCELLED, REJECTED);
            case ACCEPTED -> EnumSet.of(ON_THE_WAY, CANCELLED);
            case ON_THE_WAY -> EnumSet.of(ARRIVED, COMPLETED);
            case ARRIVED -> EnumSet.of(COMPLETED);
            case COMPLETED, CANCELLED, REJECTED -> EnumSet.noneOf(RequestStatus.class);
        };
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED || this == REJECTED;
    }
}
