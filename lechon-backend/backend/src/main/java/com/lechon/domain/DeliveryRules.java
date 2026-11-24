package com.lechon.domain;

import com.lechon.common.ApiException;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Scheduling rules (YES-8/13/24): at least 2 calendar days' notice and a 5:00 AM to 9:00 PM window.
 * Mirrored by the DB trigger/CHECK constraint and by the order form. "Today" is the business timezone's date.
 */
public final class DeliveryRules {
    public static final int MIN_NOTICE_DAYS = 2;
    public static final LocalTime OPENS = LocalTime.of(5, 0);
    public static final LocalTime CLOSES = LocalTime.of(21, 0);

    private DeliveryRules() {}

    public static void validate(LocalDate date, LocalTime time, LocalDate today) {
        validateDate(date, today);
        validateTime(time);
    }

    public static void validateDate(LocalDate date, LocalDate today) {
        if (date == null) throw ApiException.unprocessable("Delivery date is required");
        if (date.isBefore(today.plusDays(MIN_NOTICE_DAYS)))
            throw ApiException.unprocessable("Delivery requires at least 2 days notice");
    }

    public static void validateTime(LocalTime time) {
        if (time == null) throw ApiException.unprocessable("Delivery time is required");
        if (time.isBefore(OPENS) || time.isAfter(CLOSES))
            throw ApiException.unprocessable("Delivery time must be between 5:00 AM and 9:00 PM");
    }
}
