package com.supermarket.product.scale;

import com.supermarket.common.exception.BusinessValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Check digits in these codes were computed by hand with the EAN-13 rule
 * (weights 3,1,3,1... from the right, check = (10 - sum mod 10) mod 10).
 */
class ScaleBarcodeParserTest {

    private static final ScaleBarcodeProperties DEFAULT_LAYOUT =
            new ScaleBarcodeProperties("20", 5, ScaleValueType.WEIGHT, 5);

    private final ScaleBarcodeParser parser = new ScaleBarcodeParser(DEFAULT_LAYOUT);

    @Test
    void defaultLayout_splitsItemCodeAndWeight() {
        // 20 | 12345 | 00750 | 5
        assertThat(parser.parse("2012345007505")).contains(new ScaleLabel("12345", ScaleValueType.WEIGHT, 750));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "201234500750",    // 12 digits: too short
            "20123450075055",  // 14 digits: too long
            "6221234500755",   // ordinary EAN-13 product barcode, other prefix
            "20123A5007505",   // not all digits
            ""})
    void codeNotShapedLikeAScaleLabel_isNotAScaleLabel(String code) {
        assertThat(parser.parse(code)).isEmpty();
    }

    @Test
    void scaleLabelWithWrongCheckDigit_isRejectedAsAMisread() {
        assertThatThrownBy(() -> parser.parse("2012345007504"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessage("The scale label was misread. Scan it again");
    }

    @Test
    void customLayout_fromConfig_isHonoured() {
        ScaleBarcodeParser pricedLabels = new ScaleBarcodeParser(
                new ScaleBarcodeProperties("29", 4, ScaleValueType.PRICE, 6));

        // 29 | 1234 | 001875 | 2  -> item 1234, price 18.75 (1875 piastres)
        assertThat(pricedLabels.parse("2912340018752")).contains(new ScaleLabel("1234", ScaleValueType.PRICE, 1875));
        // a default-layout label is not a label in this layout
        assertThat(pricedLabels.parse("2012345007505")).isEmpty();
    }
}
