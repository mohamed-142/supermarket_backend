package com.supermarket.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.supermarket.common.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GL: the product search matches both names, SKU and barcode whatever the screen language, and spells Arabic
 * the way people type it: any hamza form, ta marbuta or ha, alef maqsura or ya, with or without diacritics.
 */
class ProductSearchAndSortIntegrationTest extends ApiIntegrationTest {

    @ParameterizedTest(name = "\"{1}\" finds \"{0}\"")
    @CsvSource({
            "أرز بسمتي, ارز بسمتي",
            "إسباجتي, اسباجتي",
            "آيس كريم, ايس كريم",
            "مكرونة, مكرونه",
            "حلوى, حلوي",
            "شَايٌ أخضر, شاي اخضر",
            "عسـل, عسل",
    })
    void arabicSearch_ignoresSpellingVariants(String productName, String typed) {
        String admin = adminToken();
        String tag = " " + suffix();
        Map<String, Object> body = productBody(createCategory(admin), "PC-" + suffix(), "PIECE", "5.00", "10");
        body.put("nameAr", productName + tag);
        long productId = createProduct(admin, body);

        assertThat(search(typed + tag, admin)).contains(productId);
    }

    @Test
    void search_matchesAnArabicFragment_anEnglishFragment_theSkuAndTheBarcode() {
        String admin = adminToken();
        String tag = suffix();
        String sku = "SKU-" + tag;
        String barcode = "622" + System.nanoTime() % 1_000_000_000L;
        Map<String, Object> body = productBody(createCategory(admin), sku, "PIECE", "5.00", "10");
        body.put("nameAr", "زيت زيتون بكر " + tag);
        body.put("nameEn", "Extra Virgin Olive Oil " + tag);
        body.put("barcode", barcode);
        long productId = createProduct(admin, body);

        assertThat(search("زيتون بكر " + tag, admin)).contains(productId);
        assertThat(search("olive oil " + tag, admin)).contains(productId);
        assertThat(search(sku.toLowerCase(), admin)).contains(productId);
        assertThat(search(barcode, admin)).contains(productId);
    }

    @Test
    void products_sortByTheArabicOrTheEnglishName() {
        String admin = adminToken();
        long categoryId = createCategory(admin);
        long apple = createNamed(admin, categoryId, "تفاح", "Apple");
        long banana = createNamed(admin, categoryId, "موز", "Banana");
        long orange = createNamed(admin, categoryId, "برتقال", "Orange");

        assertThat(ids("/api/products?categoryId=" + categoryId + "&sort=nameAr,asc", admin))
                .containsExactly(orange, apple, banana);
        assertThat(ids("/api/products?categoryId=" + categoryId + "&sort=nameEn,desc", admin))
                .containsExactly(orange, banana, apple);
    }

    @Test
    void categories_sortByTheEnglishName() {
        ResponseEntity<String> response = get("/api/categories?sort=nameEn,asc", adminToken());

        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.OK);
    }

    /** Screens built before the names were split still send sort=name. */
    @Test
    void sortingByAFieldThatDoesNotExist_isABadRequest_notAServerError() {
        String admin = adminToken();

        ResponseEntity<String> products = get("/api/products?sort=name,asc", admin);
        ResponseEntity<String> categories = get("/api/categories?sort=name,asc", admin, "ar");

        assertThat(products.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(products)).isEqualTo("The value of sort is not valid. Reload the page and try again");
        assertThat(categories.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(categories)).isEqualTo("قيمة sort غير صحيحة. حدّث الصفحة وحاول مرة أخرى");
    }

    private long createNamed(String admin, long categoryId, String nameAr, String nameEn) {
        Map<String, Object> body = productBody(categoryId, "PC-" + suffix(), "PIECE", "5.00", "10");
        body.put("nameAr", nameAr);
        body.put("nameEn", nameEn);
        return createProduct(admin, body);
    }

    /** The URL is encoded by the test client, as the browser does. */
    private List<Long> search(String term, String admin) {
        return ids("/api/products?search=" + term, admin);
    }

    private List<Long> ids(String url, String admin) {
        ResponseEntity<String> response = get(url, admin);
        assertThat(response.getStatusCode()).as(response.getBody()).isEqualTo(HttpStatus.OK);
        List<Long> ids = new ArrayList<>();
        for (JsonNode item : data(response).get("items")) {
            ids.add(item.get("id").asLong());
        }
        return ids;
    }
}
