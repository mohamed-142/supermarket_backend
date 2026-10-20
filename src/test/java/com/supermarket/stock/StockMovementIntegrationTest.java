package com.supermarket.stock;

import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G2: stock only changes through recorded movements. Admins adjust stock here (goods arrive as deliveries); every change
 * says who, how much, why, and what the stock was afterwards.
 */
class StockMovementIntegrationTest extends ApiIntegrationTest {

    // --- receiving is done through deliveries (DeliveryIntegrationTest) ---

    @Test
    void goodsCanNoLongerBeReceivedOneProductAtATime() {
        String admin = adminToken();
        long productId = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));

        ResponseEntity<String> response = post("/api/stock-movements/receive", Map.of("productId", productId, "quantity", 24), admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(getProduct(productId, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("10");
    }

    // --- adjusting ---

    @ParameterizedTest(name = "{0} of 4 from 10 leaves {1}")
    @CsvSource({"ADJUSTMENT_IN, 14", "ADJUSTMENT_OUT, 6", "DAMAGE, 6", "EXPIRED, 6"})
    void adjustments_moveStockInTheirDirection(String type, String expectedStock) {
        String admin = adminToken();
        long productId = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));

        ResponseEntity<String> response = post("/api/stock-movements/adjust", adjustment(productId, type, "4", "Counted on shelf"), admin);

        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.CREATED);
        assertThat(data(response).get("type").asText()).isEqualTo(type);
        assertThat(data(response).get("reason").asText()).isEqualTo("Counted on shelf");
        assertThat(data(response).get("stockAfter").decimalValue()).isEqualByComparingTo(expectedStock);
        assertThat(getProduct(productId, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo(expectedStock);
    }

    @Test
    void anAdjustmentWithoutAReason_isRejected_inTheScreensLanguage() {
        String admin = adminToken();
        long productId = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));
        Map<String, Object> noReason = adjustment(productId, "DAMAGE", "1", " ");

        assertThat(message(post("/api/stock-movements/adjust", noReason, admin))).isEqualTo("Reason is required");
        assertThat(message(post("/api/stock-movements/adjust", noReason, admin, "ar"))).isEqualTo("السبب مطلوب");
    }

    @Test
    void removingMoreThanIsInStock_isRejected_andStockIsUnchanged() {
        String admin = adminToken();
        String sku = "PC-" + suffix();
        long productId = createProduct(admin, productBody(createCategory(admin), sku, "PIECE", "5.00", "3"));

        ResponseEntity<String> response = post("/api/stock-movements/adjust", adjustment(productId, "EXPIRED", "5", "Past date"), admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("Not enough stock of Product " + sku + ": 3 available, 5 to remove. Lower the quantity");
        assertThat(getProduct(productId, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("3");
    }

    @ParameterizedTest
    @ValueSource(strings = {"SALE", "RETURN", "RECEIVE", "DELIVERY_CANCELLED", "OPENING_BALANCE"})
    void movementsTheSystemRecords_cannotBeEnteredAsAdjustments(String type) {
        String admin = adminToken();
        long productId = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));

        ResponseEntity<String> response = post("/api/stock-movements/adjust", adjustment(productId, type, "1", "Trying"), admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("Only adjustments, damage and expiry can be entered by hand. "
                + "Choose one of those; other movements are recorded automatically");
        assertThat(getProduct(productId, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("10");
    }

    // --- who may do this ---

    @Test
    void cashiers_cannotAdjustOrSeeTheHistory() {
        String admin = adminToken();
        long productId = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));
        String cashier = cashierWithOpenSession();

        assertThat(post("/api/stock-movements/adjust", adjustment(productId, "DAMAGE", "1", "Broken"), cashier)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/stock-movements?productId=" + productId, cashier).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    private static Map<String, Object> adjustment(long productId, String type, String quantity, String reason) {
        Map<String, Object> body = new HashMap<>();
        body.put("productId", productId);
        body.put("type", type);
        body.put("quantity", quantity);
        body.put("reason", reason);
        return body;
    }
}
