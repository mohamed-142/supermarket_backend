package com.supermarket.product;

import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G1: scales configured to print the price (in piastres) instead of the weight. The till derives the
 * quantity from the product's current price rather than trusting the printed amount.
 */
@TestPropertySource(properties = "supermarket.scale-barcode.value-type=PRICE")
class PriceScaleLabelScanIntegrationTest extends ApiIntegrationTest {

    @Test
    void priceLabel_isConvertedToQuantityAtTheCurrentPrice() {
        String admin = adminToken();
        createProduct(admin, productBody(createCategory(admin), "50007", "KILOGRAM", "25.00", "5.000"));

        // 20 | 50007 | 01875 (18.75) | 9  -> 18.75 / 25.00 per kg = 0.750 kg
        ResponseEntity<String> scan = get("/api/products/scan/2050007018759", cashierWithOpenSession());

        assertThat(scan.getStatusCode()).as(scan.getBody()).isEqualTo(HttpStatus.OK);
        assertThat(data(scan).get("quantity").decimalValue()).isEqualByComparingTo("0.750");
        assertThat(data(scan).get("scaleLabel").asBoolean()).isTrue();
    }

    @Test
    void priceLabel_forProductSoldByThePiece_isRejected() {
        String admin = adminToken();
        createProduct(admin, productBody(createCategory(admin), "50008", "PIECE", "25.00", "5"));

        // 20 | 50008 | 01875 | 8
        ResponseEntity<String> scan = get("/api/products/scan/2050008018758", cashierWithOpenSession());

        assertThat(scan.getStatusCode()).as(scan.getBody()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(scan.getBody()).contains("not sold by weight or volume");
    }
}
