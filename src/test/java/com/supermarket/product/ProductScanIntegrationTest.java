package com.supermarket.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G1: {@code GET /api/products/scan/{code}} resolves whatever the till scanned: an ordinary product
 * barcode, or a scale label (default layout: 20 + 5-digit SKU + 5-digit grams + check digit).
 * Scale-label SKUs here are fixed (5xxxx) and their check digits precomputed, so codes are literals.
 */
class ProductScanIntegrationTest extends ApiIntegrationTest {

    @Test
    void ordinaryBarcode_returnsTheProductWithoutAQuantity() {
        String admin = adminToken();
        String barcode = "BC-" + suffix();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "3.00", "10");
        body.put("barcode", barcode);
        long productId = createProduct(admin, body);

        ResponseEntity<String> scan = get("/api/products/scan/" + barcode, cashierWithOpenSession());

        assertThat(scan.getStatusCode()).as(scan.getBody()).isEqualTo(HttpStatus.OK);
        JsonNode result = data(scan);
        assertThat(result.get("product").get("id").asLong()).isEqualTo(productId);
        assertThat(result.get("quantity").isNull()).isTrue();
        assertThat(result.get("scaleLabel").asBoolean()).isFalse();
    }

    @Test
    void weightLabel_forKilogramProduct_returnsTheWeightInKilograms() {
        String admin = adminToken();
        long productId = createProduct(admin, productBody(createCategory(admin), "50001", "KILOGRAM", "20.00", "5.000"));

        // 20 | 50001 | 00750 g | 6
        ResponseEntity<String> scan = get("/api/products/scan/2050001007506", cashierWithOpenSession());

        assertThat(scan.getStatusCode()).as(scan.getBody()).isEqualTo(HttpStatus.OK);
        JsonNode result = data(scan);
        assertThat(result.get("product").get("id").asLong()).isEqualTo(productId);
        assertThat(result.get("quantity").decimalValue()).isEqualByComparingTo("0.750");
        assertThat(result.get("scaleLabel").asBoolean()).isTrue();
    }

    @Test
    void weightLabel_forGramProduct_returnsTheWeightInGrams() {
        String admin = adminToken();
        createProduct(admin, productBody(createCategory(admin), "50002", "GRAM", "0.05", "5000"));

        // 20 | 50002 | 00750 g | 5
        ResponseEntity<String> scan = get("/api/products/scan/2050002007505", cashierWithOpenSession());

        assertThat(scan.getStatusCode()).as(scan.getBody()).isEqualTo(HttpStatus.OK);
        assertThat(data(scan).get("quantity").decimalValue()).isEqualByComparingTo("750");
    }

    @ParameterizedTest
    @CsvSource({
            "50003, PIECE, 5, 2050003000017",  // 20 | 50003 | 00001 | 7
            "50006, LITER, 5.000, 2050006005002"   // 20 | 50006 | 00500 | 2
    })
    void weightLabel_forProductNotSoldByWeight_isRejected(String sku, String unit, String stock, String label) {
        String admin = adminToken();
        createProduct(admin, productBody(createCategory(admin), sku, unit, "4.00", stock));

        ResponseEntity<String> scan = get("/api/products/scan/" + label, cashierWithOpenSession());

        assertThat(scan.getStatusCode()).as(scan.getBody()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(scan.getBody()).contains("not sold by weight");
    }

    @Test
    void scaleLabelForUnknownSku_isNotFound() {
        // 20 | 50004 | 99999 | 0 -- no product has SKU 50004
        ResponseEntity<String> scan = get("/api/products/scan/2050004999990", cashierWithOpenSession());

        assertThat(scan.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void productBarcodeThatLooksLikeAScaleLabel_resolvesToThatProduct() {
        String admin = adminToken();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "3.00", "10");
        body.put("barcode", "2050005010007"); // valid scale-label shape: 20 | 50005 | 01000 | 7
        long productId = createProduct(admin, body);

        ResponseEntity<String> scan = get("/api/products/scan/2050005010007", cashierWithOpenSession());

        assertThat(scan.getStatusCode()).as(scan.getBody()).isEqualTo(HttpStatus.OK);
        assertThat(data(scan).get("product").get("id").asLong()).isEqualTo(productId);
        assertThat(data(scan).get("scaleLabel").asBoolean()).isFalse();
    }
}
