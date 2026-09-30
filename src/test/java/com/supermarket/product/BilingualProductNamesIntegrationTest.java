package com.supermarket.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GL: a product has an Arabic name (required) and an English name (optional), and shows its category's names.
 */
class BilingualProductNamesIntegrationTest extends ApiIntegrationTest {

    @Autowired private JdbcTemplate jdbc;

    @Test
    void productWithBothNames_returnsBoth_andItsCategorysNames() {
        String admin = adminToken();
        String categoryAr = "بقالة " + suffix();
        String categoryEn = "Grocery " + suffix();
        long categoryId = data(post("/api/categories", Map.of("nameAr", categoryAr, "nameEn", categoryEn), admin))
                .get("id").asLong();
        Map<String, Object> body = productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "10");
        body.put("nameAr", "أرز بسمتي");
        body.put("nameEn", "Basmati Rice");

        JsonNode product = getProduct(createProduct(admin, body), admin);

        assertThat(product.get("nameAr").asText()).isEqualTo("أرز بسمتي");
        assertThat(product.get("nameEn").asText()).isEqualTo("Basmati Rice");
        assertThat(product.get("categoryNameAr").asText()).isEqualTo(categoryAr);
        assertThat(product.get("categoryNameEn").asText()).isEqualTo(categoryEn);
    }

    @Test
    void productWithOnlyAnArabicName_isAccepted() {
        String admin = adminToken();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10");
        body.put("nameEn", "");

        JsonNode product = getProduct(createProduct(admin, body), admin);

        assertThat(product.get("nameEn").isNull()).isTrue();
    }

    @Test
    void productWithoutAnArabicName_isRejected_inTheScreensLanguage() {
        String admin = adminToken();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10");
        body.remove("nameAr");

        ResponseEntity<String> english = post("/api/products", body, admin);
        ResponseEntity<String> arabic = post("/api/products", body, admin, "ar");

        assertThat(english.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(english)).isEqualTo("Arabic name is required");
        assertThat(message(arabic)).isEqualTo("الاسم العربي مطلوب");
    }

    /** Rows created before the migration only have the English name; they can't be created through the API any more. */
    @Test
    void englishOnlyProductFromBeforeTheMigration_isStillReturned_andEditingItAsksForAnArabicName() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        String sku = "PC-" + suffix();
        Long id = jdbc.queryForObject("""
                INSERT INTO products (sku, name_en, selling_price, cost_price, unit_of_measure, category_id)
                VALUES (?, 'Old Tea', 5.00, 1.00, 'PIECE', ?) RETURNING id""", Long.class, sku, categoryId);

        JsonNode legacy = getProduct(id, admin);
        assertThat(legacy.get("nameAr").isNull()).isTrue();
        assertThat(legacy.get("nameEn").asText()).isEqualTo("Old Tea");

        Map<String, Object> edit = productBody(categoryId, sku, "PIECE", "5.00", "0");
        edit.remove("nameAr");
        edit.put("nameEn", "Old Tea");
        edit.put("isActive", true);
        assertThat(put("/api/products/" + id, edit, admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        edit.put("nameAr", "شاي قديم");
        ResponseEntity<String> fixed = put("/api/products/" + id, edit, admin);
        assertThat(fixed.getStatusCode()).as(fixed.getBody()).isEqualTo(HttpStatus.OK);
        assertThat(data(fixed).get("nameAr").asText()).isEqualTo("شاي قديم");
    }
}
