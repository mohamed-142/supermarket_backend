package com.supermarket.common.exception;

import com.supermarket.common.util.LocalizedName;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.HttpHeaders;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

/**
 * Turns an {@link ErrorMessage} into text in the user's language, from {@code messages[_ar].properties}.
 */
public final class ErrorMessages {

    private static final ResourceBundleMessageSource BUNDLE = createBundle();

    private ErrorMessages() {
    }

    public static String format(ErrorMessage message, Locale locale, Object... args) {
        return BUNDLE.getMessage(message.key(), printable(args, locale), locale);
    }

    /**
     * The language of a request answered outside Spring MVC (the security filters), where no locale has
     * been resolved yet. Same rule as the rest of the API: the Accept-Language header, else English.
     */
    public static Locale localeOf(HttpServletRequest request) {
        return request.getHeader(HttpHeaders.ACCEPT_LANGUAGE) != null ? request.getLocale() : Locale.ENGLISH;
    }

    /**
     * Numbers print as plain digits (no grouping, no trailing zeros: 2.000 -> 2), names in the reader's language,
     * everything else as text.
     */
    private static Object[] printable(Object[] args, Locale locale) {
        return Arrays.stream(args)
                .map(arg -> switch (arg) {
                    case LocalizedName name -> name.in(locale);
                    case BigDecimal decimal -> decimal.stripTrailingZeros().toPlainString();
                    case Number number -> new BigDecimal(number.toString()).stripTrailingZeros().toPlainString();
                    case null -> "";
                    default -> arg.toString();
                })
                .toArray();
    }

    private static ResourceBundleMessageSource createBundle() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding(StandardCharsets.UTF_8.name());
        source.setFallbackToSystemLocale(false);
        source.setAlwaysUseMessageFormat(true);
        return source;
    }
}
