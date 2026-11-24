package com.lechon.domain;

import static org.junit.jupiter.api.Assertions.*;

import com.lechon.common.ApiException;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class DeliveryRulesTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 24);

    @Test void acceptsTwoDaysAheadWithinWindow() {
        assertDoesNotThrow(() -> DeliveryRules.validate(TODAY.plusDays(2), LocalTime.of(10, 0), TODAY));
    }
    @Test void rejectsTomorrowAndToday() {
        assertThrows(ApiException.class, () -> DeliveryRules.validate(TODAY.plusDays(1), LocalTime.of(10, 0), TODAY));
        assertThrows(ApiException.class, () -> DeliveryRules.validate(TODAY, LocalTime.of(10, 0), TODAY));
    }
    @Test void windowEdgesAreInclusive() {
        assertDoesNotThrow(() -> DeliveryRules.validate(TODAY.plusDays(3), LocalTime.of(5, 0), TODAY));
        assertDoesNotThrow(() -> DeliveryRules.validate(TODAY.plusDays(3), LocalTime.of(21, 0), TODAY));
    }
    @Test void rejectsOutsideWindow() {
        assertThrows(ApiException.class, () -> DeliveryRules.validate(TODAY.plusDays(3), LocalTime.of(4, 59), TODAY));
        assertThrows(ApiException.class, () -> DeliveryRules.validate(TODAY.plusDays(3), LocalTime.of(21, 1), TODAY));
    }
    @Test void rejectsMissingValues() {
        assertThrows(ApiException.class, () -> DeliveryRules.validate(null, LocalTime.of(10, 0), TODAY));
        assertThrows(ApiException.class, () -> DeliveryRules.validate(TODAY.plusDays(3), null, TODAY));
    }
}
