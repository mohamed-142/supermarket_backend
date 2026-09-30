package com.supermarket.common.exception;

import com.supermarket.common.util.LocalizedName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GL: every error the API can report exists in English and Arabic, and renders cleanly in both.
 */
class ErrorMessagesTest {

    private static final Locale ARABIC = Locale.forLanguageTag("ar");

    @ParameterizedTest
    @EnumSource(ErrorMessage.class)
    void everyError_hasAnEnglishAndAnArabicText(ErrorMessage message) {
        String english = ErrorMessages.format(message, Locale.ENGLISH, "A", "B", "C");
        String arabic = ErrorMessages.format(message, ARABIC, "A", "B", "C");

        assertThat(english).isNotBlank().doesNotContain(message.key());
        assertThat(arabic).containsPattern("[\\u0600-\\u06FF]").isNotEqualTo(english);
    }

    @Test
    void aBilingualName_showsInTheReadersLanguage_orInTheOtherOneWhenMissing() {
        LocalizedName both = new LocalizedName("شاي", "Tea");
        LocalizedName englishOnly = new LocalizedName(null, "Old Tea");

        assertThat(ErrorMessages.format(ErrorMessage.SALE_PRODUCT_UNAVAILABLE, ARABIC, both))
                .isEqualTo("المنتج شاي غير متاح للبيع");
        assertThat(ErrorMessages.format(ErrorMessage.SALE_PRODUCT_UNAVAILABLE, Locale.ENGLISH, both))
                .isEqualTo("Tea is not available for sale");
        assertThat(ErrorMessages.format(ErrorMessage.SALE_PRODUCT_UNAVAILABLE, ARABIC, englishOnly))
                .isEqualTo("المنتج Old Tea غير متاح للبيع");
    }

    @Test
    void englishAndArabicFiles_haveExactlyTheSameKeys() throws IOException {
        assertThat(load("messages_ar.properties").stringPropertyNames())
                .containsExactlyInAnyOrderElementsOf(load("messages.properties").stringPropertyNames());
    }

    @Test
    void numbers_printAsPlainDigits_withoutGroupingOrTrailingZeros() {
        assertThat(ErrorMessages.format(ErrorMessage.SALE_INSUFFICIENT_STOCK, Locale.ENGLISH,
                "Rice", new BigDecimal("2.000"), new BigDecimal("0.750")))
                .isEqualTo("Insufficient stock for Rice: 2 available, 0.75 requested");
        assertThat(ErrorMessages.format(ErrorMessage.PRODUCT_NOT_FOUND, Locale.ENGLISH, 1234567L))
                .isEqualTo("Product #1234567 not found");
    }

    @Test
    void unknownLanguage_fallsBackToEnglish() {
        assertThat(ErrorMessages.format(ErrorMessage.PRODUCT_NOT_FOUND, Locale.FRENCH, 5L))
                .isEqualTo("Product #5 not found");
    }

    @Test
    void exceptionMessage_isTheEnglishText_forLogs() {
        assertThat(new ResourceNotFoundException(ErrorMessage.PRODUCT_NOT_FOUND, 7L).getMessage())
                .isEqualTo("Product #7 not found");
    }

    private static Properties load(String resource) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(
                Objects.requireNonNull(ErrorMessagesTest.class.getClassLoader().getResourceAsStream(resource)),
                StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }
}
