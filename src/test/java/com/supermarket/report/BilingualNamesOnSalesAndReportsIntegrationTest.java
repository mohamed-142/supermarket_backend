package com.supermarket.report;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GL: receipts and reports show products in the screen's language, so sale lines and report rows carry both names.
 */
class BilingualNamesOnSalesAndReportsIntegrationTest extends ApiIntegrationTest {

    @Test
    void saleLines_carryBothProductNames() {
        String admin = adminToken();
        long productId = createProduct(admin, rice(admin, "10"));

        ResponseEntity<String> sale = post("/api/sales", saleBody(List.of(line(productId, "2"))), cashierWithOpenSession());

        assertThat(sale.getStatusCode()).as(sale.getBody()).isEqualTo(HttpStatus.CREATED);
        JsonNode line = data(sale).get("items").get(0);
        assertThat(line.get("productNameAr").asText()).isEqualTo("أرز بسمتي");
        assertThat(line.get("productNameEn").asText()).isEqualTo("Basmati Rice");
    }

    @Test
    void productSalesReport_rowsCarryBothNames() {
        String admin = adminToken();
        long productId = createProduct(admin, rice(admin, "10"));
        post("/api/sales", saleBody(List.of(line(productId, "1"))), cashierWithOpenSession());

        String today = LocalDate.now().toString();
        JsonNode row = rowFor(productId, data(get("/api/reports/sales/products?from=" + today + "&to=" + today, admin)));

        assertThat(row.get("nameAr").asText()).isEqualTo("أرز بسمتي");
        assertThat(row.get("nameEn").asText()).isEqualTo("Basmati Rice");
    }

    @Test
    void lowStockReport_rowsCarryBothNames() {
        String admin = adminToken();
        Map<String, Object> body = rice(admin, "1");
        body.put("minimumStockLevel", "5");
        long productId = createProduct(admin, body);

        JsonNode row = rowFor(productId, data(get("/api/reports/low-stock", admin)).get("items"));

        assertThat(row.get("nameAr").asText()).isEqualTo("أرز بسمتي");
        assertThat(row.get("nameEn").asText()).isEqualTo("Basmati Rice");
    }

    private Map<String, Object> rice(String admin, String stock) {
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "40.00", stock);
        body.put("nameAr", "أرز بسمتي");
        body.put("nameEn", "Basmati Rice");
        return body;
    }

    private static JsonNode rowFor(long productId, JsonNode rows) {
        for (JsonNode row : rows) {
            if (row.get("productId").asLong() == productId) {
                return row;
            }
        }
        throw new AssertionError("No report row for product " + productId + " in " + rows);
    }
}
