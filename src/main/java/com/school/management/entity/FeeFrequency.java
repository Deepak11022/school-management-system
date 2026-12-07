package com.school.management.entity;

/**
 * Recurring fee period frequency. The `period` string format is validated
 * separately (see FeePeriod). Approved set.
 */
public enum FeeFrequency {
    ONE_TIME, MONTHLY, QUARTERLY, ANNUAL, PER_TERM
}
