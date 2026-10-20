package com.supermarket.delivery;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G2.5: goods arrive as a delivery: one supplier, an invoice number and many product lines, saved at once.
 * Every line adds to stock as its own receipt linked to the delivery; nothing is saved if any line is wrong.
 */
class DeliveryIntegrationTest extends ApiIntegrationTest {

    // --- receiving ---

    @Test
    void aDelivery_addsEachLineToStock_andRecordsItsTotal() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long tea = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "10"));
        long cheese = createProduct(admin, productBody(categoryId, numericSku(), "KILOGRAM", "80.00", "1.250"));
        long supplierId = createSupplier(admin);

        ResponseEntity<String> response = receiveDelivery(admin, deliveryBody(supplierId, null, "INV-778", List.of(
                deliveryLine(tea, "24", "3.40"),
                deliveryLine(cheese, "2.5", "61.35"))), null);

        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.CREATED);
        JsonNode delivery = data(response);
        assertThat(delivery.get("deliveryNumber").asText())
                .matches("DLV-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-\\d{4}");
        assertThat(delivery.get("supplierId").asLong()).isEqualTo(supplierId);
        assertThat(delivery.get("invoiceNumber").asText()).isEqualTo("INV-778");
        assertThat(delivery.get("status").asText()).isEqualTo("RECEIVED");
        assertThat(delivery.get("createdByUsername").asText()).startsWith("admin-");
        // 24 x 3.40 = 81.60, 2.5 x 61.35 = 153.375 -> 153.38; total 234.98
        assertThat(delivery.get("totalCost").decimalValue()).isEqualByComparingTo("234.98");
        assertThat(delivery.get("lines")).hasSize(2);
        assertThat(delivery.get("lines").get(1).get("lineTotal").decimalValue()).isEqualByComparingTo("153.38");
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("34");
        assertThat(getProduct(cheese, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("3.750");
    }

    @Test
    void eachLine_becomesTheProductsCostPrice() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));

        receiveDelivery(admin, deliveryBody(createSupplier(admin), null, null, List.of(deliveryLine(tea, "10", "3.40"))), null);

        assertThat(getProduct(tea, admin).get("costPrice").decimalValue()).isEqualByComparingTo("3.40");
    }

    @Test
    void eachLine_isAReceiptInTheProductsHistory_linkedToItsDelivery() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10"));
        long supplierId = createSupplier(admin);
        JsonNode supplier = data(get("/api/suppliers/" + supplierId, admin));

        JsonNode delivery = data(receiveDelivery(admin,
                deliveryBody(supplierId, null, "INV-9", List.of(deliveryLine(tea, "6", "2.50"))), null));

        JsonNode receipt = history("productId=" + tea + "&type=RECEIVE", admin).get(0);
        assertThat(receipt.get("quantity").decimalValue()).isEqualByComparingTo("6");
        assertThat(receipt.get("stockAfter").decimalValue()).isEqualByComparingTo("16");
        assertThat(receipt.get("unitCost").decimalValue()).isEqualByComparingTo("2.50");
        assertThat(receipt.get("deliveryId").asLong()).isEqualTo(delivery.get("id").asLong());
        assertThat(receipt.get("deliveryNumber").asText()).isEqualTo(delivery.get("deliveryNumber").asText());
        assertThat(receipt.get("supplierNameAr").asText()).isEqualTo(supplier.get("nameAr").asText());
        assertThat(receipt.get("invoiceNumber").asText()).isEqualTo("INV-9");
        assertThat(receipt.get("employeeUsername").asText()).startsWith("admin-");
    }

    @Test
    void deliveryNumbers_countUpWithinTheDay() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long supplierId = createSupplier(admin);

        String first = data(receiveDelivery(admin, deliveryBody(supplierId, null, null, List.of(deliveryLine(tea, "1", "1.00"))), null))
                .get("deliveryNumber").asText();
        String second = data(receiveDelivery(admin, deliveryBody(supplierId, null, null, List.of(deliveryLine(tea, "1", "1.00"))), null))
                .get("deliveryNumber").asText();

        assertThat(Integer.parseInt(second.substring(13))).isEqualTo(Integer.parseInt(first.substring(13)) + 1);
    }

    @Test
    void aDelivery_canBeFoundAgain_withItsLines() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long supplierId = createSupplier(admin);
        long id = data(receiveDelivery(admin, deliveryBody(supplierId, null, "INV-1", List.of(deliveryLine(tea, "3", "2.00"))), null))
                .get("id").asLong();

        JsonNode found = data(get("/api/deliveries/" + id, admin));
        JsonNode listed = data(get("/api/deliveries?supplierId=" + supplierId, admin)).get("items");

        assertThat(found.get("lines").get(0).get("productId").asLong()).isEqualTo(tea);
        assertThat(found.get("lines").get(0).get("quantity").decimalValue()).isEqualByComparingTo("3");
        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).get("id").asLong()).isEqualTo(id);
        assertThat(listed.get(0).get("lineCount").asInt()).isEqualTo(1);
        assertThat(listed.get(0).get("totalCost").decimalValue()).isEqualByComparingTo("6.00");
    }

    // --- New external supplier ---

    @Test
    void fromNewExternalSupplier_aNoteSayingWhoDelivered_isRequired() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long external = externalSupplier(admin).get("id").asLong();

        ResponseEntity<String> noNote = receiveDelivery(admin, deliveryBody(external, " ", null, List.of(deliveryLine(tea, "5", "2.00"))), null);
        ResponseEntity<String> arabic = receiveDelivery(admin, deliveryBody(external, null, null, List.of(deliveryLine(tea, "5", "2.00"))), "ar");
        ResponseEntity<String> withNote = receiveDelivery(admin,
                deliveryBody(external, "Hassan, 01001234567", null, List.of(deliveryLine(tea, "5", "2.00"))), null);

        assertThat(noNote.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(noNote)).isEqualTo("New external supplier needs a note saying who delivered the goods. "
                + "Enter their name and phone in the note");
        assertThat(message(arabic)).isEqualTo("المورد الخارجي الجديد يحتاج إلى ملاحظة توضح من سلّم البضاعة. "
                + "اكتب اسمه ورقم هاتفه في الملاحظة");
        assertThat(withNote.getStatusCode()).as(withNote.getBody()).isEqualTo(HttpStatus.CREATED);
        assertThat(data(withNote).get("supplierNote").asText()).isEqualTo("Hassan, 01001234567");
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("5");
    }

    // --- what is rejected, saying which line and how to fix it ---

    @Test
    void aDeliveryWithoutASupplierOrLines_isRejected() {
        String admin = adminToken();

        ResponseEntity<String> noSupplier = receiveDelivery(admin, deliveryBody(null, null, null,
                List.of(deliveryLine(1L, "1", "1.00"))), null);
        ResponseEntity<String> noLines = receiveDelivery(admin, deliveryBody(createSupplier(admin), null, null, List.of()), "ar");

        assertThat(message(noSupplier)).isEqualTo("Choose the supplier who delivered the goods");
        assertThat(message(noLines)).isEqualTo("أضف منتجًا واحدًا على الأقل إلى التوريد");
    }

    @Test
    void aLineWithoutAQuantityOrUnitCost_isRejected_namingTheLine() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long tea = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "0"));
        String sugarSku = "PC-" + suffix();
        long sugar = createProduct(admin, productBody(categoryId, sugarSku, "PIECE", "3.00", "0"));
        long supplierId = createSupplier(admin);

        assertThat(message(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(tea, "1", "1.00"), deliveryLine(sugar, "4", null))), null)))
                .isEqualTo("Line 2: Product " + sugarSku + " has no unit cost. Enter the price paid for one unit");
        assertThat(message(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(tea, "1", "1.00"), deliveryLine(sugar, "4", null))), "ar")))
                .isEqualTo("السطر 2: المنتج منتج " + sugarSku + " بدون سعر تكلفة. أدخل السعر المدفوع للوحدة الواحدة");
        assertThat(message(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(sugar, null, "2.00"))), null)))
                .isEqualTo("Line 1: Product " + sugarSku + " has no quantity. Enter the quantity received");
        assertThat(message(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(sugar, "0", "2.00"))), null)))
                .isEqualTo("Line 1: the quantity of Product " + sugarSku + " must be more than 0, with at most 3 decimals. Correct the quantity");
        assertThat(message(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(sugar, "2", "-1"))), null)))
                .isEqualTo("Line 1: the unit cost of Product " + sugarSku + " must be more than 0, with at most 2 decimals. Correct the unit cost");
        assertThat(message(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(sugar, "2", "1.005"))), null)))
                .isEqualTo("Line 1: the unit cost of Product " + sugarSku + " must be more than 0, with at most 2 decimals. Correct the unit cost");
    }

    @Test
    void aFractionalQuantityOfACountedProduct_isRejected_namingTheLine() {
        String admin = adminToken();
        String sku = "PC-" + suffix();
        long soap = createProduct(admin, productBody(createCategory(admin), sku, "PIECE", "10.00", "0"));

        ResponseEntity<String> response = receiveDelivery(admin, deliveryBody(createSupplier(admin), null, null,
                List.of(deliveryLine(soap, "2.5", "4.00"))), null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("Line 1: Product " + sku + " is counted in whole units. Enter a whole number as the quantity");
    }

    @Test
    void theSameProductOnTwoLines_isRejected() {
        String admin = adminToken();
        String sku = "PC-" + suffix();
        long tea = createProduct(admin, productBody(createCategory(admin), sku, "PIECE", "5.00", "0"));

        ResponseEntity<String> response = receiveDelivery(admin, deliveryBody(createSupplier(admin), null, null,
                List.of(deliveryLine(tea, "1", "1.00"), deliveryLine(tea, "2", "1.00"))), null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("Line 2: Product " + sku + " is already on line 1. "
                + "Add the quantity to line 1 and remove this line");
    }

    @Test
    void aProductThatIsMissingOrDeactivated_isRejected() {
        String admin = adminToken();
        String sku = "PC-" + suffix();
        long old = createProduct(admin, productBody(createCategory(admin), sku, "PIECE", "5.00", "0"));
        delete("/api/products/" + old, admin);
        long supplierId = createSupplier(admin);

        assertThat(message(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(999999L, "1", "1.00"))), null)))
                .isEqualTo("Line 1: product #999999 no longer exists. Remove the line and add the product again");
        assertThat(message(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(old, "1", "1.00"))), null)))
                .isEqualTo("Line 1: Product " + sku + " is deactivated. Activate the product first, or remove the line");
        assertThat(message(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(null, "1", "1.00"))), null)))
                .isEqualTo("Line 1 has no product. Choose a product, or remove the line");
    }

    @Test
    void aSupplierThatIsMissingOrDeactivated_isRejected() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long gone = createSupplier(admin);
        String goneName = data(get("/api/suppliers/" + gone, admin)).get("nameEn").asText();
        delete("/api/suppliers/" + gone, admin);

        assertThat(message(receiveDelivery(admin, deliveryBody(999999L, null, null, List.of(deliveryLine(tea, "1", "1.00"))), null)))
                .isEqualTo("Supplier #999999 no longer exists. Reload the page and choose another supplier");
        assertThat(message(receiveDelivery(admin, deliveryBody(gone, null, null, List.of(deliveryLine(tea, "1", "1.00"))), null)))
                .isEqualTo(goneName + " is deactivated. Choose another supplier, or activate this one first");
    }

    @Test
    void whenAnyLineIsWrong_nothingIsSaved_andNoStockChanges() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long tea = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "10"));
        long soap = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "10.00", "4"));
        long supplierId = createSupplier(admin);

        ResponseEntity<String> response = receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(tea, "6", "2.00"), deliveryLine(soap, "1.5", "4.00"))), null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("10");
        assertThat(history("productId=" + tea + "&type=RECEIVE", admin)).isEmpty();
        assertThat(data(get("/api/deliveries?supplierId=" + supplierId, admin)).get("items")).isEmpty();
    }

    @Test
    void aDeliveryThatDoesNotExist_isNotFound() {
        ResponseEntity<String> response = get("/api/deliveries/999999", adminToken());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(message(response)).isEqualTo("Delivery #999999 no longer exists. Reload the page");
    }

    // --- the supplier a product last came from ---

    @Test
    void theSupplierAProductLastCameFrom_isOfferedFirst() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long first = createSupplier(admin);
        long latest = createSupplier(admin);
        receiveDelivery(admin, deliveryBody(first, null, null, List.of(deliveryLine(tea, "1", "1.00"))), null);
        receiveDelivery(admin, deliveryBody(latest, null, null, List.of(deliveryLine(tea, "1", "1.00"))), null);
        // a later delivery from someone not saved yet does not count: the screen pre-fills a real supplier
        receiveDelivery(admin, deliveryBody(externalSupplier(admin).get("id").asLong(), "Walk-in seller", null,
                List.of(deliveryLine(tea, "1", "1.00"))), null);

        JsonNode lastSupplier = data(get("/api/deliveries/last-supplier?productId=" + tea, admin));

        assertThat(lastSupplier.get("id").asLong()).isEqualTo(latest);
    }

    @Test
    void aProductNeverDelivered_hasNoLastSupplier() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));

        ResponseEntity<String> response = get("/api/deliveries/last-supplier?productId=" + tea, admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(response)).as(response.getBody()).isNull();
    }

    // --- who may do this ---

    @Test
    void cashiers_cannotReceiveOrSeeDeliveries() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long supplierId = createSupplier(admin);
        String cashier = cashierWithOpenSession();

        assertThat(receiveDelivery(cashier, deliveryBody(supplierId, null, null, List.of(deliveryLine(tea, "1", "1.00"))), null)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/deliveries", cashier).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/deliveries/last-supplier?productId=" + tea, cashier).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("0");
    }

    private JsonNode history(String query, String token) {
        return data(get("/api/stock-movements?" + query, token)).get("items");
    }
}
