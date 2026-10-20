package com.supermarket.supplier;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * G2.5: admins keep a list of suppliers to receive goods from. Suppliers are deactivated, never deleted,
 * and the built-in "New external supplier" stands in for one that is not saved yet.
 */
class SupplierIntegrationTest extends ApiIntegrationTest {

    @Test
    void anAdmin_addsASupplier_andFindsItByArabicOrEnglishNameOrMobile() {
        String admin = adminToken();
        String mobile = uniqueMobile();

        ResponseEntity<String> created = post("/api/suppliers",
                supplierBody("شركة الأمل " + mobile, "Al Amal " + mobile, mobile), admin);

        assertThat(created.getStatusCode()).as(created.getBody()).isEqualTo(HttpStatus.CREATED);
        JsonNode supplier = data(created);
        assertThat(supplier.get("nameAr").asText()).isEqualTo("شركة الأمل " + mobile);
        assertThat(supplier.get("companyName").asText()).isEqualTo("Amal Trading");
        assertThat(supplier.get("isActive").asBoolean()).isTrue();
        assertThat(supplier.get("isPlaceholder").asBoolean()).isFalse();
        assertThat(supplier.get("hasImage").asBoolean()).isFalse();
        // Arabic search ignores the hamza: "امل" finds "الأمل"
        assertThat(search("امل " + mobile, admin)).extracting(s -> s.get("id").asLong()).containsExactly(supplier.get("id").asLong());
        assertThat(search("al amal " + mobile, admin)).hasSize(1);
        assertThat(search(mobile, admin)).hasSize(1);
    }

    @Test
    void aSupplierWithoutAnArabicName_isRejected_inTheScreensLanguage() {
        String admin = adminToken();
        Map<String, Object> body = supplierBody(" ", "No Arabic", null);

        assertThat(message(post("/api/suppliers", body, admin))).isEqualTo("Arabic name is required");
        assertThat(message(post("/api/suppliers", body, admin, "ar"))).isEqualTo("الاسم العربي مطلوب");
    }

    @Test
    void twoSuppliers_cannotShareAMobile() {
        String admin = adminToken();
        String mobile = uniqueMobile();
        post("/api/suppliers", supplierBody("مورد أول " + mobile, null, mobile), admin);

        ResponseEntity<String> second = post("/api/suppliers", supplierBody("مورد ثان " + mobile, null, mobile), admin);

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(message(second)).isEqualTo("Supplier مورد أول " + mobile + " already has mobile " + mobile
                + ". Search for that supplier instead of adding a new one");
    }

    @Test
    void anAdmin_editsASupplier() {
        String admin = adminToken();
        long id = createSupplier(admin);

        Map<String, Object> edit = supplierBody("مورد معدل", "Edited", null);
        edit.put("isActive", true);
        ResponseEntity<String> updated = put("/api/suppliers/" + id, edit, admin);

        assertThat(updated.getStatusCode()).as(updated.getBody()).isEqualTo(HttpStatus.OK);
        assertThat(data(get("/api/suppliers/" + id, admin)).get("nameEn").asText()).isEqualTo("Edited");
    }

    @Test
    void deletingASupplier_deactivatesIt_andTheDropdownNoLongerOffersIt() {
        String admin = adminToken();
        long id = createSupplier(admin);
        String name = data(get("/api/suppliers/" + id, admin)).get("nameAr").asText();

        assertThat(delete("/api/suppliers/" + id, admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        assertThat(data(get("/api/suppliers/" + id, admin)).get("isActive").asBoolean()).isFalse();
        assertThat(data(get("/api/suppliers?activeOnly=true&search=" + name, admin)).get("items")).isEmpty();
        assertThat(data(get("/api/suppliers?search=" + name, admin)).get("items")).hasSize(1);
    }

    @Test
    void aSupplierThatDoesNotExist_isNotFound() {
        ResponseEntity<String> response = get("/api/suppliers/999999", adminToken());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(message(response)).isEqualTo("Supplier #999999 no longer exists. Reload the page and choose another supplier");
    }

    // --- New external supplier ---

    @Test
    void newExternalSupplier_isBuiltIn_andActive() {
        JsonNode external = externalSupplier(adminToken());

        assertThat(external.get("nameAr").asText()).isEqualTo("مورد خارجي جديد");
        assertThat(external.get("nameEn").asText()).isEqualTo("New external supplier");
        assertThat(external.get("isActive").asBoolean()).isTrue();
    }

    @Test
    void newExternalSupplier_cannotBeEditedOrDeactivated() {
        String admin = adminToken();
        long id = externalSupplier(admin).get("id").asLong();
        Map<String, Object> edit = supplierBody("اسم آخر", null, null);
        edit.put("isActive", true);

        ResponseEntity<String> renamed = put("/api/suppliers/" + id, edit, admin);
        ResponseEntity<String> deactivated = delete("/api/suppliers/" + id, admin, "ar");

        assertThat(renamed.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(renamed)).isEqualTo("New external supplier is built in, so it cannot be changed or deactivated. "
                + "Add the real supplier as a new supplier instead");
        assertThat(message(deactivated)).isEqualTo("المورد الخارجي الجديد مدمج في النظام، فلا يمكن تعديله أو إيقافه. "
                + "أضف المورد الحقيقي كمورد جديد بدلًا من ذلك");
        assertThat(externalSupplier(admin).get("nameAr").asText()).isEqualTo("مورد خارجي جديد");
    }

    // --- who may do this ---

    @Test
    void cashiers_cannotSeeOrChangeSuppliers() {
        String admin = adminToken();
        long id = createSupplier(admin);
        String cashier = cashierWithOpenSession();

        assertThat(post("/api/suppliers", supplierBody("مورد", null, null), cashier).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/suppliers", cashier).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        Map<String, Object> edit = supplierBody("مورد", null, null);
        edit.put("isActive", true);
        assertThat(put("/api/suppliers/" + id, edit, cashier).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(delete("/api/suppliers/" + id, cashier).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private JsonNode search(String term, String token) {
        return data(get("/api/suppliers?search=" + term, token)).get("items");
    }

    private static Map<String, Object> supplierBody(String nameAr, String nameEn, String mobile) {
        Map<String, Object> body = new HashMap<>();
        body.put("nameAr", nameAr);
        body.put("nameEn", nameEn);
        body.put("companyName", "Amal Trading");
        body.put("mobile", mobile);
        return body;
    }
}
