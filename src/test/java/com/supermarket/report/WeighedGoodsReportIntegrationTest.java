package com.supermarket.report;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G1: reports carry fractional quantities through unchanged.
 */
class WeighedGoodsReportIntegrationTest extends ApiIntegrationTest {

    @Test
    void productSalesReport_sumsFractionalQuantities() {
        String admin = adminToken();
        long productId = createProduct(admin,
                productBody(createCategory(admin), numericSku(), "KILOGRAM", "10.00", "10.000"));
        String cashier = cashierWithOpenSession();
        post("/api/sales", saleBody(List.of(line(productId, "0.750"))), cashier);
        post("/api/sales", saleBody(List.of(line(productId, "1.250"))), cashier);

        String today = LocalDate.now().toString();
        ResponseEntity<String> report = get("/api/reports/sales/products?from=" + today + "&to=" + today, admin);

        assertThat(report.getStatusCode()).as(report.getBody()).isEqualTo(HttpStatus.OK);
        JsonNode row = findByProductId(data(report), productId);
        assertThat(row.get("totalQuantitySold").decimalValue()).isEqualByComparingTo("2.000");
        assertThat(row.get("totalRevenue").decimalValue()).isEqualByComparingTo("20.00");
    }

    @Test
    void lowStockReport_showsFractionalStockAndShortfall() {
        String admin = adminToken();
        var body = productBody(createCategory(admin), numericSku(), "KILOGRAM", "10.00", "1.250");
        body.put("minimumStockLevel", "5.000");
        long productId = createProduct(admin, body);

        ResponseEntity<String> report = get("/api/reports/low-stock", admin);

        assertThat(report.getStatusCode()).as(report.getBody()).isEqualTo(HttpStatus.OK);
        JsonNode row = findByProductId(data(report).get("items"), productId);
        assertThat(row.get("currentStock").decimalValue()).isEqualByComparingTo("1.250");
        assertThat(row.get("minimumStockLevel").decimalValue()).isEqualByComparingTo("5.000");
        assertThat(row.get("deficit").decimalValue()).isEqualByComparingTo("3.750");
    }

    private static JsonNode findByProductId(JsonNode rows, long productId) {
        for (JsonNode row : rows) {
            if (row.get("productId").asLong() == productId) {
                return row;
            }
        }
        throw new AssertionError("No report row for product " + productId + " in " + rows);
    }
}
