package com.supermarket.delivery;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G2.5: fixing a saved delivery. One recorded under "New external supplier" is moved to the real supplier
 * once that supplier is saved; any delivery can be cancelled with a reason if its goods are still in stock.
 * A delivery is never edited: a wrong one is cancelled and entered again.
 */
class DeliveryCorrectionIntegrationTest extends ApiIntegrationTest {

    // --- moving from New external supplier to the real supplier ---

    @Test
    void aDeliveryFromNewExternalSupplier_isMovedToTheRealSupplier_keepingItsNote() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        JsonNode delivery = data(receiveDelivery(admin, deliveryBody(externalSupplier(admin).get("id").asLong(),
                "Hassan, 01001234567", null, List.of(deliveryLine(tea, "4", "2.00"))), null));
        long real = createSupplier(admin);

        ResponseEntity<String> moved = put("/api/deliveries/" + delivery.get("id").asLong() + "/supplier",
                Map.of("supplierId", real), admin);

        assertThat(moved.getStatusCode()).as(moved.getBody()).isEqualTo(HttpStatus.OK);
        assertThat(data(moved).get("supplierId").asLong()).isEqualTo(real);
        assertThat(data(moved).get("supplierNote").asText()).isEqualTo("Hassan, 01001234567");
        JsonNode receipt = data(get("/api/stock-movements?type=RECEIVE&productId=" + tea, admin)).get("items").get(0);
        assertThat(receipt.get("supplierNameAr").asText()).isEqualTo(data(get("/api/suppliers/" + real, admin)).get("nameAr").asText());
        assertThat(data(get("/api/deliveries/last-supplier?productId=" + tea, admin)).get("id").asLong()).isEqualTo(real);
    }

    @Test
    void aDeliveryFromARealSupplier_cannotBeMoved() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long supplierId = createSupplier(admin);
        String supplierName = data(get("/api/suppliers/" + supplierId, admin)).get("nameEn").asText();
        JsonNode delivery = data(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(tea, "4", "2.00"))), null));

        ResponseEntity<String> moved = put("/api/deliveries/" + delivery.get("id").asLong() + "/supplier",
                Map.of("supplierId", createSupplier(admin)), admin);

        assertThat(moved.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(moved)).isEqualTo("Delivery " + delivery.get("deliveryNumber").asText() + " is recorded under "
                + supplierName + ", so its supplier cannot be changed. "
                + "If it came from someone else, cancel it and receive it again under the right supplier");
        assertThat(data(get("/api/deliveries/" + delivery.get("id").asLong(), admin)).get("supplierId").asLong()).isEqualTo(supplierId);
    }

    @Test
    void aDeliveryIsMovedOnlyToARealActiveSupplier() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long external = externalSupplier(admin).get("id").asLong();
        JsonNode delivery = data(receiveDelivery(admin, deliveryBody(external, "Walk-in", null,
                List.of(deliveryLine(tea, "1", "2.00"))), null));
        String url = "/api/deliveries/" + delivery.get("id").asLong() + "/supplier";
        long gone = createSupplier(admin);
        String goneName = data(get("/api/suppliers/" + gone, admin)).get("nameEn").asText();
        delete("/api/suppliers/" + gone, admin);

        assertThat(message(put(url, Map.of("supplierId", external), admin)))
                .isEqualTo("Delivery " + delivery.get("deliveryNumber").asText() + " is already under New external supplier. "
                        + "Choose the real supplier to move it to");
        assertThat(message(put(url, Map.of("supplierId", gone), admin)))
                .isEqualTo(goneName + " is deactivated. Choose another supplier, or activate this one first");
        assertThat(message(put(url, new HashMap<>(), admin))).isEqualTo("Choose the supplier to move the delivery to");
    }

    // --- cancelling ---

    @Test
    void cancellingADelivery_takesItsGoodsBackOutOfStock_andKeepsItForTheRecord() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long tea = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "10"));
        long cheese = createProduct(admin, productBody(categoryId, numericSku(), "KILOGRAM", "80.00", "0"));
        JsonNode delivery = data(receiveDelivery(admin, deliveryBody(createSupplier(admin), null, "INV-3", List.of(
                deliveryLine(tea, "24", "3.40"), deliveryLine(cheese, "2.5", "60.00"))), null));
        long id = delivery.get("id").asLong();

        ResponseEntity<String> cancelled = post("/api/deliveries/" + id + "/cancel",
                Map.of("reason", "Wrong quantities entered"), admin);

        assertThat(cancelled.getStatusCode()).as(cancelled.getBody()).isEqualTo(HttpStatus.OK);
        JsonNode result = data(cancelled);
        assertThat(result.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(result.get("cancelReason").asText()).isEqualTo("Wrong quantities entered");
        assertThat(result.get("cancelledByUsername").asText()).startsWith("admin-");
        assertThat(result.get("cancelledAt").isNull()).isFalse();
        // the delivery keeps its lines and total for the record
        assertThat(result.get("lines")).hasSize(2);
        assertThat(result.get("totalCost").decimalValue()).isEqualByComparingTo("231.60");
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("10");
        assertThat(getProduct(cheese, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("0");
        JsonNode reversal = data(get("/api/stock-movements?type=DELIVERY_CANCELLED&productId=" + tea, admin)).get("items").get(0);
        assertThat(reversal.get("quantity").decimalValue()).isEqualByComparingTo("24");
        assertThat(reversal.get("stockAfter").decimalValue()).isEqualByComparingTo("10");
        assertThat(reversal.get("deliveryId").asLong()).isEqualTo(id);
        assertThat(reversal.get("reason").asText()).isEqualTo("Wrong quantities entered");
    }

    @Test
    void aDeliveryWhoseGoodsWereAlreadySold_cannotBeCancelled_andNothingChanges() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long tea = createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "0"));
        String sugarSku = "PC-" + suffix();
        long sugar = createProduct(admin, productBody(categoryId, sugarSku, "PIECE", "3.00", "0"));
        JsonNode delivery = data(receiveDelivery(admin, deliveryBody(createSupplier(admin), null, null, List.of(
                deliveryLine(tea, "6", "2.00"), deliveryLine(sugar, "5", "1.50"))), null));
        post("/api/sales", saleBody(List.of(line(sugar, "2"))), cashierWithOpenSession());

        ResponseEntity<String> english = post("/api/deliveries/" + delivery.get("id").asLong() + "/cancel",
                Map.of("reason", "Supplier took it back"), admin);
        ResponseEntity<String> arabic = post("/api/deliveries/" + delivery.get("id").asLong() + "/cancel",
                Map.of("reason", "Supplier took it back"), admin, "ar");

        String number = delivery.get("deliveryNumber").asText();
        assertThat(english.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(english)).isEqualTo("Delivery " + number + " cannot be cancelled: Product " + sugarSku
                + " has only 3 in stock, but the delivery added 5. "
                + "Leave the delivery as it is, and correct the stock with an adjustment instead");
        assertThat(message(arabic)).isEqualTo("لا يمكن إلغاء التوريد " + number + ": المتوفر من المنتج منتج " + sugarSku
                + " هو 3 فقط، بينما أضاف التوريد 5. اترك التوريد كما هو وصحّح المخزون بتسوية بدلًا من ذلك");
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("6");
        assertThat(getProduct(sugar, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("3");
        assertThat(data(get("/api/deliveries/" + delivery.get("id").asLong(), admin)).get("status").asText()).isEqualTo("RECEIVED");
    }

    @Test
    void aDeliveryIsCancelledOnce_andOnlyWithAReason() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        JsonNode delivery = data(receiveDelivery(admin, deliveryBody(createSupplier(admin), null, null,
                List.of(deliveryLine(tea, "6", "2.00"))), null));
        String url = "/api/deliveries/" + delivery.get("id").asLong() + "/cancel";

        assertThat(message(post(url, Map.of("reason", " "), admin))).isEqualTo("Enter why the delivery is cancelled");
        assertThat(post(url, Map.of("reason", "Duplicate entry"), admin).getStatusCode()).isEqualTo(HttpStatus.OK);
        ResponseEntity<String> again = post(url, Map.of("reason", "Duplicate entry"), admin);

        assertThat(again.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(again)).isEqualTo("Delivery " + delivery.get("deliveryNumber").asText()
                + " is already cancelled. Reload the page to see its current state");
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void aCancelledDelivery_noLongerSetsTheLastSupplier() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long earlier = createSupplier(admin);
        receiveDelivery(admin, deliveryBody(earlier, null, null, List.of(deliveryLine(tea, "2", "2.00"))), null);
        JsonNode wrong = data(receiveDelivery(admin, deliveryBody(createSupplier(admin), null, null,
                List.of(deliveryLine(tea, "2", "2.00"))), null));

        post("/api/deliveries/" + wrong.get("id").asLong() + "/cancel", Map.of("reason", "Wrong supplier"), admin);

        assertThat(data(get("/api/deliveries/last-supplier?productId=" + tea, admin)).get("id").asLong()).isEqualTo(earlier);
    }

    // --- who may do this ---

    @Test
    void cashiers_cannotMoveOrCancelDeliveries() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        JsonNode delivery = data(receiveDelivery(admin, deliveryBody(externalSupplier(admin).get("id").asLong(),
                "Walk-in", null, List.of(deliveryLine(tea, "6", "2.00"))), null));
        long id = delivery.get("id").asLong();
        long real = createSupplier(admin);
        String cashier = cashierWithOpenSession();

        assertThat(put("/api/deliveries/" + id + "/supplier", Map.of("supplierId", real), cashier).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(post("/api/deliveries/" + id + "/cancel", Map.of("reason", "Mine"), cashier).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("6");
    }
}
