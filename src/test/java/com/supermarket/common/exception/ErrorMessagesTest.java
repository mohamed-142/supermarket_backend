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

    /** Rule: the user must be able to solve the problem, so the cause is always followed by what to do. */
    @ParameterizedTest
    @EnumSource(ErrorMessage.class)
    void everyError_saysWhatWentWrong_andThenWhatToDo(ErrorMessage message) {
        for (Locale locale : new Locale[] {Locale.ENGLISH, ARABIC}) {
            String text = ErrorMessages.format(message, locale, "A", "B", "C");
            String[] causeAndFix = text.split("\\. ", 2);

            assertThat(causeAndFix).as("%s in %s: \"%s\" needs \"<what went wrong>. <what to do>\"", message, locale, text)
                    .hasSize(2);
            assertThat(causeAndFix[1]).as("%s in %s: what to do", message, locale).isNotBlank();
        }
    }

    @Test
    void aBilingualName_showsInTheReadersLanguage_orInTheOtherOneWhenMissing() {
        LocalizedName both = new LocalizedName("شاي", "Tea");
        LocalizedName englishOnly = new LocalizedName(null, "Old Tea");

        assertThat(ErrorMessages.format(ErrorMessage.SALE_PRODUCT_UNAVAILABLE, ARABIC, both))
                .isEqualTo("المنتج شاي غير متاح للبيع لأنه معطل. احذفه من السلة أو اطلب من المدير تفعيله");
        assertThat(ErrorMessages.format(ErrorMessage.SALE_PRODUCT_UNAVAILABLE, Locale.ENGLISH, both))
                .isEqualTo("Tea is not available for sale because it is deactivated. "
                        + "Remove it from the cart, or ask an administrator to activate it");
        assertThat(ErrorMessages.format(ErrorMessage.SALE_PRODUCT_UNAVAILABLE, ARABIC, englishOnly))
                .isEqualTo("المنتج Old Tea غير متاح للبيع لأنه معطل. احذفه من السلة أو اطلب من المدير تفعيله");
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
                .isEqualTo("Not enough stock of Rice: 2 available, 0.75 requested. Lower the quantity, or receive more stock first");
        assertThat(ErrorMessages.format(ErrorMessage.PRODUCT_NOT_FOUND, Locale.ENGLISH, 1234567L))
                .isEqualTo("Product #1234567 no longer exists. Reload the page and choose another product");
    }

    @Test
    void unknownLanguage_fallsBackToEnglish() {
        assertThat(ErrorMessages.format(ErrorMessage.PRODUCT_NOT_FOUND, Locale.FRENCH, 5L))
                .isEqualTo("Product #5 no longer exists. Reload the page and choose another product");
    }

    @Test
    void exceptionMessage_isTheEnglishText_forLogs() {
        assertThat(new ResourceNotFoundException(ErrorMessage.PRODUCT_NOT_FOUND, 7L).getMessage())
                .isEqualTo("Product #7 no longer exists. Reload the page and choose another product");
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
