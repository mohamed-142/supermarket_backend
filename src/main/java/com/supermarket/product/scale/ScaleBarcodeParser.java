package com.supermarket.product.scale;

import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.BusinessValidationException;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Decodes barcode labels printed by in-store scales, using the layout from {@link ScaleBarcodeProperties}. */
@Component
public class ScaleBarcodeParser {

    private static final int CHECK_DIGIT_LENGTH = 1;

    private final ScaleBarcodeProperties layout;

    public ScaleBarcodeParser(ScaleBarcodeProperties layout) {
        this.layout = layout;
    }

    /**
     * @return the decoded label, or empty if {@code code} is not shaped like a scale label (so it is an
     *         ordinary product barcode)
     * @throws BusinessValidationException if it is shaped like a scale label but the check digit is wrong,
     *         which means the scanner misread it
     */
    public Optional<ScaleLabel> parse(String code) {
        if (!isShapedLikeScaleLabel(code)) {
            return Optional.empty();
        }
        if (!hasValidCheckDigit(code)) {
            throw new BusinessValidationException(ErrorMessage.SCALE_LABEL_CHECK_DIGIT);
        }
        int itemStart = layout.prefix().length();
        int valueStart = itemStart + layout.itemCodeLength();
        int valueEnd = valueStart + layout.valueLength();
        return Optional.of(new ScaleLabel(
                code.substring(itemStart, valueStart),
                layout.valueType(),
                Integer.parseInt(code.substring(valueStart, valueEnd))));
    }

    private boolean isShapedLikeScaleLabel(String code) {
        int expectedLength = layout.prefix().length() + layout.itemCodeLength() + layout.valueLength()
                + CHECK_DIGIT_LENGTH;
        return code != null
                && code.length() == expectedLength
                && code.startsWith(layout.prefix())
                && code.chars().allMatch(Character::isDigit);
    }

    /** GTIN/EAN mod-10: digits weighted 3,1,3,1... from the right, excluding the check digit itself. */
    private static boolean hasValidCheckDigit(String code) {
        int sum = 0;
        for (int i = code.length() - 2, weight = 3; i >= 0; i--, weight = 4 - weight) {
            sum += (code.charAt(i) - '0') * weight;
        }
        int expected = (10 - sum % 10) % 10;
        return code.charAt(code.length() - 1) - '0' == expected;
    }
}
