package com.lechon.ordering;

import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import static org.assertj.core.api.Assertions.assertThat;

class IdentityVerificationTests extends ApiTestSupport {
    private static final Map<String, Object> ID = Map.of("idType", "TEST ID", "idNumber", "FAKE-123456");

    private String productId() throws Exception {
        return product(category(unique("Cat"), null), unique("Prod"), "100.00");
    }

    @Test void newSubmissionIsPendingAndNumberIsMasked() throws Exception {
        Customer c = newCustomer();
        JsonNode v = post("/api/identity-verifications", c.token(), ID, 201);
        assertThat(v.get("status").textValue()).isEqualTo("PENDING");
        assertThat(v.get("idNumber").textValue()).isEqualTo("*******3456");
        JsonNode mine = get("/api/identity-verifications/me", c.token(), 200);
        assertThat(mine.get("current").get("status").textValue()).isEqualTo("PENDING");
    }

    @Test void secondSubmissionWhilePendingIsRejectedWith409() throws Exception {
        Customer c = newCustomer();
        post("/api/identity-verifications", c.token(), ID, 201);
        post("/api/identity-verifications", c.token(), ID, 409);
    }

    @Test void unverifiedCustomerCannotOrder() throws Exception {
        String p = productId();
        Customer c = newCustomer();
        placeOrder(c, "CASH_ON_DELIVERY", 72, 403, item(p, null, 1));
    }

    @Test void pendingCustomerCannotOrder() throws Exception {
        String p = productId();
        Customer c = newCustomer();
        post("/api/identity-verifications", c.token(), ID, 201);
        placeOrder(c, "CASH_ON_DELIVERY", 72, 403, item(p, null, 1));
    }

    @Test void adminCanApproveAndCustomerCanThenOrder() throws Exception {
        String p = productId();
        Customer c = approvedCustomer();
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(p, null, 1));
    }

    @Test void adminCanRejectWithReasonAndCustomerCanResubmit() throws Exception {
        String p = productId();
        Customer c = newCustomer();
        String first = post("/api/identity-verifications", c.token(), ID, 201).get("id").textValue();
        JsonNode rejected = patch("/api/admin/identity-verifications/" + first + "/reject", admin(), Map.of("reason", "Blurry"), 200);
        assertThat(rejected.get("status").textValue()).isEqualTo("REJECTED");
        assertThat(rejected.get("rejectionReason").textValue()).isEqualTo("Blurry");
        placeOrder(c, "CASH_ON_DELIVERY", 72, 403, item(p, null, 1));

        String second = post("/api/identity-verifications", c.token(), ID, 201).get("id").textValue();
        assertThat(second).isNotEqualTo(first);
        JsonNode mine = get("/api/identity-verifications/me", c.token(), 200);
        assertThat(mine.get("history")).hasSize(2); // history is preserved
        assertThat(mine.get("current").get("id").textValue()).isEqualTo(second);
        // The new submission is PENDING, so ordering stays blocked until approval.
        placeOrder(c, "CASH_ON_DELIVERY", 72, 403, item(p, null, 1));
        patch("/api/admin/identity-verifications/" + second + "/approve", admin(), null, 200);
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(p, null, 1));
    }

    @Test void customerCannotApproveOwnVerification() throws Exception {
        Customer c = newCustomer();
        String id = post("/api/identity-verifications", c.token(), ID, 201).get("id").textValue();
        patch("/api/admin/identity-verifications/" + id + "/approve", c.token(), null, 403);
        patch("/api/admin/identity-verifications/" + id + "/reject", c.token(), null, 403);
        assertThat(get("/api/identity-verifications/me", c.token(), 200).get("current").get("status").textValue()).isEqualTo("PENDING");
    }

    @Test void reviewedVerificationCannotBeReviewedAgain() throws Exception {
        Customer c = newCustomer();
        String id = post("/api/identity-verifications", c.token(), ID, 201).get("id").textValue();
        patch("/api/admin/identity-verifications/" + id + "/approve", admin(), null, 200);
        patch("/api/admin/identity-verifications/" + id + "/reject", admin(), null, 409);
    }

    @Test void adminSeesFullNumberOnlyInDetailView() throws Exception {
        Customer c = newCustomer();
        String id = post("/api/identity-verifications", c.token(), ID, 201).get("id").textValue();
        assertThat(get("/api/admin/identity-verifications/" + id, admin(), 200).get("idNumber").textValue()).isEqualTo("FAKE-123456");
        JsonNode list = get("/api/admin/identity-verifications?status=PENDING&size=100", admin(), 200);
        for (JsonNode row : list.get("content")) assertThat(row.get("idNumber").textValue()).startsWith("*");
    }

    @Test void customerWithoutSubmissionGets404ForMe() throws Exception {
        get("/api/identity-verifications/me", newCustomer().token(), 404);
    }

    @Test void adminCustomerViewsNeverContainIdNumbersOrPasswords() throws Exception {
        Customer c = newCustomer();
        post("/api/identity-verifications", c.token(), ID, 201);
        JsonNode list = get("/api/admin/customers?size=100", admin(), 200);
        assertThat(list.toString()).doesNotContain("FAKE-123456").doesNotContain("password");
        String id = null;
        for (JsonNode row : list.get("content")) if (row.get("email").textValue().equals(c.email())) id = row.get("id").textValue();
        assertThat(id).isNotNull();
        JsonNode detail = get("/api/admin/customers/" + id, admin(), 200);
        assertThat(detail.get("verificationStatus").textValue()).isEqualTo("PENDING");
    }
}
