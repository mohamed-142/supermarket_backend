package com.supermarket.category;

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
 * GL: a category has an Arabic name (required) and an English name (optional), each unique in its language.
 */
class BilingualCategoryNamesIntegrationTest extends ApiIntegrationTest {

    @Autowired private JdbcTemplate jdbc;

    @Test
    void categoryWithBothNames_returnsBoth() {
        String arabic = "ألبان " + suffix();
        String english = "Dairy " + suffix();

        ResponseEntity<String> created = post("/api/categories", Map.of("nameAr", arabic, "nameEn", english), adminToken());

        assertThat(created.getStatusCode()).as(created.getBody()).isEqualTo(HttpStatus.CREATED);
        assertThat(data(created).get("nameAr").asText()).isEqualTo(arabic);
        assertThat(data(created).get("nameEn").asText()).isEqualTo(english);
    }

    @Test
    void categoryWithOnlyAnArabicName_isAccepted() {
        ResponseEntity<String> created = post("/api/categories", Map.of("nameAr", "مخبوزات " + suffix()), adminToken());

        assertThat(created.getStatusCode()).as(created.getBody()).isEqualTo(HttpStatus.CREATED);
        assertThat(data(created).get("nameEn").isNull()).isTrue();
    }

    @Test
    void categoryWithoutAnArabicName_isRejected_inTheScreensLanguage() {
        String admin = adminToken();
        Map<String, Object> englishOnly = Map.of("nameEn", "Bakery " + suffix());

        ResponseEntity<String> english = post("/api/categories", englishOnly, admin);
        ResponseEntity<String> arabic = post("/api/categories", englishOnly, admin, "ar");

        assertThat(english.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(english)).isEqualTo("Arabic name is required");
        assertThat(message(arabic)).isEqualTo("الاسم العربي مطلوب");
    }

    @Test
    void sameArabicName_orSameEnglishName_isADuplicate() {
        String admin = adminToken();
        String arabic = "مشروبات " + suffix();
        String english = "Drinks " + suffix();
        post("/api/categories", Map.of("nameAr", arabic, "nameEn", english), admin);

        ResponseEntity<String> sameArabic = post("/api/categories", Map.of("nameAr", arabic, "nameEn", "Other " + suffix()), admin);
        ResponseEntity<String> sameEnglish = post("/api/categories", Map.of("nameAr", "أخرى " + suffix(), "nameEn", english), admin);

        assertThat(sameArabic.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(message(sameArabic)).isEqualTo("A category named \"" + arabic + "\" already exists. Use a different name, or edit the existing category");
        assertThat(sameEnglish.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(message(sameEnglish)).isEqualTo("A category named \"" + english + "\" already exists. Use a different name, or edit the existing category");
    }

    @Test
    void severalCategoriesWithoutAnEnglishName_areAllowed() {
        String admin = adminToken();

        assertThat(post("/api/categories", Map.of("nameAr", "منظفات " + suffix()), admin).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(post("/api/categories", Map.of("nameAr", "معلبات " + suffix(), "nameEn", " "), admin).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void renamingACategory_toItsOwnNames_isNotADuplicate() {
        String admin = adminToken();
        Map<String, Object> names = Map.of("nameAr", "خضروات " + suffix(), "nameEn", "Vegetables " + suffix());
        long id = data(post("/api/categories", names, admin)).get("id").asLong();

        ResponseEntity<String> updated = put("/api/categories/" + id, names, admin);

        assertThat(updated.getStatusCode()).as(updated.getBody()).isEqualTo(HttpStatus.OK);
    }

    /** Rows created before the migration only have the English name; they can't be created through the API any more. */
    @Test
    void englishOnlyCategoryFromBeforeTheMigration_isStillReturned_andEditingItAsksForAnArabicName() {
        String admin = adminToken();
        String english = "Legacy " + suffix();
        Long id = jdbc.queryForObject("INSERT INTO categories (name_en) VALUES (?) RETURNING id", Long.class, english);

        JsonNode legacy = data(get("/api/categories/" + id, admin));
        assertThat(legacy.get("nameAr").isNull()).isTrue();
        assertThat(legacy.get("nameEn").asText()).isEqualTo(english);

        assertThat(put("/api/categories/" + id, Map.of("nameEn", english), admin).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        String arabic = "قديمة " + suffix();
        ResponseEntity<String> fixed = put("/api/categories/" + id, Map.of("nameAr", arabic, "nameEn", english), admin);
        assertThat(fixed.getStatusCode()).as(fixed.getBody()).isEqualTo(HttpStatus.OK);
        assertThat(data(fixed).get("nameAr").asText()).isEqualTo(arabic);
    }
}
