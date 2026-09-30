package com.supermarket.product;

import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G1: catalogue rules for weighed products. Their SKU doubles as the scale-label item code.
 */
class WeighedProductCatalogueIntegrationTest extends ApiIntegrationTest {

    @Test
    void weighedProduct_withFiveDigitSku_isAccepted() {
        String admin = adminToken();

        ResponseEntity<String> response = post("/api/products",
                productBody(createCategory(admin), numericSku(), "KILOGRAM", "20.00", "1.500"), admin);

        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.CREATED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"APL-01", "1234", "123456", "12a45"})
    void weighedProduct_withSkuThatIsNotFiveDigits_isRejected(String sku) {
        String admin = adminToken();

        ResponseEntity<String> response = post("/api/products",
                productBody(createCategory(admin), sku, "KILOGRAM", "20.00", "1.500"), admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("SKU");
    }

    @Test
    void weighedProduct_cannotBeUpdatedToAnInvalidSku() {
        String admin = adminToken();
        long category = createCategory(admin);
        long productId = createProduct(admin, productBody(category, numericSku(), "GRAM", "0.10", "500"));

        var update = productBody(category, "CHEESE", "GRAM", "0.10", "500");
        update.put("isActive", true);
        ResponseEntity<String> response = put("/api/products/" + productId, update, admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void pieceProduct_keepsFreeFormSku() {
        String admin = adminToken();

        ResponseEntity<String> response = post("/api/products",
                productBody(createCategory(admin), "APL-" + suffix(), "PIECE", "2.00", "10"), admin);

        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void pieceProduct_withFractionalStockOrMinimumLevel_isRejected() {
        String admin = adminToken();
        long category = createCategory(admin);

        var fractionalStock = productBody(category, "PC-" + suffix(), "PIECE", "2.00", "2.5");
        var fractionalMinimum = productBody(category, "PC-" + suffix(), "PIECE", "2.00", "10");
        fractionalMinimum.put("minimumStockLevel", "1.5");

        assertThat(post("/api/products", fractionalStock, admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(post("/api/products", fractionalMinimum, admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
