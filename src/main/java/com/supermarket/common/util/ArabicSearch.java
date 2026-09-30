package com.supermarket.common.util;

/**
 * Arabic as people type it in a search box: any hamza form of alef, ta marbuta or ha, alef maqsura or ya, with
 * or without diacritics and tatweel. {@link #fold} brings the typed text to one spelling; stored names get the
 * same treatment in SQL through {@code translate(name, VARIANTS, FOLDED)}, so both sides always agree.
 */
public final class ArabicSearch {

    /**
     * Each of the first six characters becomes the one at the same position in {@link #FOLDED}:
     * أ إ آ ٱ → ا, ة → ه, ى → ي. The rest have no counterpart and are dropped: tatweel and the diacritics.
     */
    public static final String VARIANTS = "أإآٱةى"
            + "ـ"
            + "ًٌٍَُِّْٰ";

    public static final String FOLDED = "ااااهي";

    private ArabicSearch() {
    }

    public static String fold(String text) {
        StringBuilder folded = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            int variant = VARIANTS.indexOf(c);
            if (variant < 0) {
                folded.append(c);
            } else if (variant < FOLDED.length()) {
                folded.append(FOLDED.charAt(variant));
            }
        }
        return folded.toString();
    }
}
