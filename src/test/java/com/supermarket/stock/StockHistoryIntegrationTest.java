package com.supermarket.stock;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G2: sales and new products record their stock movements too, so a product's history explains its stock.
 */
class StockHistoryIntegrationTest extends ApiIntegrationTest {

    @Test
    void aSale_recordsASaleMovementPerLine_linkedToTheSale() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long tea = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "10"));
        long sugar = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "3.00", "5"));

        ResponseEntity<String> sale = post("/api/sales", saleBody(List.of(line(tea, "2"), line(sugar, "1"))),
                cashierWithOpenSession());
        long saleId = data(sale).get("id").asLong();

        JsonNode teaSale = history("productId=" + tea + "&type=SALE", admin).get(0);
        assertThat(teaSale.get("quantity").decimalValue()).isEqualByComparingTo("2");
        assertThat(teaSale.get("stockAfter").decimalValue()).isEqualByComparingTo("8");
        assertThat(teaSale.get("referenceType").asText()).isEqualTo("SALE");
        assertThat(teaSale.get("referenceId").asLong()).isEqualTo(saleId);
        assertThat(teaSale.get("employeeUsername").asText()).startsWith("cashier-");
        assertThat(history("productId=" + sugar + "&type=SALE", admin).get(0).get("stockAfter").decimalValue())
                .isEqualByComparingTo("4");
    }

    @Test
    void creatingAProductWithStock_recordsItAsAnOpeningBalance_andWithoutStockRecordsNothing() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long stocked = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "10"));
        long empty = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "0"));

        // the stock it starts with was not delivered by anyone: no supplier, no delivery
        JsonNode opening = history("productId=" + stocked, admin);
        assertThat(opening).hasSize(1);
        assertThat(opening.get(0).get("type").asText()).isEqualTo("OPENING_BALANCE");
        assertThat(opening.get(0).get("quantity").decimalValue()).isEqualByComparingTo("10");
        assertThat(opening.get(0).get("employeeUsername").asText()).startsWith("admin-");
        assertThat(opening.get(0).get("deliveryId").isNull()).isTrue();
        assertThat(history("productId=" + empty, admin)).isEmpty();
    }

    @Test
    void editingAProduct_cannotChangeItsStock() {
        String admin = adminToken();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10");
        long productId = createProduct(admin, body);

        Map<String, Object> edit = new HashMap<>(body);
        edit.put("stockQuantity", "999");
        edit.put("sellingPrice", "6.00");
        edit.put("isActive", true);
        ResponseEntity<String> updated = put("/api/products/" + productId, edit, admin);

        assertThat(updated.getStatusCode()).as(updated.getBody()).isEqualTo(HttpStatus.OK);
        assertThat(data(updated).get("sellingPrice").decimalValue()).isEqualByComparingTo("6.00");
        assertThat(data(updated).get("stockQuantity").decimalValue()).isEqualByComparingTo("10");
        assertThat(history("productId=" + productId, admin)).hasSize(1);
    }

    @Test
    void theStock_isAlwaysTheLatestMovementsStockAfter_andHistoryIsNewestFirst() {
        String admin = adminToken();
        long productId = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));
        receive(admin, productId, "5", "2.00");
        post("/api/stock-movements/adjust", Map.of("productId", productId, "type", "DAMAGE", "quantity", 2,
                "reason", "Dropped"), admin);
        post("/api/sales", saleBody(List.of(line(productId, "3"))), cashierWithOpenSession());

        JsonNode movements = history("productId=" + productId, admin);

        assertThat(types(movements)).containsExactly("SALE", "DAMAGE", "RECEIVE", "OPENING_BALANCE");
        // 10 on creation, +5 received = 15, -2 damaged = 13, -3 sold = 10
        assertThat(stockAfters(movements)).containsExactly("10", "13", "15", "10");
        assertThat(getProduct(productId, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("10");
    }

    @Test
    void history_filtersByType_andDateRange_andIsPaged() {
        String admin = adminToken();
        long productId = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));
        post("/api/stock-movements/adjust", Map.of("productId", productId, "type", "DAMAGE", "quantity", 1,
                "reason", "Torn"), admin);
        post("/api/stock-movements/adjust", Map.of("productId", productId, "type", "EXPIRED", "quantity", 1,
                "reason", "Old"), admin);
        String today = LocalDate.now().toString();
        String tomorrow = LocalDate.now().plusDays(1).toString();

        assertThat(types(history("productId=" + productId + "&type=DAMAGE", admin))).containsExactly("DAMAGE");
        assertThat(history("productId=" + productId + "&from=" + today + "&to=" + today, admin)).hasSize(3);
        assertThat(history("productId=" + productId + "&from=" + tomorrow, admin)).isEmpty();

        ResponseEntity<String> firstPage = get("/api/stock-movements?productId=" + productId + "&size=2", admin);
        assertThat(data(firstPage).get("items")).hasSize(2);
        assertThat(data(firstPage).get("meta").get("totalElements").asInt()).isEqualTo(3);
    }

    private JsonNode history(String query, String admin) {
        ResponseEntity<String> response = get("/api/stock-movements?" + query, admin);
        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.OK);
        return data(response).get("items");
    }

    private static List<String> types(JsonNode movements) {
        List<String> types = new ArrayList<>();
        movements.forEach(m -> types.add(m.get("type").asText()));
        return types;
    }

    private static List<String> stockAfters(JsonNode movements) {
        List<String> stock = new ArrayList<>();
        movements.forEach(m -> stock.add(m.get("stockAfter").decimalValue().stripTrailingZeros().toPlainString()));
        return stock;
    }
}
