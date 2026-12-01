package com.lechon.ordering;

import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import static org.assertj.core.api.Assertions.assertThat;

class PaymentTests extends ApiTestSupport {

    private String newProduct() throws Exception {
        return product(category(unique("Cat"), null), unique("P"), "200.00");
    }

    @Test void cashOnDeliveryOrderIsNotPaidAtCreationAndAdminCanMarkItPaid() throws Exception {
        Customer c = approvedCustomer();
        JsonNode order = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(newProduct(), null, 1));
        String id = order.get("id").textValue();
        assertThat(order.get("paymentMethod").textValue()).isEqualTo("CASH_ON_DELIVERY");
        assertThat(order.get("paymentStatus").textValue()).isEqualTo("UNPAID");

        JsonNode payment = get("/api/payments/" + id, c.token(), 200);
        assertThat(payment.get("status").textValue()).isEqualTo("UNPAID");
        assertThat(payment.get("amount").decimalValue()).isEqualByComparingTo("300.00");
        assertThat(payment.get("reference").textValue()).startsWith("PAY-");

        patch("/api/admin/payments/" + id + "/mark-paid", c.token(), null, 403);
        assertThat(patch("/api/admin/payments/" + id + "/mark-paid", admin(), null, 200).get("status").textValue()).isEqualTo("PAID");
        patch("/api/admin/payments/" + id + "/mark-paid", admin(), null, 409);
        assertThat(get("/api/orders/" + id, c.token(), 200).get("paymentStatus").textValue()).isEqualTo("PAID");
    }

    @Test void mockOnlinePaymentRecordsSimulatedFailureThenSuccess() throws Exception {
        Customer c = approvedCustomer();
        JsonNode order = placeOrder(c, "MOCK_ONLINE_PAYMENT", 72, 201, item(newProduct(), null, 1));
        String id = order.get("id").textValue();
        assertThat(order.get("paymentStatus").textValue()).isEqualTo("PENDING");

        JsonNode failed = post("/api/payments/mock", c.token(), Map.of("orderId", id, "outcome", "FAILURE"), 200);
        assertThat(failed.get("status").textValue()).isEqualTo("FAILED");
        assertThat(failed.get("note").textValue()).containsIgnoringCase("simulated");

        JsonNode paid = post("/api/payments/mock", c.token(), Map.of("orderId", id), 200); // defaults to SUCCESS
        assertThat(paid.get("status").textValue()).isEqualTo("PAID");
        assertThat(get("/api/payments/" + id, c.token(), 200).get("status").textValue()).isEqualTo("PAID");
        post("/api/payments/mock", c.token(), Map.of("orderId", id), 409); // cannot pay twice
    }

    @Test void mockPaymentIsRejectedForCashOnDeliveryAndCancelledOrders() throws Exception {
        Customer c = approvedCustomer();
        String cod = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(newProduct(), null, 1)).get("id").textValue();
        post("/api/payments/mock", c.token(), Map.of("orderId", cod), 409);

        String mock = placeOrder(c, "MOCK_ONLINE_PAYMENT", 72, 201, item(newProduct(), null, 1)).get("id").textValue();
        patch("/api/orders/" + mock + "/cancel", c.token(), null, 200);
        post("/api/payments/mock", c.token(), Map.of("orderId", mock), 409);
    }

    @Test void cancellingAPaidOrderMarksItsPaymentRefunded() throws Exception {
        Customer c = approvedCustomer();

        String online = placeOrder(c, "MOCK_ONLINE_PAYMENT", 72, 201, item(newProduct(), null, 1)).get("id").textValue();
        post("/api/payments/mock", c.token(), Map.of("orderId", online), 200);
        JsonNode cancelled = patch("/api/orders/" + online + "/cancel", c.token(), null, 200);
        assertThat(cancelled.get("status").textValue()).isEqualTo("CANCELLED");
        assertThat(cancelled.get("paymentStatus").textValue()).isEqualTo("REFUNDED");
        assertThat(get("/api/payments/" + online, c.token(), 200).get("status").textValue()).isEqualTo("REFUNDED");

        // An admin cancelling a paid cash-on-delivery order gets the same result.
        String cod = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(newProduct(), null, 1)).get("id").textValue();
        patch("/api/admin/payments/" + cod + "/mark-paid", admin(), null, 200);
        patch("/api/admin/orders/" + cod + "/status", admin(), Map.of("status", "CANCELLED"), 200);
        assertThat(get("/api/orders/" + cod, c.token(), 200).get("paymentStatus").textValue()).isEqualTo("REFUNDED");

        // Unpaid orders are left alone.
        String unpaid = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(newProduct(), null, 1)).get("id").textValue();
        assertThat(patch("/api/orders/" + unpaid + "/cancel", c.token(), null, 200).get("paymentStatus").textValue()).isEqualTo("UNPAID");

        // A refunded payment cannot be paid again.
        post("/api/payments/mock", c.token(), Map.of("orderId", online), 409);
    }

    @Test void adminCannotMarkMockPaymentsPaidManually() throws Exception {
        Customer c = approvedCustomer();
        String id = placeOrder(c, "MOCK_ONLINE_PAYMENT", 72, 201, item(newProduct(), null, 1)).get("id").textValue();
        patch("/api/admin/payments/" + id + "/mark-paid", admin(), null, 409);
    }

    @Test void paymentRecordsArePrivateToTheOwnerAndAdmins() throws Exception {
        Customer owner = approvedCustomer();
        Customer other = approvedCustomer();
        String id = placeOrder(owner, "MOCK_ONLINE_PAYMENT", 72, 201, item(newProduct(), null, 1)).get("id").textValue();
        get("/api/payments/" + id, other.token(), 404);
        post("/api/payments/mock", other.token(), Map.of("orderId", id), 404);
        get("/api/payments/" + id, owner.token(), 200);
        get("/api/payments/" + id, admin(), 200);
    }

    @Test void adminsCannotUseTheCustomerMockPaymentEndpoint() throws Exception {
        post("/api/payments/mock", admin(), Map.of("orderId", java.util.UUID.randomUUID().toString()), 403);
    }

    @Test void paymentApiAcceptsNoCardOrBankDetailsAndStoresNone() throws Exception {
        Customer c = approvedCustomer();
        String id = placeOrder(c, "MOCK_ONLINE_PAYMENT", 72, 201, item(newProduct(), null, 1)).get("id").textValue();
        JsonNode paid = post("/api/payments/mock", c.token(), Map.of("orderId", id, "cardNumber", "4111111111111111", "cvv", "123"), 200);
        assertThat(paid.toString()).doesNotContain("4111").doesNotContain("cvv").doesNotContain("cardNumber");
    }
}
