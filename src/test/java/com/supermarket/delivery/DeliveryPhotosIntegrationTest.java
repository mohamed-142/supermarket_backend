package com.supermarket.delivery;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static com.supermarket.common.TestImages.png;
import static com.supermarket.common.TestImages.jpeg;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * G2.5: up to 3 photos of the supplier's invoice are saved with the delivery, in the same operation.
 * A wrong photo stops the whole delivery, like a wrong line.
 */
class DeliveryPhotosIntegrationTest extends ApiIntegrationTest {

    @Test
    void invoicePhotos_areSavedWithTheDelivery_andCanBeViewed() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        byte[] front = jpeg(4000);
        byte[] back = png(3000);

        ResponseEntity<String> response = receiveDelivery(admin, deliveryBody(createSupplier(admin), null, "INV-5",
                List.of(deliveryLine(tea, "2", "1.00"))), null, front, back);

        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.CREATED);
        JsonNode delivery = data(response);
        assertThat(delivery.get("photoIds")).hasSize(2);
        String photos = "/api/deliveries/" + delivery.get("id").asLong() + "/photos/";
        ResponseEntity<byte[]> first = download(photos + delivery.get("photoIds").get(0).asLong(), admin);
        ResponseEntity<byte[]> second = download(photos + delivery.get("photoIds").get(1).asLong(), admin);
        assertThat(first.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_JPEG);
        assertThat(first.getBody()).isEqualTo(front);
        assertThat(second.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(second.getBody()).isEqualTo(back);
    }

    @Test
    void aFourthPhoto_isRejected_andNothingIsSaved() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long supplierId = createSupplier(admin);

        ResponseEntity<String> english = receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(tea, "2", "1.00"))), null, jpeg(100), jpeg(100), jpeg(100), jpeg(100));
        ResponseEntity<String> arabic = receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(tea, "2", "1.00"))), "ar", jpeg(100), jpeg(100), jpeg(100), jpeg(100));

        assertThat(english.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(english)).isEqualTo("4 photos are attached, but a delivery can have at most 3. Remove 1 of them");
        assertThat(message(arabic)).isEqualTo("تم إرفاق 4 صور، والحد الأقصى للتوريد 3 صور. احذف 1 منها");
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("0");
        assertThat(data(get("/api/deliveries?supplierId=" + supplierId, admin)).get("items")).isEmpty();
    }

    @Test
    void aPhotoThatIsNotAnImageOrTooBig_stopsTheDelivery() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long supplierId = createSupplier(admin);

        ResponseEntity<String> notImage = receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(tea, "2", "1.00"))), null, jpeg(100), "not a photo".getBytes());
        ResponseEntity<String> tooBig = receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(tea, "2", "1.00"))), null, png(3 * 1024 * 1024));

        assertThat(message(notImage)).isEqualTo("invoice-2.jpg is not a JPEG, PNG or WebP photo. Choose a photo in one of those formats");
        assertThat(message(tooBig)).isEqualTo("invoice-1.jpg is 3 MB, larger than the 2 MB limit. "
                + "Choose a smaller photo, or take it again at a lower resolution");
        assertThat(getProduct(tea, admin).get("stockQuantity").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void aPhotoOfAnotherDelivery_isNotFoundThroughThisOne() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        long supplierId = createSupplier(admin);
        JsonNode withPhoto = data(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(tea, "1", "1.00"))), null, jpeg(100)));
        JsonNode other = data(receiveDelivery(admin, deliveryBody(supplierId, null, null,
                List.of(deliveryLine(tea, "1", "1.00"))), null));
        long photoId = withPhoto.get("photoIds").get(0).asLong();

        ResponseEntity<String> response = get("/api/deliveries/" + other.get("id").asLong() + "/photos/" + photoId, admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(message(response)).isEqualTo("Photo #" + photoId + " is not one of the photos of delivery "
                + other.get("deliveryNumber").asText() + ". Reload the delivery");
    }

    @Test
    void cashiers_cannotSeeInvoicePhotos() {
        String admin = adminToken();
        long tea = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "0"));
        JsonNode delivery = data(receiveDelivery(admin, deliveryBody(createSupplier(admin), null, null,
                List.of(deliveryLine(tea, "1", "1.00"))), null, jpeg(100)));

        ResponseEntity<String> response = get("/api/deliveries/" + delivery.get("id").asLong() + "/photos/"
                + delivery.get("photoIds").get(0).asLong(), cashierWithOpenSession());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
