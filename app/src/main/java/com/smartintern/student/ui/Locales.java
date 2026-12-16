package com.smartintern.student.ui;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.LocaleList;

import com.smartintern.student.data.Lang;

import java.util.Locale;

/**
 * Applies the app's language (Khmer or English) to every screen, whatever the phone's own language. The choice is kept on
 * the device; switching recreates the activity, which keeps the open screens and reloads them in the new language.
 */
public final class Locales {
    private Locales() {}

    private static final String PREFS = "iis_settings", KEY = "language";

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    public static void init(Context context) {
        Lang.setCode(prefs(context).getString(KEY, Lang.KM));
    }

    /** A context whose resources use the app's language. Call from attachBaseContext. */
    public static Context wrap(Context base) {
        Locale locale = Locale.forLanguageTag(Lang.code());
        Locale.setDefault(locale); // date and time pickers follow the default locale
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLocales(new LocaleList(locale));
        return base.createConfigurationContext(config);
    }

    public static void set(Activity activity, String code) {
        if (code.equals(Lang.code())) return;
        Lang.setCode(code);
        prefs(activity).edit().putString(KEY, code).apply();
        activity.recreate();
    }

    public static void toggle(Activity activity) {
        set(activity, Lang.isEn() ? Lang.KM : Lang.EN);
    }
}
