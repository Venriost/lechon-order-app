package com.lechon.ordering;

import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import static org.assertj.core.api.Assertions.assertThat;

class PaginationTests extends ApiTestSupport {

    private String categoryWithProducts(int count) throws Exception {
        String cat = category(unique("PagingCat"), null);
        for (int i = 0; i < count; i++) product(cat, unique("P"), "10.00");
        return cat;
    }

    @Test void fullPartialAndEmptyPagesReportAccurateMetadata() throws Exception {
        Customer c = newCustomer();
        String cat = categoryWithProducts(5);
        String base = "/api/products?categoryId=" + cat + "&size=2&sort=name&direction=asc&page=";

        JsonNode first = get(base + 0, c.token(), 200);
        assertThat(first.get("content")).hasSize(2);
        assertThat(first.get("page").intValue()).isZero();
        assertThat(first.get("size").intValue()).isEqualTo(2);
        assertThat(first.get("totalElements").longValue()).isEqualTo(5);
        assertThat(first.get("totalPages").intValue()).isEqualTo(3);

        JsonNode last = get(base + 2, c.token(), 200);
        assertThat(last.get("content")).hasSize(1); // partial page

        JsonNode beyond = get(base + 9, c.token(), 200);
        assertThat(beyond.get("content")).isEmpty();
        assertThat(beyond.get("totalElements").longValue()).isEqualTo(5);

        JsonNode none = get("/api/products?categoryId=" + category(unique("Empty"), null), c.token(), 200);
        assertThat(none.get("content")).isEmpty();
        assertThat(none.get("totalElements").longValue()).isZero();
        assertThat(none.get("totalPages").intValue()).isZero();
    }

    @Test void pagesDoNotOverlapAndSortingIsApplied() throws Exception {
        Customer c = newCustomer();
        String cat = categoryWithProducts(4);
        String base = "/api/products?categoryId=" + cat + "&size=2&sort=name&direction=asc&page=";
        List<String> names = new java.util.ArrayList<>();
        for (int page = 0; page < 2; page++)
            for (JsonNode row : get(base + page, c.token(), 200).get("content")) names.add(row.get("name").textValue());
        assertThat(names).hasSize(4).doesNotHaveDuplicates().isSorted();
    }

    @Test void invalidPageSizeAndSortValuesAreRejectedConsistently() throws Exception {
        Customer c = newCustomer();
        get("/api/products?page=-1", c.token(), 400);
        get("/api/products?size=0", c.token(), 400);
        get("/api/products?size=101", c.token(), 400);
        get("/api/products?size=abc", c.token(), 400);
        get("/api/products?sort=password", c.token(), 400);
        get("/api/products?direction=sideways", c.token(), 400);
        get("/api/orders?sort=user", c.token(), 400);
        get("/api/admin/customers?sort=password", admin(), 400);
        get("/api/admin/orders?size=1000", admin(), 400);
        get("/api/products?size=100", c.token(), 200); // the maximum is allowed
    }

    @Test void defaultsAreDocumentedValues() throws Exception {
        JsonNode page = get("/api/products", newCustomer().token(), 200);
        assertThat(page.get("page").intValue()).isZero();
        assertThat(page.get("size").intValue()).isEqualTo(20);
    }

    @Test void paginationNeverBypassesOwnershipRules() throws Exception {
        Customer a = approvedCustomer();
        Customer b = newCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "10.00");
        for (int i = 0; i < 3; i++) placeOrder(a, "CASH_ON_DELIVERY", 72, 201, item(prod, null, 1));

        assertThat(get("/api/orders?size=2&page=0", a.token(), 200).get("totalElements").longValue()).isEqualTo(3);
        JsonNode bPage = get("/api/orders?size=100&page=0", b.token(), 200);
        assertThat(bPage.get("totalElements").longValue()).isZero();
        assertThat(bPage.get("content")).isEmpty();
        get("/api/admin/orders", b.token(), 403);
    }

    @Test void adminListsArePaginatedToo() throws Exception {
        newCustomer();
        newCustomer();
        JsonNode customers = get("/api/admin/customers?size=1", admin(), 200);
        assertThat(customers.get("content")).hasSize(1);
        assertThat(customers.get("totalElements").longValue()).isGreaterThanOrEqualTo(2);
        assertThat(customers.get("totalPages").intValue()).isGreaterThanOrEqualTo(2);
        assertThat(get("/api/admin/identity-verifications", admin(), 200).has("totalElements")).isTrue();
    }
}
