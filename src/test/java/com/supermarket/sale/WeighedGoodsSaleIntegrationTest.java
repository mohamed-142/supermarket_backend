package com.supermarket.sale;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G1: selling goods measured by weight or volume in fractional quantities.
 */
class WeighedGoodsSaleIntegrationTest extends ApiIntegrationTest {

    @Test
    void sellingFractionalKilograms_reducesStockByTheExactWeight() {
        String admin = adminToken();
        long productId = createProduct(admin,
                productBody(createCategory(admin), numericSku(), "KILOGRAM", "20.00", "10.000"));
        String cashier = cashierWithOpenSession();

        ResponseEntity<String> sale = post("/api/sales", saleBody(List.of(line(productId, "0.750"))), cashier);

        assertThat(sale.getStatusCode()).as(sale.getBody()).isEqualTo(HttpStatus.CREATED);
        JsonNode item = data(sale).get("items").get(0);
        assertThat(item.get("quantity").decimalValue()).isEqualByComparingTo("0.750");
        assertThat(item.get("totalPrice").decimalValue()).isEqualByComparingTo("15.00");
        assertThat(item.get("unitOfMeasure").asText()).isEqualTo("KILOGRAM"); // receipts print "0.750 kg"
        assertThat(getProduct(productId, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("9.250");
    }

    @Test
    void sellingFractionalPieces_isRejectedAndStockIsUntouched() {
        String admin = adminToken();
        long productId = createProduct(admin,
                productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));
        String cashier = cashierWithOpenSession();

        ResponseEntity<String> sale = post("/api/sales", saleBody(List.of(line(productId, "1.5"))), cashier);

        assertThat(sale.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(sale.getBody()).contains("whole number");
        assertThat(getProduct(productId, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("10");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.2345"})
    void invalidQuantity_isRejectedWithValidationError(String quantity) {
        String admin = adminToken();
        long productId = createProduct(admin,
                productBody(createCategory(admin), numericSku(), "KILOGRAM", "20.00", "10.000"));
        String cashier = cashierWithOpenSession();

        ResponseEntity<String> sale = post("/api/sales", saleBody(List.of(line(productId, quantity))), cashier);

        assertThat(sale.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(sale.getBody()).contains("quantity");
    }

    @Test
    void lineTotalsRoundHalfUp_andSubtotalIsTheSumOfRoundedLines() {
        String admin = adminToken();
        long category = createCategory(admin);
        long cheese = createProduct(admin, productBody(category, numericSku(), "KILOGRAM", "13.00", "5.000"));
        long olives = createProduct(admin, productBody(category, numericSku(), "KILOGRAM", "13.00", "5.000"));
        String cashier = cashierWithOpenSession();

        // 0.125 x 13.00 = 1.625 -> 1.63 ; 0.375 x 13.00 = 4.875 -> 4.88 ; unrounded sum 6.500 would give 6.50
        ResponseEntity<String> sale = post("/api/sales",
                saleBody(List.of(line(cheese, "0.125"), line(olives, "0.375"))), cashier);

        assertThat(sale.getStatusCode()).as(sale.getBody()).isEqualTo(HttpStatus.CREATED);
        JsonNode body = data(sale);
        assertThat(body.get("items").get(0).get("totalPrice").decimalValue()).isEqualByComparingTo("1.63");
        assertThat(body.get("items").get(1).get("totalPrice").decimalValue()).isEqualByComparingTo("4.88");
        assertThat(body.get("subtotal").decimalValue()).isEqualByComparingTo("6.51");
        assertThat(body.get("total").decimalValue()).isEqualByComparingTo("6.51");
    }

    @Test
    void repeatedLinesForTheSameProduct_areMergedBeforeTheStockCheck() {
        String admin = adminToken();
        long productId = createProduct(admin,
                productBody(createCategory(admin), numericSku(), "KILOGRAM", "10.00", "0.700"));
        String cashier = cashierWithOpenSession();

        // 0.500 + 0.250 = 0.750 kg > 0.700 kg in stock, although each line alone would fit
        ResponseEntity<String> sale = post("/api/sales",
                saleBody(List.of(line(productId, "0.500"), line(productId, "0.250"))), cashier);

        assertThat(sale.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(sale.getBody()).contains("Insufficient stock");
        assertThat(getProduct(productId, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("0.700");
    }

    @Test
    void sellingOneGramMoreThanInStock_isRejected_butTheExactStockSells() {
        String admin = adminToken();
        long productId = createProduct(admin,
                productBody(createCategory(admin), numericSku(), "KILOGRAM", "10.00", "2.000"));
        String cashier = cashierWithOpenSession();

        assertThat(post("/api/sales", saleBody(List.of(line(productId, "2.001"))), cashier).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(post("/api/sales", saleBody(List.of(line(productId, "2.000"))), cashier).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(getProduct(productId, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void typedWeight_isFlaggedOnTheLine_andScannedOrCountedLinesAreNot() {
        String admin = adminToken();
        long category = createCategory(admin);
        long tomatoes = createProduct(admin, productBody(category, numericSku(), "KILOGRAM", "8.00", "10.000"));
        long soap = createProduct(admin, productBody(category, "PC-" + suffix(), "PIECE", "5.00", "10"));
        String cashier = cashierWithOpenSession();

        Map<String, Object> typed = Map.of("productId", tomatoes, "quantity", new BigDecimal("1.200"), "manualWeight", true);
        ResponseEntity<String> sale = post("/api/sales", saleBody(List.of(typed, line(soap, "1"))), cashier);
        assertThat(sale.getStatusCode()).as(sale.getBody()).isEqualTo(HttpStatus.CREATED);

        // read back from the database, not from the create response
        JsonNode stored = data(get("/api/sales/" + data(sale).get("id").asLong(), cashier));
        assertThat(stored.get("items").get(0).get("manualWeight").asBoolean()).isTrue();
        assertThat(stored.get("items").get(1).get("manualWeight").asBoolean()).isFalse();
    }
}
