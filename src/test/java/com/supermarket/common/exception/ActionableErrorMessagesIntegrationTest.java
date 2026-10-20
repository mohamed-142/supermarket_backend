package com.supermarket.common.exception;

import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every error tells the cashier or admin what went wrong and what to do about it, in the screen's language,
 * so they can solve it themselves.
 */
class ActionableErrorMessagesIntegrationTest extends ApiIntegrationTest {

    private static final String ARABIC = "ar";

    @Test
    void notEnoughStockToSell_saysHowMuchThereIs_andWhatToDo() {
        String admin = adminToken();
        String sku = "PC-" + suffix();
        long productId = createProduct(admin, productBody(createCategory(admin), sku, "PIECE", "5.00", "2"));
        String cashier = cashierWithOpenSession();
        Map<String, Object> sale = saleBody(List.of(line(productId, "3")));

        assertThat(message(post("/api/sales", sale, cashier))).isEqualTo(
                "Not enough stock of Product " + sku + ": 2 available, 3 requested. "
                        + "Lower the quantity, or receive more stock first");
        assertThat(message(post("/api/sales", sale, cashier, ARABIC))).isEqualTo(
                "المخزون غير كافٍ للمنتج منتج " + sku + ": المتوفر 2 والمطلوب 3. "
                        + "قلّل الكمية أو استلم مخزونًا إضافيًا أولًا");
    }

    @Test
    void discountAboveTheSubtotal_saysTheMaximumAllowed() {
        String admin = adminToken();
        long productId = createProduct(admin, productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "9"));
        Map<String, Object> sale = new HashMap<>(saleBody(List.of(line(productId, "2"))));
        sale.put("discount", "15");

        assertThat(message(post("/api/sales", sale, cashierWithOpenSession()))).isEqualTo(
                "The discount (15) is more than the subtotal (10). Enter a discount of 10 or less");
    }

    @Test
    void sellingADeactivatedProduct_saysToRemoveItOrAskForItToBeActivated() {
        String admin = adminToken();
        String sku = "PC-" + suffix();
        long productId = createProduct(admin, productBody(createCategory(admin), sku, "PIECE", "5.00", "9"));
        delete("/api/products/" + productId, admin);

        assertThat(message(post("/api/sales", saleBody(List.of(line(productId, "1"))), cashierWithOpenSession())))
                .isEqualTo("Product " + sku + " is not available for sale because it is deactivated. "
                        + "Remove it from the cart, or ask an administrator to activate it");
    }

    @Test
    void anUnknownScannedCode_saysToScanAgainOrSearchByName() {
        assertThat(message(get("/api/products/scan/0000000", adminToken()))).isEqualTo(
                "No product matches the scanned code 0000000. Scan it again, or search for the product by name");
    }

    @Test
    void aDuplicateCategoryName_saysToPickAnotherOrEditTheExistingOne() {
        String admin = adminToken();
        String arabic = "ألبان " + suffix();
        post("/api/categories", Map.of("nameAr", arabic), admin);

        assertThat(message(post("/api/categories", Map.of("nameAr", arabic), admin))).isEqualTo(
                "A category named \"" + arabic + "\" already exists. Use a different name, or edit the existing category");
        assertThat(message(post("/api/categories", Map.of("nameAr", arabic), admin, ARABIC))).isEqualTo(
                "توجد فئة باسم \"" + arabic + "\" بالفعل. استخدم اسمًا آخر أو عدّل الفئة الموجودة");
    }

    @Test
    void deletingACategoryWithProducts_saysToMoveThemFirst() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        createProduct(admin, productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "1"));

        assertThat(message(delete("/api/categories/" + categoryId, admin))).isEqualTo(
                "This category still has products, so it cannot be deleted. Move its products to another category first");
    }

    @Test
    void aWrongPassword_saysToCheckItOrAskForAReset() {
        Map<String, Object> login = Map.of("username", "nobody-" + suffix(), "password", "wrong-password");

        assertThat(message(post("/api/auth/login", login, null))).isEqualTo(
                "Wrong username or password. Check both and try again, or ask an administrator to reset your password");
        assertThat(message(post("/api/auth/login", login, null, ARABIC))).isEqualTo(
                "اسم المستخدم أو كلمة المرور غير صحيحة. تحقق منهما وحاول مرة أخرى، أو اطلب من المدير إعادة تعيين كلمة المرور");
    }

    @Test
    void signedOut_saysToSignIn() {
        assertThat(message(get("/api/products", null))).isEqualTo("You are signed out. Sign in to continue");
        assertThat(message(get("/api/products", null, ARABIC))).isEqualTo("تم تسجيل خروجك. سجّل الدخول للمتابعة");
    }

    @Test
    void aCashierOnAnAdminAction_isToldToAskAnAdministrator() {
        ResponseEntity<String> response = post("/api/categories", Map.of("nameAr", "فئة " + suffix()), cashierWithOpenSession(), ARABIC);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(message(response)).isEqualTo("ليست لديك صلاحية للقيام بهذا الإجراء. اطلبها من المدير إذا كنت تحتاجها");
    }

    @Test
    void aDuplicateCustomerPhone_saysToSearchForThatCustomer() {
        String admin = adminToken();
        String phone = "010" + (10_000_000 + (int) (Math.random() * 89_999_999));
        post("/api/customers", Map.of("fullName", "Customer " + suffix(), "phone", phone), admin);

        assertThat(message(post("/api/customers", Map.of("fullName", "Other " + suffix(), "phone", phone), admin)))
                .isEqualTo("A customer with phone " + phone + " already exists. Search for that customer instead of adding a new one");
    }

    @Test
    void anUnreadableForm_saysToCheckTheFields() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(adminToken());
        headers.set(HttpHeaders.ACCEPT_LANGUAGE, ARABIC);

        ResponseEntity<String> response = rest.exchange("/api/categories", HttpMethod.POST,
                new HttpEntity<>("{\"nameAr\": ", headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo(
                "تعذرت قراءة بعض البيانات المدخلة. راجع النموذج بحثًا عن حقول بصيغة غير صحيحة وحاول مرة أخرى");
    }
}
