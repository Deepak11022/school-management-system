package com.school.management.entity;

import java.util.regex.Pattern;

/**
 * Canonical `period` format preventing inconsistent/duplicate periods.
 * ONE_TIME -> "ONE_TIME"
 * MONTHLY  -> "YYYY-MM"            (e.g. 2026-12)
 * QUARTERLY-> "YYYY-Qn"  n=1..4    (e.g. 2026-Q4)
 * ANNUAL   -> "YYYY"               (e.g. 2026)
 * PER_TERM -> "YYYY-Tn"            (e.g. 2026-T1)  [or school-defined term id "TERM-N"]
 */
public final class FeePeriod {

    public static final String ONE_TIME = "ONE_TIME";
    public static final String PATTERN =
            "ONE_TIME|[0-9]{4}-[0-9]{2}|[0-9]{4}-Q[1-4]|[0-9]{4}|[0-9]{4}-T[0-9]+|TERM-[0-9]+";
    private static final java.util.regex.Pattern COMPILED = Pattern.compile(PATTERN);

    private FeePeriod() {}

    public static boolean isValid(String period) {
        return period != null && COMPILED.matcher(period).matches();
    }

    /** Frequency-aware validation. */
    public static boolean isValidFor(FeeFrequency frequency, String period) {
        if (frequency == null || period == null) return false;
        return switch (frequency) {
            case ONE_TIME -> ONE_TIME.equals(period);
            case MONTHLY -> period.matches("[0-9]{4}-(0[1-9]|1[0-2])");
            case QUARTERLY -> period.matches("[0-9]{4}-Q[1-4]");
            case ANNUAL -> period.matches("[0-9]{4}");
            case PER_TERM -> period.matches("([0-9]{4}-T[0-9]+|TERM-[0-9]+)");
        };
    }
}
