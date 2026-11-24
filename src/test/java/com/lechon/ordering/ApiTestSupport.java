package com.lechon.ordering;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.lechon.ordering.config.AppConfig;
import com.lechon.ordering.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Shared helpers. Tests run against in-memory H2 (PostgreSQL mode), not Supabase, and talk to the API through MockMvc.
 * Every test creates its own uniquely named data, so tests do not depend on each other.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:lechon-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jwt.secret=qDs7jf4dbGRhxPyvPULPEH0auqpk7MpvOc/+x3tGTiSbomSaAwqu1VLsb23UWCIc",
        "spring.jwt.expiration=900000",
        "app.admin.email=admin@lechon.test",
        "app.admin.password=AdminPass123!"
})
@AutoConfigureMockMvc
abstract class ApiTestSupport {
    static final String PASSWORD = "Passw0rd!";
    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected OrderRepository orderRepository;
    private static String cachedAdminToken;

    record Customer(String email, String token) {}

    // ---- HTTP ----

    protected JsonNode call(HttpMethod method, String url, String token, Object body, int expectedStatus) throws Exception {
        MockHttpServletRequestBuilder req = request(method, url);
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType("application/json").content(json.writeValueAsString(body));
        var response = mvc.perform(req).andReturn().getResponse();
        String text = response.getContentAsString();
        assertThat(response.getStatus()).as("%s %s -> %s", method, url, text).isEqualTo(expectedStatus);
        return text.isBlank() ? json.createObjectNode() : json.readTree(text);
    }

    protected JsonNode get(String url, String token, int status) throws Exception { return call(HttpMethod.GET, url, token, null, status); }
    protected JsonNode post(String url, String token, Object body, int status) throws Exception { return call(HttpMethod.POST, url, token, body, status); }
    protected JsonNode put(String url, String token, Object body, int status) throws Exception { return call(HttpMethod.PUT, url, token, body, status); }
    protected JsonNode patch(String url, String token, Object body, int status) throws Exception { return call(HttpMethod.PATCH, url, token, body, status); }
    protected JsonNode delete(String url, String token, int status) throws Exception { return call(HttpMethod.DELETE, url, token, null, status); }

    // ---- accounts ----

    protected static String unique(String prefix) { return prefix + "-" + UUID.randomUUID().toString().substring(0, 8); }

    protected Customer newCustomer() throws Exception {
        String email = unique("cust") + "@lechon.test";
        post("/api/auth/register", null, Map.of("firstName", "Test", "lastName", "Customer", "email", email, "password", PASSWORD), 201);
        return new Customer(email, login(email, PASSWORD));
    }

    protected String login(String email, String password) throws Exception {
        return post("/api/auth/login", null, Map.of("email", email, "password", password), 200).get("token").textValue();
    }

    protected synchronized String admin() throws Exception {
        if (cachedAdminToken == null) cachedAdminToken = login("admin@lechon.test", "AdminPass123!");
        return cachedAdminToken;
    }

    /** Submits a fictional ID and has the admin approve it. */
    protected Customer approvedCustomer() throws Exception {
        Customer c = newCustomer();
        String id = post("/api/identity-verifications", c.token(), Map.of("idType", "TEST ID", "idNumber", "FAKE-123456"), 201).get("id").textValue();
        patch("/api/admin/identity-verifications/" + id + "/approve", admin(), null, 200);
        return c;
    }

    // ---- catalog ----

    protected String category(String name, Integer maxUnits) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("name", name);
        body.put("maxUnitsPerOrder", maxUnits);
        return post("/api/admin/categories", admin(), body, 201).get("id").textValue();
    }

    protected String product(String categoryId, String name, String price) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("categoryId", categoryId);
        body.put("name", name);
        if (price != null) body.put("price", price);
        return post("/api/admin/products", admin(), body, 201).get("id").textValue();
    }

    protected String variant(String productId, String name, String price) throws Exception {
        return post("/api/admin/products/" + productId + "/variants", admin(), Map.of("name", name, "price", price), 201).get("id").textValue();
    }

    // ---- orders ----

    protected static Map<String, Object> address() {
        return Map.of("label", "Home", "fullAddress", "1 Test Street, Manila", "latitude", "14.5995", "longitude", "120.9842");
    }

    protected String savedAddress(String token) throws Exception { return post("/api/addresses", token, address(), 201).get("id").textValue(); }

    protected static Map<String, Object> item(String productId, String variantId, int qty) {
        Map<String, Object> m = new java.util.HashMap<>();
        m.put("productId", productId);
        if (variantId != null) m.put("variantId", variantId);
        m.put("quantity", qty);
        return m;
    }

    protected static Map<String, Object> orderBody(String addressId, String paymentMethod, long hoursAhead, List<Map<String, Object>> items) {
        ZonedDateTime when = ZonedDateTime.now(AppConfig.BUSINESS_ZONE).plusHours(hoursAhead);
        Map<String, Object> m = new java.util.HashMap<>();
        m.put("addressId", addressId);
        m.put("deliveryDate", when.toLocalDate().toString());
        m.put("deliveryTime", when.toLocalTime().withNano(0).withSecond(0).toString());
        m.put("paymentMethod", paymentMethod);
        m.put("items", new ArrayList<>(items));
        return m;
    }

    @SafeVarargs
    protected final JsonNode placeOrder(Customer c, String paymentMethod, long hoursAhead, int expectedStatus, Map<String, Object>... items) throws Exception {
        return post("/api/orders", c.token(), orderBody(savedAddress(c.token()), paymentMethod, hoursAhead, List.of(items)), expectedStatus);
    }

    protected static LocalDate today() { return LocalDate.now(AppConfig.BUSINESS_ZONE); }
    protected static LocalTime now() { return LocalTime.now(AppConfig.BUSINESS_ZONE); }
}
