package com.lechon.ordering;

import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import static org.assertj.core.api.Assertions.assertThat;

class AuthAndSecurityTests extends ApiTestSupport {

    @Test void customerCanRegisterAndLogin() throws Exception {
        Customer c = newCustomer();
        JsonNode me = get("/api/users/me", c.token(), 200);
        assertThat(me.get("email").textValue()).isEqualTo(c.email());
        assertThat(me.get("roles")).hasSize(1);
        assertThat(me.get("roles").get(0).textValue()).isEqualTo("ROLE_CUSTOMER");
        assertThat(me.has("password")).isFalse();
    }

    @Test void wrongPasswordReturns401() throws Exception {
        Customer c = newCustomer();
        post("/api/auth/login", null, Map.of("email", c.email(), "password", "wrong-pass"), 401);
    }

    @Test void duplicateEmailReturns409() throws Exception {
        Customer c = newCustomer();
        post("/api/auth/register", null, Map.of("firstName", "A", "lastName", "B", "email", c.email(), "password", PASSWORD), 409);
    }

    @Test void customerCannotAssignThemselvesAdminAtRegistration() throws Exception {
        String email = unique("sneaky") + "@lechon.test";
        post("/api/auth/register", null, Map.of("firstName", "S", "lastName", "N", "email", email, "password", PASSWORD,
                "role", "ROLE_ADMIN", "roles", java.util.List.of("ROLE_ADMIN"), "authorities", java.util.List.of(Map.of("authority", "ROLE_ADMIN"))), 201);
        String token = login(email, PASSWORD);
        JsonNode me = get("/api/users/me", token, 200);
        assertThat(me.get("roles")).hasSize(1);
        assertThat(me.get("roles").get(0).textValue()).isEqualTo("ROLE_CUSTOMER");
        get("/api/admin/customers", token, 403);
    }

    @Test void profileUpdateCannotChangeRoleOrEmail() throws Exception {
        Customer c = newCustomer();
        put("/api/users/me", c.token(), Map.of("firstName", "New", "lastName", "Name", "roles", java.util.List.of("ROLE_ADMIN"), "email", "x@y.z"), 200);
        JsonNode me = get("/api/users/me", c.token(), 200);
        assertThat(me.get("firstName").textValue()).isEqualTo("New");
        assertThat(me.get("email").textValue()).isEqualTo(c.email());
        assertThat(me.get("roles").get(0).textValue()).isEqualTo("ROLE_CUSTOMER");
        get("/api/admin/orders", c.token(), 403);
    }

    @Test void customerCannotUseAdminEndpoints() throws Exception {
        Customer c = newCustomer();
        get("/api/admin/customers", c.token(), 403);
        get("/api/admin/orders", c.token(), 403);
        get("/api/admin/identity-verifications", c.token(), 403);
        post("/api/admin/categories", c.token(), Map.of("name", unique("cat")), 403);
        post("/api/admin/products", c.token(), Map.of("name", "x"), 403);
    }

    @Test void missingOrInvalidTokenReturns401() throws Exception {
        get("/api/users/me", null, 401);
        get("/api/users/me", "not-a-real-token", 401);
        get("/api/products", null, 401);
    }

    @Test void customerCannotSeeAnotherCustomersAddress() throws Exception {
        Customer a = newCustomer();
        Customer b = newCustomer();
        String addressId = savedAddress(a.token());
        get("/api/addresses/" + addressId, b.token(), 404);
        put("/api/addresses/" + addressId, b.token(), address(), 404);
        delete("/api/addresses/" + addressId, b.token(), 404);
        assertThat(get("/api/addresses", b.token(), 200).get("totalElements").longValue()).isZero();
        get("/api/addresses/" + addressId, a.token(), 200);
    }

    @Test void adminCannotUseCustomerOnlyEndpoints() throws Exception {
        get("/api/orders", admin(), 403);
        get("/api/addresses", admin(), 403);
    }

    @Test void logoutInvalidatesTokens() throws Exception {
        Customer c = newCustomer();
        get("/api/users/me", c.token(), 200);
        post("/api/auth/logout", c.token(), null, 204);
        get("/api/users/me", c.token(), 401);
        // A fresh login works again.
        get("/api/users/me", login(c.email(), PASSWORD), 200);
    }

    @Test void seededAdminCanLogInAndHasAdminRole() throws Exception {
        JsonNode me = get("/api/users/me", admin(), 200);
        assertThat(me.get("roles").get(0).textValue()).isEqualTo("ROLE_ADMIN");
    }

    @Test void validationErrorsReturn400WithFieldErrors() throws Exception {
        JsonNode error = post("/api/auth/register", null, Map.of("firstName", "", "lastName", "x", "email", "not-an-email", "password", "1"), 400);
        assertThat(error.get("fieldErrors").isEmpty()).isFalse();
    }

    @Test void unknownRouteDoesNotLeakAsServerError() throws Exception {
        get("/api/does-not-exist", admin(), 404);
    }
}
