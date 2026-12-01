package com.lechon.ordering;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import com.lechon.ordering.config.AppConfig;
import com.lechon.ordering.entity.Order;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import static org.assertj.core.api.Assertions.assertThat;

class OrderTests extends ApiTestSupport {

    private static void assertMoney(JsonNode node, String expected) {
        assertThat(node.decimalValue()).isEqualByComparingTo(new BigDecimal(expected));
    }

    @Test void orderWithMultipleProductsCalculatesSubtotalFeeAndTotalOnTheServer() throws Exception {
        Customer c = approvedCustomer();
        String cat = category(unique("Cat"), null);
        String a = product(cat, unique("A"), "250.00");
        String b = product(category(unique("Other"), null), unique("B"), "100.50");
        JsonNode order = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(a, null, 2), item(b, null, 1));
        assertMoney(order.get("subtotal"), "600.50");
        assertMoney(order.get("deliveryFee"), "100.00");
        assertMoney(order.get("total"), "700.50");
        assertThat(order.get("items")).hasSize(2);
        assertThat(order.get("status").textValue()).isEqualTo("PENDING");
        assertThat(order.get("statusHistory")).hasSize(1);
    }

    @Test void deliveryFeeIsOncePerOrderRegardlessOfItemCountOrDistance() throws Exception {
        Customer c = approvedCustomer();
        String cat = category(unique("Cat"), null);
        String a = product(cat, unique("A"), "10.00");
        String b = product(cat, unique("B"), "10.00");
        String d = product(cat, unique("D"), "10.00");
        JsonNode one = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(a, null, 1));
        JsonNode many = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(a, null, 7), item(b, null, 3), item(d, null, 5));
        assertMoney(one.get("deliveryFee"), "100.00");
        assertMoney(many.get("deliveryFee"), "100.00");
        assertMoney(many.get("total"), "250.00"); // 15 units * 10 + 100

        // A far-away address costs the same.
        String far = post("/api/addresses", c.token(), Map.of("fullAddress", "Far away", "latitude", "-33.8688", "longitude", "151.2093"), 201).get("id").textValue();
        JsonNode remote = post("/api/orders", c.token(), orderBody(far, "CASH_ON_DELIVERY", 72, List.of(item(a, null, 1))), 201);
        assertMoney(remote.get("deliveryFee"), "100.00");
    }

    @Test void clientSuppliedPricesAndTotalsCannotOverrideServerCalculations() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "500.00");
        Map<String, Object> tampered = item(prod, null, 2);
        tampered.put("unitPrice", "1.00");
        tampered.put("lineSubtotal", "2.00");
        Map<String, Object> body = orderBody(savedAddress(c.token()), "CASH_ON_DELIVERY", 72, List.of(tampered));
        body.put("subtotal", "2.00");
        body.put("deliveryFee", "0.00");
        body.put("total", "2.00");
        body.put("status", "DELIVERED");
        JsonNode order = post("/api/orders", c.token(), body, 201);
        assertMoney(order.get("subtotal"), "1000.00");
        assertMoney(order.get("items").get(0).get("unitPrice"), "500.00");
        assertMoney(order.get("deliveryFee"), "100.00");
        assertMoney(order.get("total"), "1100.00");
        assertThat(order.get("status").textValue()).isEqualTo("PENDING");
        assertThat(order.get("paymentStatus").textValue()).isEqualTo("UNPAID");
    }

    @Test void fiveLechonUnitsAcrossVariantsIsAcceptedAndSixIsRejected() throws Exception {
        Customer c = approvedCustomer();
        String lechon = category(unique("Lechon"), 5);
        String prod = product(lechon, unique("Lechon"), null);
        String small = variant(prod, "Small", "3000.00");
        String large = variant(prod, "Large", "6000.00");
        JsonNode ok = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, small, 3), item(prod, large, 2));
        assertMoney(ok.get("subtotal"), "21000.00");
        JsonNode rejected = placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(prod, small, 4), item(prod, large, 2));
        assertThat(rejected.get("message").textValue()).contains("5");
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(prod, small, 6));
    }

    @Test void limitIsPerOrderNotPerCustomerOrDay() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Lechon"), 5), unique("Lechon"), "1000.00");
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 5));
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 5));
    }

    @Test void nonLechonProductsDoNotCountTowardTheLechonLimit() throws Exception {
        Customer c = approvedCustomer();
        String lechon = product(category(unique("Lechon"), 5), unique("Lechon"), "1000.00");
        String tray = product(category(unique("Trays"), null), unique("Tray"), "300.00");
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(lechon, null, 5), item(tray, null, 3));
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(tray, null, 20));
    }

    @Test void deliveryMustBeAtLeast48HoursAway() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        placeOrder(c, "CASH_ON_DELIVERY", 24, 400, item(prod, null, 1));
        placeOrder(c, "CASH_ON_DELIVERY", 47, 400, item(prod, null, 1));
        placeOrder(c, "CASH_ON_DELIVERY", -5, 400, item(prod, null, 1));
        placeOrder(c, "CASH_ON_DELIVERY", 49, 201, item(prod, null, 1));
    }

    @Test void failedOrderLeavesNothingBehind() throws Exception {
        Customer c = approvedCustomer();
        String lechon = product(category(unique("Lechon"), 5), unique("Lechon"), "100.00");
        String ok = product(category(unique("Cat"), null), unique("P"), "10.00");
        long before = get("/api/orders", c.token(), 200).get("totalElements").longValue();
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(ok, null, 1), item(lechon, null, 6));
        assertThat(get("/api/orders", c.token(), 200).get("totalElements").longValue()).isEqualTo(before);
    }

    @Test void emptyItemsMissingAddressAndBothAddressesAreRejected() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        String addr = savedAddress(c.token());
        post("/api/orders", c.token(), orderBody(addr, "CASH_ON_DELIVERY", 72, List.of()), 400);
        Map<String, Object> none = orderBody(null, "CASH_ON_DELIVERY", 72, List.of(item(prod, null, 1)));
        post("/api/orders", c.token(), none, 400);
        Map<String, Object> both = orderBody(addr, "CASH_ON_DELIVERY", 72, List.of(item(prod, null, 1)));
        both.put("newAddress", address());
        post("/api/orders", c.token(), both, 400);
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(prod, null, 0));
    }

    @Test void orderCanUseANewInlineAddressWhichIsAlsoSaved() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        Map<String, Object> body = orderBody(null, "CASH_ON_DELIVERY", 72, List.of(item(prod, null, 1)));
        body.put("newAddress", address());
        JsonNode order = post("/api/orders", c.token(), body, 201);
        assertThat(order.get("delivery").get("address").textValue()).isEqualTo("1 Test Street, Manila");
        assertThat(get("/api/addresses", c.token(), 200).get("totalElements").longValue()).isEqualTo(1);
    }

    @Test void orderCannotUseAnotherCustomersAddress() throws Exception {
        Customer a = approvedCustomer();
        Customer b = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        String aAddress = savedAddress(a.token());
        post("/api/orders", b.token(), orderBody(aAddress, "CASH_ON_DELIVERY", 72, List.of(item(prod, null, 1))), 404);
    }

    @Test void customerCannotAccessAnotherCustomersOrder() throws Exception {
        Customer a = approvedCustomer();
        Customer b = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        String orderId = placeOrder(a, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 1)).get("id").textValue();
        get("/api/orders/" + orderId, b.token(), 404);
        patch("/api/orders/" + orderId + "/cancel", b.token(), null, 404);
        get("/api/orders/" + orderId, a.token(), 200);
    }

    @Test void customerCanCancelWhenAtLeast24HoursRemain() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        String id = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 1)).get("id").textValue();
        JsonNode cancelled = patch("/api/orders/" + id + "/cancel", c.token(), null, 200);
        assertThat(cancelled.get("status").textValue()).isEqualTo("CANCELLED");
        assertThat(cancelled.get("statusHistory")).hasSize(2);
        assertThat(cancelled.get("items")).hasSize(1); // nothing is deleted
        patch("/api/orders/" + id + "/cancel", c.token(), null, 409); // already cancelled
    }

    @Test void customerCannotCancelWhenFewerThan24HoursRemain() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        String id = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 1)).get("id").textValue();
        moveDelivery(id, 10);
        JsonNode error = patch("/api/orders/" + id + "/cancel", c.token(), null, 409);
        assertThat(error.get("message").textValue()).contains("24");
        assertThat(get("/api/orders/" + id, c.token(), 200).get("status").textValue()).isEqualTo("PENDING");
    }

    @Test void customerCannotCancelOnceOrderIsBeingPrepared() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        String id = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 1)).get("id").textValue();
        patch("/api/admin/orders/" + id + "/status", admin(), Map.of("status", "CONFIRMED"), 200);
        patch("/api/admin/orders/" + id + "/status", admin(), Map.of("status", "PREPARING"), 200);
        patch("/api/orders/" + id + "/cancel", c.token(), null, 409);
    }

    @Test void adminFollowsValidStatusTransitionsAndInvalidOnesAreRejected() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        String id = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 1)).get("id").textValue();
        String url = "/api/admin/orders/" + id + "/status";

        patch(url, admin(), Map.of("status", "DELIVERED"), 409);
        patch(url, admin(), Map.of("status", "PREPARING"), 409);
        patch(url, admin(), Map.of("status", "PENDING"), 409);
        patch(url, admin(), Map.of("status", "NOT_A_STATUS"), 400);

        for (String next : List.of("CONFIRMED", "PREPARING", "READY_FOR_DELIVERY", "OUT_FOR_DELIVERY", "DELIVERED"))
            assertThat(patch(url, admin(), Map.of("status", next), 200).get("status").textValue()).isEqualTo(next);
        JsonNode done = get("/api/admin/orders/" + id, admin(), 200);
        assertThat(done.get("statusHistory")).hasSize(6);
        patch(url, admin(), Map.of("status", "CANCELLED"), 409);   // terminal
        patch(url, admin(), Map.of("status", "CONFIRMED"), 409);
    }

    @Test void customerCannotChangeOrderStatusDirectly() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        String id = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 1)).get("id").textValue();
        patch("/api/admin/orders/" + id + "/status", c.token(), Map.of("status", "CONFIRMED"), 403);
    }

    @Test void adminCanViewAllOrdersWithDeliveryDetails() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        String id = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 1)).get("id").textValue();
        JsonNode detail = get("/api/admin/orders/" + id, admin(), 200);
        assertThat(detail.get("customerEmail").textValue()).isEqualTo(c.email());
        assertThat(detail.get("delivery").get("latitude").decimalValue()).isEqualByComparingTo("14.5995");
        assertThat(get("/api/admin/orders?status=PENDING&size=100", admin(), 200).get("content").toString()).contains(id);
    }

    // ---- addresses and delivery snapshots ----

    @Test void customerCanSaveMultipleAddresses() throws Exception {
        Customer c = newCustomer();
        savedAddress(c.token());
        savedAddress(c.token());
        assertThat(get("/api/addresses", c.token(), 200).get("totalElements").longValue()).isEqualTo(2);
    }

    @Test void invalidGpsCoordinatesAreRejected() throws Exception {
        Customer c = newCustomer();
        post("/api/addresses", c.token(), Map.of("fullAddress", "x", "latitude", "91", "longitude", "120"), 400);
        post("/api/addresses", c.token(), Map.of("fullAddress", "x", "latitude", "-90.5", "longitude", "120"), 400);
        post("/api/addresses", c.token(), Map.of("fullAddress", "x", "latitude", "14", "longitude", "181"), 400);
        post("/api/addresses", c.token(), Map.of("fullAddress", "x", "latitude", "14", "longitude", "-180.1"), 400);
        post("/api/addresses", c.token(), Map.of("fullAddress", "x", "latitude", "90", "longitude", "-180"), 201);
        String id = savedAddress(c.token());
        put("/api/addresses/" + id, c.token(), Map.of("fullAddress", "x", "latitude", "95", "longitude", "120"), 400);
    }

    @Test void editingOrDeletingASavedAddressDoesNotChangeExistingOrders() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        String addr = savedAddress(c.token());
        String id = post("/api/orders", c.token(), orderBody(addr, "CASH_ON_DELIVERY", 72, List.of(item(prod, null, 1))), 201).get("id").textValue();

        put("/api/addresses/" + addr, c.token(), Map.of("label", "Moved", "fullAddress", "Somewhere else", "latitude", "10.0", "longitude", "123.0"), 200);
        JsonNode delivery = get("/api/orders/" + id, c.token(), 200).get("delivery");
        assertThat(delivery.get("address").textValue()).isEqualTo("1 Test Street, Manila");
        assertThat(delivery.get("latitude").decimalValue()).isEqualByComparingTo("14.5995");

        // While the order is still in progress the address cannot be deleted.
        delete("/api/addresses/" + addr, c.token(), 409);
        patch("/api/orders/" + id + "/cancel", c.token(), null, 200);
        delete("/api/addresses/" + addr, c.token(), 204);
        assertThat(get("/api/orders/" + id, c.token(), 200).get("delivery").get("address").textValue()).isEqualTo("1 Test Street, Manila");
    }

    // ---- edge cases ----

    @Test void productWhoseVariantsAreAllDeactivatedIsOrderedAtItsOwnPrice() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "120.00");
        String small = variant(prod, "Small", "50.00");
        delete("/api/admin/products/" + prod + "/variants/" + small, admin(), 204);
        // The customer-facing product page now shows no variants, so the order must work without one.
        JsonNode order = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 1));
        assertMoney(order.get("subtotal"), "120.00");
        // Asking for the deactivated variant is still rejected.
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(prod, small, 1));
    }

    @Test void quantityIsLimitedToOneHundredPerItem() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "1.00");
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(prod, null, 101));
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(prod, null, 2147483647));
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 100));
    }

    @Test void repeatingAnOrderWithTheSameIdempotencyKeyDoesNotCreateADuplicate() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        Map<String, Object> body = orderBody(savedAddress(c.token()), "CASH_ON_DELIVERY", 72, List.of(item(prod, null, 1)));
        String key = unique("key");
        String first = createWithKey(c, body, key, 201).get("id").textValue();
        String second = createWithKey(c, body, key, 201).get("id").textValue();
        assertThat(second).isEqualTo(first);
        assertThat(get("/api/orders", c.token(), 200).get("totalElements").longValue()).isEqualTo(1);

        // A different key is a different order, and no key keeps the old behaviour.
        assertThat(createWithKey(c, body, unique("key"), 201).get("id").textValue()).isNotEqualTo(first);
        assertThat(get("/api/orders", c.token(), 200).get("totalElements").longValue()).isEqualTo(2);
        post("/api/orders", c.token(), body, 201);
        assertThat(get("/api/orders", c.token(), 200).get("totalElements").longValue()).isEqualTo(3);

        // Keys belong to one customer. Another customer reusing the key gets their own order.
        Customer other = approvedCustomer();
        Map<String, Object> otherBody = orderBody(savedAddress(other.token()), "CASH_ON_DELIVERY", 72, List.of(item(prod, null, 1)));
        assertThat(createWithKey(other, otherBody, key, 201).get("id").textValue()).isNotEqualTo(first);

        createWithKey(c, body, "x".repeat(65), 400);
    }

    private JsonNode createWithKey(Customer c, Map<String, Object> body, String key, int expectedStatus) throws Exception {
        var response = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/orders")
                        .header("Authorization", "Bearer " + c.token())
                        .header("Idempotency-Key", key)
                        .contentType("application/json")
                        .content(json.writeValueAsString(body)))
                .andReturn().getResponse();
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(expectedStatus);
        return json.readTree(response.getContentAsString());
    }

    /** Moves an order's delivery to N hours from now, directly in the database. */
    private void moveDelivery(String orderId, long hoursAhead) {
        Order order = orderRepository.findById(java.util.UUID.fromString(orderId)).orElseThrow();
        ZonedDateTime when = ZonedDateTime.now(AppConfig.BUSINESS_ZONE).plusHours(hoursAhead);
        order.setDeliveryDate(when.toLocalDate());
        order.setDeliveryTime(when.toLocalTime().withNano(0));
        orderRepository.save(order);
    }
}
