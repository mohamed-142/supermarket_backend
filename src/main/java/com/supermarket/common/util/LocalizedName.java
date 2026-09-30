package com.supermarket.common.util;

import java.util.Locale;

/**
 * A name kept in Arabic and English, shown in the reader's language or, when that one is missing, in the other:
 * records from before Arabic names existed only have English, and new ones may only have Arabic.
 */
public record LocalizedName(String arabic, String english) {

    private static final String ARABIC = "ar";

    public String in(Locale locale) {
        boolean arabicReader = ARABIC.equals(locale.getLanguage());
        String preferred = arabicReader ? arabic : english;
        return preferred != null ? preferred : (arabicReader ? english : arabic);
    }
}
