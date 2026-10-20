package com.supermarket.common.exception;

import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GL: the system is mainly Arabic. Every error comes back in the language of the screen that sent the
 * request (Accept-Language), telling the user what is wrong or what to do; no language means English.
 */
class LocalizedErrorMessagesIntegrationTest extends ApiIntegrationTest {

    private static final String ARABIC = "ar";
    private static final String ENGLISH = "en";

    @Test
    void fieldValidation_inArabic() {
        String admin = adminToken();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10");
        body.remove("costPrice");

        ResponseEntity<String> response = post("/api/products", body, admin, ARABIC);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("سعر التكلفة مطلوب");
        assertThat(data(response).get("costPrice").asText()).isEqualTo("سعر التكلفة مطلوب");
    }

    @Test
    void fieldValidation_inEnglish() {
        String admin = adminToken();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10");
        body.remove("costPrice");

        assertThat(message(post("/api/products", body, admin, ENGLISH))).isEqualTo("Cost price is required");
    }

    @Test
    void fieldValidation_withALimit_showsTheLimitInArabic() {
        ResponseEntity<String> response = post("/api/categories", Map.of("nameAr", "س".repeat(101)), adminToken(), ARABIC);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("يجب ألا يزيد الاسم العربي عن 100 حرفًا");
    }

    @Test
    void businessRule_inArabic_withTheDetailsFilledIn() {
        String admin = adminToken();
        String sku = "PC-" + suffix();
        long productId = createProduct(admin, productBody(createCategory(admin), sku, "PIECE", "5.00", "2"));

        ResponseEntity<String> sale = post("/api/sales", saleBody(List.of(line(productId, "3"))),
                cashierWithOpenSession(), ARABIC);

        assertThat(sale.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(sale)).isEqualTo("المخزون غير كافٍ للمنتج منتج " + sku + ": المتوفر 2 والمطلوب 3. "
                + "قلّل الكمية أو استلم مخزونًا إضافيًا أولًا");
    }

    @Test
    void businessRule_inEnglish_namesTheProductInEnglish() {
        String admin = adminToken();
        String sku = "PC-" + suffix();
        long productId = createProduct(admin, productBody(createCategory(admin), sku, "PIECE", "5.00", "2"));

        ResponseEntity<String> sale = post("/api/sales", saleBody(List.of(line(productId, "3"))),
                cashierWithOpenSession(), ENGLISH);

        assertThat(message(sale)).isEqualTo("Not enough stock of Product " + sku + ": 2 available, 3 requested. "
                + "Lower the quantity, or receive more stock first");
    }

    @Test
    void businessRule_forAProductWithoutAnEnglishName_usesItsArabicName() {
        String admin = adminToken();
        String sku = "PC-" + suffix();
        Map<String, Object> body = productBody(createCategory(admin), sku, "PIECE", "5.00", "2");
        body.remove("nameEn");
        long productId = createProduct(admin, body);

        ResponseEntity<String> sale = post("/api/sales", saleBody(List.of(line(productId, "3"))),
                cashierWithOpenSession(), ENGLISH);

        assertThat(message(sale)).isEqualTo("Not enough stock of منتج " + sku + ": 2 available, 3 requested. "
                + "Lower the quantity, or receive more stock first");
    }

    @Test
    void notFound_inArabic() {
        ResponseEntity<String> response = get("/api/products/999999", adminToken(), ARABIC);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(message(response)).isEqualTo("المنتج رقم 999999 غير موجود. حدّث الصفحة واختر منتجًا آخر");
    }

    @Test
    void wrongPassword_inArabic() {
        ResponseEntity<String> response = post("/api/auth/login",
                Map.of("username", "nobody-" + suffix(), "password", "wrong-password"), null, ARABIC);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(message(response)).isEqualTo("اسم المستخدم أو كلمة المرور غير صحيحة. تحقق منهما وحاول مرة أخرى، أو اطلب من المدير إعادة تعيين كلمة المرور");
    }

    @Test
    void notSignedIn_inArabic_evenThoughTheSecurityLayerAnswersBeforeAnyController() {
        ResponseEntity<String> response = get("/api/products", null, ARABIC);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(message(response)).isEqualTo("تم تسجيل خروجك. سجّل الدخول للمتابعة");
    }

    @Test
    void requestWithoutALanguage_getsEnglish() {
        ResponseEntity<String> response = get("/api/products/999999", adminToken());

        assertThat(message(response)).isEqualTo("Product #999999 no longer exists. Reload the page and choose another product");
    }
}
