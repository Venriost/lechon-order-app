package com.lechon.ordering;

import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import static org.assertj.core.api.Assertions.assertThat;

class CatalogTests extends ApiTestSupport {

    private boolean listContains(String url, String token, String id) throws Exception {
        for (JsonNode row : get(url, token, 200).get("content")) if (row.get("id").textValue().equals(id)) return true;
        return false;
    }

    @Test void adminManagesCategoriesProductsVariantsAndPrices() throws Exception {
        String catName = unique("Lechon");
        String cat = category(catName, 5);
        assertThat(get("/api/admin/categories/" + cat, admin(), 200).get("maxUnitsPerOrder").intValue()).isEqualTo(5);

        String prod = product(cat, unique("Whole Lechon"), null);
        String small = variant(prod, "Small", "5000.00");
        String large = variant(prod, "Large", "9000.00");

        put("/api/admin/products/" + prod + "/variants/" + large, admin(), Map.of("name", "Large", "price", "9500.00"), 200);
        JsonNode detail = get("/api/admin/products/" + prod, admin(), 200);
        assertThat(detail.get("variants")).hasSize(2);

        put("/api/admin/categories/" + cat, admin(), Map.of("name", catName, "description", "Roasted", "maxUnitsPerOrder", 5), 200);
        put("/api/admin/products/" + prod, admin(), Map.of("categoryId", cat, "name", "Renamed Lechon", "description", "d"), 200);
        assertThat(get("/api/admin/products/" + prod, admin(), 200).get("name").textValue()).isEqualTo("Renamed Lechon");
        assertThat(small).isNotEqualTo(large);
    }

    @Test void duplicateCategoryNameReturns409() throws Exception {
        String name = unique("Dup");
        category(name, null);
        post("/api/admin/categories", admin(), Map.of("name", name.toUpperCase()), 409);
    }

    @Test void customerCannotManageCatalog() throws Exception {
        Customer c = newCustomer();
        String cat = category(unique("Cat"), null);
        String prod = product(cat, unique("P"), "10.00");
        post("/api/admin/categories", c.token(), Map.of("name", unique("x")), 403);
        put("/api/admin/products/" + prod, c.token(), Map.of("categoryId", cat, "name", "hack", "price", "1.00"), 403);
        delete("/api/admin/products/" + prod, c.token(), 403);
        post("/api/admin/products/" + prod + "/variants", c.token(), Map.of("name", "V", "price", "1.00"), 403);
    }

    @Test void customersOnlySeeActiveCategoriesProductsAndVariants() throws Exception {
        Customer c = newCustomer();
        String cat = category(unique("Cat"), null);
        String prod = product(cat, unique("P"), null);
        String v1 = variant(prod, "Small", "100.00");
        String v2 = variant(prod, "Large", "200.00");

        assertThat(listContains("/api/products?size=100", c.token(), prod)).isTrue();
        assertThat(listContains("/api/categories?size=100", c.token(), cat)).isTrue();

        delete("/api/admin/products/" + prod + "/variants/" + v2, admin(), 204);
        assertThat(get("/api/products/" + prod, c.token(), 200).get("variants")).hasSize(1);
        assertThat(get("/api/admin/products/" + prod, admin(), 200).get("variants")).hasSize(2);

        delete("/api/admin/products/" + prod, admin(), 204);
        assertThat(listContains("/api/products?size=100", c.token(), prod)).isFalse();
        get("/api/products/" + prod, c.token(), 404);
        assertThat(listContains("/api/admin/products?size=100", admin(), prod)).isTrue();

        delete("/api/admin/categories/" + cat, admin(), 204);
        assertThat(listContains("/api/categories?size=100", c.token(), cat)).isFalse();
        get("/api/categories/" + cat, c.token(), 404);
        assertThat(v1).isNotNull();
    }

    @Test void productsCanBeFilteredByCategory() throws Exception {
        Customer c = newCustomer();
        String catA = category(unique("A"), null);
        String catB = category(unique("B"), null);
        String pa = product(catA, unique("PA"), "10.00");
        String pb = product(catB, unique("PB"), "10.00");
        assertThat(listContains("/api/products?categoryId=" + catA + "&size=100", c.token(), pa)).isTrue();
        assertThat(listContains("/api/products?categoryId=" + catA + "&size=100", c.token(), pb)).isFalse();
    }

    @Test void inactiveProductCannotBeOrdered() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), "50.00");
        delete("/api/admin/products/" + prod, admin(), 204);
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(prod, null, 1));
    }

    @Test void productInInactiveCategoryCannotBeOrdered() throws Exception {
        Customer c = approvedCustomer();
        String cat = category(unique("Cat"), null);
        String prod = product(cat, unique("P"), "50.00");
        delete("/api/admin/categories/" + cat, admin(), 204);
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(prod, null, 1));
    }

    @Test void inactiveVariantCannotBeOrdered() throws Exception {
        Customer c = approvedCustomer();
        String prod = product(category(unique("Cat"), null), unique("P"), null);
        String small = variant(prod, "Small", "100.00");
        variant(prod, "Large", "200.00");
        delete("/api/admin/products/" + prod + "/variants/" + small, admin(), 204);
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(prod, small, 1));
    }

    @Test void variantMustBelongToSelectedProductAndBeSelectedWhenProductHasVariants() throws Exception {
        Customer c = approvedCustomer();
        String cat = category(unique("Cat"), null);
        String p1 = product(cat, unique("P1"), null);
        String p2 = product(cat, unique("P2"), null);
        String v1 = variant(p1, "Small", "100.00");
        String v2 = variant(p2, "Small", "100.00");
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(p1, v2, 1));   // belongs to another product
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(p1, null, 1)); // variant required
        placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(p1, v1, 1));
    }

    @Test void productWithoutVariantsRejectsAVariantIdAndNeedsAPrice() throws Exception {
        Customer c = approvedCustomer();
        String cat = category(unique("Cat"), null);
        String simple = product(cat, unique("Simple"), "10.00");
        String other = product(cat, unique("Other"), null);
        String foreignVariant = variant(other, "Small", "100.00");
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(simple, foreignVariant, 1));
        String noPrice = product(cat, unique("NoPrice"), null);
        placeOrder(c, "CASH_ON_DELIVERY", 72, 400, item(noPrice, null, 1));
    }

    @Test void historicalOrderPricesStayUnchangedAfterPriceAndNameUpdates() throws Exception {
        Customer c = approvedCustomer();
        String cat = category(unique("Cat"), null);
        String prod = product(cat, "Original Name", null);
        String v = variant(prod, "Medium", "1000.00");
        JsonNode order = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, v, 2));
        String orderId = order.get("id").textValue();

        put("/api/admin/products/" + prod + "/variants/" + v, admin(), Map.of("name", "Renamed Variant", "price", "2000.00"), 200);
        put("/api/admin/products/" + prod, admin(), Map.of("categoryId", cat, "name", "New Name"), 200);

        JsonNode after = get("/api/orders/" + orderId, c.token(), 200);
        JsonNode line = after.get("items").get(0);
        assertThat(line.get("productName").textValue()).isEqualTo("Original Name");
        assertThat(line.get("variantName").textValue()).isEqualTo("Medium");
        assertThat(line.get("unitPrice").decimalValue()).isEqualByComparingTo("1000.00");
        assertThat(after.get("total").decimalValue()).isEqualByComparingTo("2100.00");

        // A new order uses the new price.
        JsonNode next = placeOrder(c, "CASH_ON_DELIVERY", 72, 201, item(prod, v, 1));
        assertThat(next.get("subtotal").decimalValue()).isEqualByComparingTo("2000.00");
    }
}
