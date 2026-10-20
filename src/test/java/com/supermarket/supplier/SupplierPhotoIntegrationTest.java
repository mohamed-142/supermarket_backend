package com.supermarket.supplier;

import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G2.5: a supplier can have a photo. Only real JPEG, PNG or WebP images up to 2 MB are kept, judged by
 * their content rather than their name; they are served to signed-in admins only.
 */
class SupplierPhotoIntegrationTest extends ApiIntegrationTest {

    @Test
    void anAdmin_uploadsASupplierPhoto_andGetsItBack() {
        String admin = adminToken();
        long id = createSupplier(admin);
        byte[] png = png(500);

        ResponseEntity<String> uploaded = upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image",
                "file", "camera-shot.bin", png, admin, null);

        assertThat(uploaded.getStatusCode()).as(uploaded.getBody()).isEqualTo(HttpStatus.OK);
        assertThat(data(uploaded).get("hasImage").asBoolean()).isTrue();
        ResponseEntity<byte[]> photo = download("/api/suppliers/" + id + "/image", admin);
        assertThat(photo.getStatusCode()).isEqualTo(HttpStatus.OK);
        // the type comes from the content: the name and declared type said nothing about PNG
        assertThat(photo.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(photo.getBody()).isEqualTo(png);
    }

    @Test
    void uploadingAgain_replacesThePhoto() {
        String admin = adminToken();
        long id = createSupplier(admin);
        upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image", "file", "old.png", png(100), admin, null);
        byte[] jpeg = jpeg(300);

        upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image", "file", "new.jpg", jpeg, admin, null);

        ResponseEntity<byte[]> photo = download("/api/suppliers/" + id + "/image", admin);
        assertThat(photo.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_JPEG);
        assertThat(photo.getBody()).isEqualTo(jpeg);
    }

    @Test
    void aFileThatIsNotAPhoto_isRejected_evenWhenNamedLikeOne() {
        String admin = adminToken();
        long id = createSupplier(admin);
        byte[] text = "just some text, not a picture".getBytes();

        ResponseEntity<String> english = upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image",
                "file", "photo.jpg", text, admin, null);
        ResponseEntity<String> arabic = upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image",
                "file", "photo.jpg", text, admin, "ar");

        assertThat(english.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(english)).isEqualTo("photo.jpg is not a JPEG, PNG or WebP photo. Choose a photo in one of those formats");
        assertThat(message(arabic)).isEqualTo("الملف photo.jpg ليس صورة JPEG أو PNG أو WebP. اختر صورة بإحدى هذه الصيغ");
        assertThat(data(get("/api/suppliers/" + id, admin)).get("hasImage").asBoolean()).isFalse();
    }

    @Test
    void aPhotoOver2MB_isRejected_withItsSize() {
        String admin = adminToken();
        long id = createSupplier(admin);

        ResponseEntity<String> response = upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image",
                "file", "big.webp", webp(2_500_000), admin, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("big.webp is 2.4 MB, larger than the 2 MB limit. "
                + "Choose a smaller photo, or take it again at a lower resolution");
    }

    @Test
    void aPhotoOfExactly2MB_isAccepted() {
        String admin = adminToken();
        long id = createSupplier(admin);

        ResponseEntity<String> response = upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image",
                "file", "max.jpg", jpeg(2 * 1024 * 1024), admin, null);

        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void aSupplierWithoutAPhoto_saysSo() {
        String admin = adminToken();
        long id = createSupplier(admin);
        String name = data(get("/api/suppliers/" + id, admin)).get("nameEn").asText();

        ResponseEntity<String> response = get("/api/suppliers/" + id + "/image", admin);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(message(response)).isEqualTo(name + " has no photo. Upload one from the supplier page");
    }

    @Test
    void anAdmin_removesASupplierPhoto() {
        String admin = adminToken();
        long id = createSupplier(admin);
        upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image", "file", "p.png", png(100), admin, null);

        assertThat(delete("/api/suppliers/" + id + "/image", admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        assertThat(data(get("/api/suppliers/" + id, admin)).get("hasImage").asBoolean()).isFalse();
    }

    @Test
    void cashiers_cannotUploadOrSeeSupplierPhotos() {
        String admin = adminToken();
        long id = createSupplier(admin);
        upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image", "file", "p.png", png(100), admin, null);
        String cashier = cashierWithOpenSession();

        assertThat(upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image", "file", "p.png", png(100), cashier, null)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/suppliers/" + id + "/image", cashier).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void signedOutVisitors_cannotSeeSupplierPhotos() {
        String admin = adminToken();
        long id = createSupplier(admin);
        upload(HttpMethod.PUT, "/api/suppliers/" + id + "/image", "file", "p.png", png(100), admin, null);

        assertThat(get("/api/suppliers/" + id + "/image", null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    // --- image bytes: a real signature followed by filler, as big as a test needs ---

    protected static byte[] png(int size) {
        return withSignature(size, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
    }

    protected static byte[] jpeg(int size) {
        return withSignature(size, 0xFF, 0xD8, 0xFF, 0xE0);
    }

    protected static byte[] webp(int size) {
        return withSignature(size, 'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P');
    }

    private static byte[] withSignature(int size, int... signature) {
        byte[] bytes = new byte[size];
        Arrays.fill(bytes, (byte) 7);
        for (int i = 0; i < signature.length; i++) {
            bytes[i] = (byte) signature[i];
        }
        return bytes;
    }
}
