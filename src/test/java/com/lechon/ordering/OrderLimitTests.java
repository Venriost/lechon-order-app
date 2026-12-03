package com.lechon.ordering;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import static org.assertj.core.api.Assertions.assertThat;

/** Admin-editable ordering limits: how far ahead a delivery can be booked, and units per customer per delivery date. */
class OrderLimitTests extends ApiTestSupport {

    private String categoryWithDailyCap(int perDay) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("name", unique("Lechon"));
        body.put("maxUnitsPerCustomerPerDay", perDay);
        return post("/api/admin/categories", admin(), body, 201).get("id").textValue();
    }

    @Test void defaultAdvanceLimitIsThreeMonths() throws Exception {
        Customer c = approvedCustomer();
        assertThat(get("/api/settings", c.token(), 200).get("maxAdvanceMonths").intValue()).isEqualTo(3);
        String prod = product(category(unique("Cat"), null), unique("P"), "100.00");
        placeOrder(c, "CASH_ON_DELIVERY", 24 * 60, 201, item(prod, null, 1));              // about 2 months ahead
        JsonNode tooFar = placeOrder(c, "CASH_ON_DELIVERY", 24 * 130, 400, item(prod, null, 1)); // about 4 months ahead
        assertThat(tooFar.get("message").textValue()).contains("3 months");
    }

    @Test void adminCanChangeTheAdvanceLimitAndCustomersCannot() throws Exception {
        Customer c = approvedCustomer();
        put("/api/admin/settings", c.token(), Map.of("maxAdvanceMonths", 1), 403);
        put("/api/admin/settings", admin(), Map.of("maxAdvanceMonths", 0), 400);
        put("/api/admin/settings", admin(), Map.of("maxAdvanceMonths", 25), 400);
        String prod = product(category(unique("Cat"), null), unique("P"), "100.00");
        try {
            put("/api/admin/settings", admin(), Map.of("maxAdvanceMonths", 1), 200);
            assertThat(get("/api/settings", c.token(), 200).get("maxAdvanceMonths").intValue()).isEqualTo(1);
            placeOrder(c, "CASH_ON_DELIVERY", 24 * 60, 400, item(prod, null, 1));  // 2 months is now too far
            placeOrder(c, "CASH_ON_DELIVERY", 24 * 10, 201, item(prod, null, 1));
        } finally {
            put("/api/admin/settings", admin(), Map.of("maxAdvanceMonths", 3), 200);
        }
    }

    @Test void dailyCapIsPerCustomerPerDeliveryDateAcrossOrders() throws Exception {
        Customer a = approvedCustomer();
        Customer b = approvedCustomer();
        String prod = product(categoryWithDailyCap(5), unique("Lechon"), "3000.00");

        placeOrder(a, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 3));
        JsonNode blocked = placeOrder(a, "CASH_ON_DELIVERY", 72, 400, item(prod, null, 3)); // 3 + 3 > 5 on the same date
        assertThat(blocked.get("message").textValue()).contains("5").contains("per delivery date");
        placeOrder(a, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 2));                    // exactly 5 is allowed
        placeOrder(a, "CASH_ON_DELIVERY", 24 * 10, 201, item(prod, null, 5));               // another date is separate
        placeOrder(b, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 5));                    // another customer is separate
    }

    @Test void cancellingAnOrderFreesItsDailySlots() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(categoryWithDailyCap(5), unique("Lechon"), "3000.00");
        String first = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 5)).get("id").textValue();
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(prod, null, 1));
        patch("/api/orders/" + first + "/cancel", c.token(), null, 200);
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 5));
    }

    @Test void categoriesWithoutADailyCapAreNotLimited() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Drinks"), null), unique("Soda"), "20.00");
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 50));
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 50));
    }
}
