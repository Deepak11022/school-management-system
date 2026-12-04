package com.school.management.entity;

/**
 * Daily attendance status. Persisted as STRING.
 * Attendance-percentage weights (approved policy):
 *   PRESENT=1, LATE=1, HALF_DAY=0.5, ABSENT=0, EXCUSED=0, ON_LEAVE=0
 */
public enum AttendanceStatus {
    PRESENT(1.0),
    ABSENT(0.0),
    LATE(1.0),
    EXCUSED(0.0),
    HALF_DAY(0.5),
    ON_LEAVE(0.0);

    private final double attendanceWeight;

    AttendanceStatus(double attendanceWeight) {
        this.attendanceWeight = attendanceWeight;
    }

    /** Contribution toward attended count (numerator). */
    public double attendanceWeight() {
        return attendanceWeight;
    }

    /** Whether this status counts in the percentage denominator. */
    public boolean countsTowardTotal() {
        return true;
    }
}
