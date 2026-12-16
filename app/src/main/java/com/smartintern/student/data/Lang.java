package com.smartintern.student.data;

/**
 * The app's language: "km" (Khmer, the default) or "en". The screens take their text from res/values (English) and
 * res/values-km (Khmer); this holds the choice for the code that has no Context: the Accept-Language header, dates and
 * error messages. The choice is saved and applied by ui.Locales.
 */
public final class Lang {
    private Lang() {}

    public static final String KM = "km";
    public static final String EN = "en";

    private static volatile String code = KM;

    public static String code() { return code; }
    public static boolean isEn() { return EN.equals(code); }

    public static void setCode(String value) {
        if (KM.equals(value) || EN.equals(value)) code = value;
    }

    /** [km] in Khmer, [en] in English: for the few texts made outside the screens. */
    public static String tr(String km, String en) { return isEn() ? en : km; }
}
