package com.smartintern.student.data;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Dates as the institution shows them: Cambodia time, month names in the app's language. Numbers always use Latin digits and a point. */
public final class Fmt {
    private Fmt() {}

    public static final ZoneId zone = ZoneId.of("Asia/Phnom_Penh");
    private static final String[] KM_MONTHS = {"មករា", "កុម្ភៈ", "មីនា", "មេសា", "ឧសភា", "មិថុនា", "កក្កដា", "សីហា", "កញ្ញា", "តុលា", "វិច្ឆិកា", "ធ្នូ"};
    private static final String[] EN_MONTHS = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final String NONE = "—";

    private static String[] months() { return Lang.isEn() ? EN_MONTHS : KM_MONTHS; }

    public static OffsetDateTime instant(String iso) {
        if (iso == null) return null;
        try { return OffsetDateTime.parse(iso).atZoneSameInstant(zone).toOffsetDateTime(); } catch (Exception e) { return null; }
    }

    public static LocalDate day(String ymd) {
        if (ymd == null || ymd.length() < 10) return null;
        try { return LocalDate.parse(ymd.substring(0, 10)); } catch (Exception e) { return null; }
    }

    public static String date(LocalDate d) { return d == null ? NONE : d.getDayOfMonth() + " " + months()[d.getMonthValue() - 1] + " " + d.getYear(); }
    public static String date(String ymd) { return date(day(ymd)); }
    public static String time(String iso) { OffsetDateTime t = instant(iso); return t == null ? NONE : t.format(HM); }
    public static String dateTime(String iso) { OffsetDateTime t = instant(iso); return t == null ? NONE : date(t.toLocalDate()) + ", " + t.format(HM); }
    public static String month(int m) { return months()[m - 1]; }

    /** A month name the server sent in Khmer, in the app's language. */
    public static String month(String serverName) {
        String n = serverName == null ? "" : serverName.trim();
        for (int i = 0; i < KM_MONTHS.length; i++) if (KM_MONTHS[i].equals(n)) return months()[i];
        return n;
    }

    /** "YYYY-MM-DDTHH:MM", the form the schedule endpoint expects. */
    public static String localStamp(LocalDate d, int hour, int minute) { return String.format(Locale.US, "%sT%02d:%02d", d, hour, minute); }
    public static String hm(int hour, int minute) { return String.format(Locale.US, "%02d:%02d", hour, minute); }
    public static LocalDate today() { return LocalDate.now(zone); }

    /** One decimal place: 4.5 */
    public static String one(double v) { return String.format(Locale.US, "%.1f", v); }
    /** No decimals: 50 */
    public static String whole(double v) { return String.format(Locale.US, "%.0f", v); }
}
