package com.supermarket.report;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G2.5: what the shop spent on goods: first per supplier (who it spends most with), then for one supplier,
 * what it bought from them. Cancelled deliveries do not count.
 */
class PurchasesReportIntegrationTest extends ApiIntegrationTest {

    private static final String TODAY = LocalDate.now().toString();

    @Test
    void spendingPerSupplier_isTotalledAndSortedBiggestFirst_leavingOutCancelledDeliveries() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long tea = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "0"));
        long rice = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "20.00", "0"));
        long small = createSupplier(admin);
        long big = createSupplier(admin);
        delivered(admin, small, deliveryLine(tea, "10", "2.00"));                              // 20.00
        delivered(admin, big, deliveryLine(tea, "10", "2.50"), deliveryLine(rice, "5", "15.00")); // 100.00
        delivered(admin, big, deliveryLine(rice, "2", "16.00"));                               // 32.00
        long cancelled = delivered(admin, big, deliveryLine(rice, "100", "15.00"));
        post("/api/deliveries/" + cancelled + "/cancel", Map.of("reason", "Entered twice"), admin);

        ResponseEntity<String> response = get("/api/reports/purchases?from=" + TODAY + "&to=" + TODAY, admin);

        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.OK);
        List<Long> order = new ArrayList<>();
        data(response).get("suppliers").forEach(row -> order.add(row.get("supplierId").asLong()));
        assertThat(order).containsSubsequence(big, small);
        JsonNode bigRow = row(data(response).get("suppliers"), big);
        assertThat(bigRow.get("deliveryCount").asInt()).isEqualTo(2);
        assertThat(bigRow.get("totalCost").decimalValue()).isEqualByComparingTo("132.00");
        assertThat(bigRow.get("supplierNameAr").asText()).isEqualTo(data(get("/api/suppliers/" + big, admin)).get("nameAr").asText());
        assertThat(row(data(response).get("suppliers"), small).get("totalCost").decimalValue()).isEqualByComparingTo("20.00");
    }

    @Test
    void forOneSupplier_eachProductBought_withQuantityTotalAndAverageCost() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long tea = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "0"));
        long cheese = createProduct(admin, productBody(categoryId, numericSku(), "KILOGRAM", "80.00", "0"));
        long supplierId = createSupplier(admin);
        delivered(admin, supplierId, deliveryLine(tea, "10", "2.00"), deliveryLine(cheese, "2.5", "60.00"));
        delivered(admin, supplierId, deliveryLine(tea, "30", "2.40"));
        long cancelled = delivered(admin, supplierId, deliveryLine(tea, "50", "9.99"));
        post("/api/deliveries/" + cancelled + "/cancel", Map.of("reason", "Wrong price"), admin);

        ResponseEntity<String> response = get("/api/reports/purchases/suppliers/" + supplierId
                + "?from=" + TODAY + "&to=" + TODAY, admin);

        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.OK);
        JsonNode report = data(response);
        assertThat(report.get("supplierId").asLong()).isEqualTo(supplierId);
        assertThat(report.get("deliveryCount").asInt()).isEqualTo(2);
        // 20.00 + 150.00 + 72.00
        assertThat(report.get("totalCost").decimalValue()).isEqualByComparingTo("242.00");
        JsonNode products = report.get("products");
        assertThat(products).hasSize(2);
        // biggest spend first: cheese 150.00, then tea 92.00
        assertThat(products.get(0).get("productId").asLong()).isEqualTo(cheese);
        assertThat(products.get(0).get("quantity").decimalValue()).isEqualByComparingTo("2.5");
        assertThat(products.get(0).get("unitOfMeasure").asText()).isEqualTo("KILOGRAM");
        assertThat(products.get(1).get("productId").asLong()).isEqualTo(tea);
        assertThat(products.get(1).get("quantity").decimalValue()).isEqualByComparingTo("40");
        assertThat(products.get(1).get("totalCost").decimalValue()).isEqualByComparingTo("92.00");
        // 92.00 / 40 = 2.30
        assertThat(products.get(1).get("averageUnitCost").decimalValue()).isEqualByComparingTo("2.30");
    }

    @Test
    void deliveriesOutsideTheDates_areLeftOut() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long supplierId = createSupplier(admin);
        delivered(admin, supplierId, deliveryLine(tea, "10", "2.00"));
        String yesterday = LocalDate.now().minusDays(1).toString();

        JsonNode report = data(get("/api/reports/purchases/suppliers/" + supplierId
                + "?from=" + yesterday + "&to=" + yesterday, admin));

        assertThat(report.get("deliveryCount").asInt()).isZero();
        assertThat(report.get("totalCost").decimalValue()).isEqualByComparingTo("0");
        assertThat(report.get("products")).isEmpty();
    }

    @Test
    void theReportForASupplierThatDoesNotExist_isNotFound() {
        ResponseEntity<String> response = get("/api/reports/purchases/suppliers/999999?from=" + TODAY + "&to=" + TODAY,
                adminToken());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(message(response)).isEqualTo("Supplier #999999 no longer exists. Reload the page and choose another supplier");
    }

    @Test
    void cashiers_cannotSeeWhatTheShopSpends() {
        assertThat(get("/api/reports/purchases?from=" + TODAY + "&to=" + TODAY, cashierWithOpenSession()).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @SafeVarargs
    private long delivered(String admin, long supplierId, Map<String, Object>... lines) {
        ResponseEntity<String> response = receiveDelivery(admin, deliveryBody(supplierId, null, null, List.of(lines)), null);
        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.CREATED);
        return data(response).get("id").asLong();
    }

    private static JsonNode row(JsonNode suppliers, long supplierId) {
        for (JsonNode row : suppliers) {
            if (row.get("supplierId").asLong() == supplierId) {
                return row;
            }
        }
        throw new AssertionError("Supplier " + supplierId + " is not in " + suppliers);
    }
}
