package com.smartintern.student.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.StyleRes;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.radiobutton.MaterialRadioButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartintern.student.IisApp;
import com.smartintern.student.R;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Builds screen content from the item layouts in res/layout. Every method adds the new view to [parent] and returns it. */
public final class Ui {
    private Ui() {}

    // ------------------------------------------------------------------ basics

    public static int dp(Context c, float dp) { return Math.round(dp * c.getResources().getDisplayMetrics().density); }
    public static int color(Context c, @ColorRes int res) { return ContextCompat.getColor(c, res); }
    public static boolean blank(String s) { return s == null || s.trim().isEmpty(); }
    public static String or(String s, String fallback) { return blank(s) ? fallback : s; }

    public static void toast(String msg) {
        if (!blank(msg)) Toast.makeText(IisApp.get(), msg, Toast.LENGTH_LONG).show();
    }

    @SuppressWarnings("unchecked")
    public static <V extends View> V inflate(ViewGroup parent, int layout) {
        V v = (V) LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        parent.addView(v);
        return v;
    }

    /** Gives [v] a share of its horizontal LinearLayout. */
    public static <V extends View> V weight(V v, float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
        if (v.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams old = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.setMargins(old.leftMargin, old.topMargin, old.rightMargin, old.bottomMargin);
        }
        v.setLayoutParams(lp);
        return v;
    }

    public static <V extends View> V marginTop(V v, int dp) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        lp.topMargin = dp(v.getContext(), dp);
        v.setLayoutParams(lp);
        return v;
    }

    public static <V extends View> V marginStart(V v, int dp) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        lp.setMarginStart(dp(v.getContext(), dp));
        v.setLayoutParams(lp);
        return v;
    }

    public static View space(ViewGroup parent, int dp) {
        View v = new View(parent.getContext());
        parent.addView(v, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(parent.getContext(), dp)));
        return v;
    }

    public static TextView text(ViewGroup parent, CharSequence s, @StyleRes int style) {
        TextView t = new TextView(parent.getContext());
        TextViewCompat.setTextAppearance(t, style);
        t.setText(s);
        parent.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    public static TextView text(ViewGroup parent, CharSequence s, @StyleRes int style, @ColorRes int color) {
        TextView t = text(parent, s, style);
        t.setTextColor(color(parent.getContext(), color));
        return t;
    }

    /** A horizontal row whose children are centred vertically. */
    public static LinearLayout row(ViewGroup parent) {
        LinearLayout l = new LinearLayout(parent.getContext());
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(android.view.Gravity.CENTER_VERTICAL);
        l.setBaselineAligned(false);
        parent.addView(l, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return l;
    }

    /** A vertical column; in a row it takes the free width. */
    public static LinearLayout column(ViewGroup parent) {
        LinearLayout l = new LinearLayout(parent.getContext());
        l.setOrientation(LinearLayout.VERTICAL);
        parent.addView(l, parent instanceof LinearLayout && ((LinearLayout) parent).getOrientation() == LinearLayout.HORIZONTAL
                ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return l;
    }

    /** A row of equal-width items (stat tiles, quick actions, buttons) [gap] dp apart, all as tall as the tallest. */
    public static LinearLayout tiles(ViewGroup parent) {
        LinearLayout l = row(parent);
        l.setGravity(android.view.Gravity.NO_GRAVITY);
        ((LinearLayout.LayoutParams) l.getLayoutParams()).bottomMargin = dp(parent.getContext(), 10);
        l.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        android.graphics.drawable.GradientDrawable gap = new android.graphics.drawable.GradientDrawable();
        gap.setSize(dp(parent.getContext(), 8), 1);
        l.setDividerDrawable(gap);
        return l;
    }

    // ------------------------------------------------------------------ cards and rows

    /** A white card; returns its body, to which the caller adds rows. */
    public static LinearLayout card(ViewGroup parent) { return card(parent, null, null); }

    public static LinearLayout card(ViewGroup parent, String tag, View.OnClickListener onClick) {
        View card = inflate(parent, R.layout.item_card);
        if (tag != null) card.setTag(tag);
        if (onClick != null) card.setOnClickListener(onClick);
        return card.findViewById(R.id.card_body);
    }

    public static TextView section(ViewGroup parent, String text) {
        TextView t = inflate(parent, R.layout.item_section);
        t.setText(text);
        return t;
    }

    public static View empty(ViewGroup parent, String text) {
        View v = inflate(parent, R.layout.item_empty);
        ((TextView) v.findViewById(R.id.empty_text)).setText(text);
        return v;
    }

    /** A label and value on one line. An empty value shows a dash. */
    public static View info(ViewGroup parent, String label, String value, @DrawableRes int icon) {
        View v = inflate(parent, R.layout.item_info_row);
        ((TextView) v.findViewById(R.id.info_label)).setText(label);
        ((TextView) v.findViewById(R.id.info_value)).setText(or(value, "—"));
        if (icon != 0) {
            ImageView i = v.findViewById(R.id.info_icon);
            i.setImageResource(icon);
            i.setVisibility(View.VISIBLE);
        }
        return v;
    }

    public static View info(ViewGroup parent, String label, String value) { return info(parent, label, value, 0); }

    /** A tappable menu entry. */
    public static View menu(ViewGroup parent, String text, @DrawableRes int icon, String tag, int badge, String sub, View.OnClickListener onClick) {
        View v = inflate(parent, R.layout.item_menu_row);
        v.setTag(tag);
        ((ImageView) v.findViewById(R.id.menu_icon)).setImageResource(icon);
        ((TextView) v.findViewById(R.id.menu_text)).setText(text);
        if (sub != null) {
            TextView s = v.findViewById(R.id.menu_sub);
            s.setText(sub);
            s.setVisibility(View.VISIBLE);
        }
        if (badge > 0) {
            TextView b = v.findViewById(R.id.menu_badge);
            b.setText(String.valueOf(badge));
            b.setVisibility(View.VISIBLE);
        }
        v.setOnClickListener(onClick);
        return v;
    }

    public static View menu(ViewGroup parent, String text, @DrawableRes int icon, String tag, View.OnClickListener onClick) {
        return menu(parent, text, icon, tag, 0, null, onClick);
    }

    /** A number with a caption, added to a {@link #tiles} row. */
    public static View tile(LinearLayout row, String value, String label, @ColorRes int color, String tag, View.OnClickListener onClick) {
        View v = inflate(row, R.layout.item_stat_tile);
        TextView val = v.findViewById(R.id.tile_value);
        val.setText(value);
        val.setTextColor(color(row.getContext(), color));
        ((TextView) v.findViewById(R.id.tile_label)).setText(label);
        if (tag != null) v.setTag(tag);
        if (onClick != null) v.setOnClickListener(onClick);
        return v;
    }

    public static View tile(LinearLayout row, int value, String label, @ColorRes int color, View.OnClickListener onClick) {
        return tile(row, String.valueOf(value), label, color, null, onClick);
    }

    // ------------------------------------------------------------------ labels and people

    public static TextView pill(ViewGroup parent, String text, @ColorRes int bg, @ColorRes int fg) {
        TextView t = inflate(parent, R.layout.item_pill);
        t.setText(text);
        t.setTextColor(color(parent.getContext(), fg));
        t.setBackgroundTintList(ColorStateList.valueOf(color(parent.getContext(), bg)));
        return t;
    }

    private static final List<String> GOOD = List.of("approved", "verified", "completed", "in_progress", "assigned", "submitted", "valid", "passed");
    private static final List<String> BAD = List.of("rejected", "cancelled", "revoked", "failed");
    private static final List<String> WARN = List.of("draft", "under_review");

    /** A coloured status label. [label] is the server's translated text when it sends one. */
    public static TextView status(ViewGroup parent, String status, String label) {
        String text = blank(label) ? statusText(parent.getContext(), status) : label;
        if (GOOD.contains(status)) return pill(parent, text, R.color.pill_green, R.color.green);
        if (BAD.contains(status)) return pill(parent, text, R.color.pill_red, R.color.red);
        if (WARN.contains(status)) return pill(parent, text, R.color.pill_orange, R.color.orange);
        return pill(parent, text, R.color.pill_blue, R.color.blue);
    }

    public static String statusText(Context c, String s) {
        if (s == null) return "";
        switch (s) {
            case "pending": return c.getString(R.string.status_pending);
            case "under_review": return c.getString(R.string.status_under_review);
            case "approved": return c.getString(R.string.status_approved);
            case "rejected": return c.getString(R.string.status_rejected);
            case "assigned": return c.getString(R.string.status_assigned);
            case "in_progress": return c.getString(R.string.status_in_progress);
            case "completed": return c.getString(R.string.status_completed);
            case "cancelled": return c.getString(R.string.status_cancelled);
            case "draft": return c.getString(R.string.status_draft);
            case "submitted": return c.getString(R.string.status_submitted);
            case "verified": return c.getString(R.string.status_verified);
            default: return s;
        }
    }

    public static String roleText(Context c, String role) {
        if (role == null) return "";
        switch (role) {
            case "intern": case "student": return c.getString(R.string.role_student);
            case "supervisor": return c.getString(R.string.role_supervisor);
            case "admin": return c.getString(R.string.role_admin);
            case "super_admin": return c.getString(R.string.role_super_admin);
            default: return role;
        }
    }

    /** "Demo Supervisor" → "DS"; a single name gives its first two letters. */
    public static String initials(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) return "";
        String[] words = n.split("\\s+");
        String s = words.length >= 2 ? words[0].substring(0, 1) + words[1].substring(0, 1) : n.substring(0, Math.min(2, n.length()));
        return s.toUpperCase(java.util.Locale.ROOT);
    }

    private static final int[] AVATAR = {R.color.avatar_1, R.color.avatar_2, R.color.avatar_3, R.color.avatar_4, R.color.avatar_5, R.color.avatar_6};

    public static TextView avatar(ViewGroup parent, String name, int sizeDp) {
        TextView t = inflate(parent, R.layout.item_avatar);
        int px = dp(parent.getContext(), sizeDp);
        ViewGroup.LayoutParams lp = t.getLayoutParams();
        lp.width = px;
        lp.height = px;
        t.setLayoutParams(lp);
        t.setText(initials(name));
        t.setTextSize(sizeDp / 3f);
        int color = AVATAR[(Objects.hashCode(name) & 0x7fffffff) % AVATAR.length];
        t.setBackgroundTintList(ColorStateList.valueOf(color(parent.getContext(), color)));
        return t;
    }

    /** An avatar with a gap after it, for the start of a row. */
    public static void avatarStart(LinearLayout row, String name, int sizeDp) {
        avatar(row, name, sizeDp);
        View gap = new View(row.getContext());
        row.addView(gap, new LinearLayout.LayoutParams(dp(row.getContext(), 12), 1));
    }

    /** A small coloured dot at the start of a row (unread). */
    public static View dot(LinearLayout row, @ColorRes int color) {
        View d = new View(row.getContext());
        d.setBackgroundResource(R.drawable.bg_circle);
        d.setBackgroundTintList(ColorStateList.valueOf(color(row.getContext(), color)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(row.getContext(), 8), dp(row.getContext(), 8));
        lp.setMarginEnd(dp(row.getContext(), 8));
        row.addView(d, lp);
        return d;
    }

    /** An icon at the start of a row. */
    public static ImageView icon(LinearLayout row, @DrawableRes int icon, @ColorRes int tint, int sizeDp) {
        ImageView i = new ImageView(row.getContext());
        i.setImageResource(icon);
        i.setImageTintList(ColorStateList.valueOf(color(row.getContext(), tint)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(row.getContext(), sizeDp), dp(row.getContext(), sizeDp));
        lp.setMarginEnd(dp(row.getContext(), 10));
        row.addView(i, lp);
        return i;
    }

    // ------------------------------------------------------------------ buttons and inputs

    public static MaterialButton primary(ViewGroup parent, String text, @DrawableRes int icon, @ColorRes int color, String tag, View.OnClickListener onClick) {
        MaterialButton b = inflate(parent, R.layout.item_button_primary);
        b.setText(text);
        if (icon != 0) b.setIconResource(icon);
        b.setBackgroundTintList(ColorStateList.valueOf(color(parent.getContext(), color)));
        if (tag != null) b.setTag(tag);
        b.setOnClickListener(onClick);
        return b;
    }

    public static MaterialButton primary(ViewGroup parent, String text, String tag, View.OnClickListener onClick) {
        return primary(parent, text, 0, R.color.blue, tag, onClick);
    }

    /** A filled button that shares its row with others. */
    public static MaterialButton filled(LinearLayout row, String text, @ColorRes int color, String tag, View.OnClickListener onClick) {
        MaterialButton b = primary(row, text, 0, color, tag, onClick);
        weight(b, 1f);
        return b;
    }

    public static MaterialButton outlined(ViewGroup parent, String text, @DrawableRes int icon, String tag, View.OnClickListener onClick) {
        MaterialButton b = inflate(parent, R.layout.item_button_outlined);
        b.setText(text);
        if (icon != 0) b.setIconResource(icon);
        if (tag != null) b.setTag(tag);
        b.setOnClickListener(onClick);
        return b;
    }

    public static MaterialButton textButton(ViewGroup parent, String text, @DrawableRes int icon, @ColorRes int color, String tag, View.OnClickListener onClick) {
        MaterialButton b = inflate(parent, R.layout.item_button_text);
        b.setText(text);
        if (icon != 0) b.setIconResource(icon);
        if (color != 0) {
            b.setTextColor(color(parent.getContext(), color));
            b.setIconTint(ColorStateList.valueOf(color(parent.getContext(), color)));
        }
        if (tag != null) b.setTag(tag);
        b.setOnClickListener(onClick);
        return b;
    }

    /**
     * A text field. [onChange] hears every edit, so the screen can keep the text when it redraws.
     * [minLines] above 1 makes it multi-line; [inputType] 0 means plain text.
     */
    public static TextInputLayout field(ViewGroup parent, String label, String tag, String value, int minLines, int inputType, String error,
                                        Consumer<String> onChange) {
        TextInputLayout l = inflate(parent, R.layout.item_field);
        l.setHint(label);
        TextInputEditText e = l.findViewById(R.id.field_input);
        if (tag != null) e.setTag(tag);
        if (minLines > 1) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setMinLines(minLines);
            e.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        } else {
            e.setInputType(inputType != 0 ? inputType : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setSingleLine(true);
        }
        if ((inputType & InputType.TYPE_TEXT_VARIATION_PASSWORD) == InputType.TYPE_TEXT_VARIATION_PASSWORD) {
            l.setEndIconMode(TextInputLayout.END_ICON_PASSWORD_TOGGLE);
        }
        e.setText(value == null ? "" : value);
        if (error != null) l.setError(error);
        if (onChange != null) e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { onChange.accept(s.toString()); }
        });
        return l;
    }

    public static TextInputLayout field(ViewGroup parent, String label, String tag, String value, Consumer<String> onChange) {
        return field(parent, label, tag, value, 1, 0, null, onChange);
    }

    public static final int PASSWORD = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
    public static final int EMAIL = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;
    public static final int PHONE = InputType.TYPE_CLASS_PHONE;
    public static final int DECIMAL = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;

    public static MaterialRadioButton radio(ViewGroup parent, String text, boolean checked, String tag, Runnable onPick) {
        MaterialRadioButton r = inflate(parent, R.layout.item_radio);
        r.setText(text);
        r.setChecked(checked);
        if (tag != null) r.setTag(tag);
        r.setOnClickListener(v -> onPick.run());
        return r;
    }

    /** Filter chips; one is always picked. Keys may be null ("all"). */
    public static ChipGroup chips(ViewGroup parent, List<String[]> keyAndLabel, String selected, String tagPrefix, Consumer<String> onPick) {
        View scroller = inflate(parent, R.layout.item_chip_group);
        ChipGroup g = scroller.findViewById(R.id.chips);
        for (String[] kl : keyAndLabel) {
            Chip c = (Chip) LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chip, g, false);
            c.setId(View.generateViewId());
            c.setText(kl[1]);
            if (tagPrefix != null) c.setTag(tagPrefix + (kl[0] == null ? "all" : kl[0]));
            c.setChecked(Objects.equals(kl[0], selected));
            c.setOnClickListener(v -> onPick.accept(kl[0]));
            g.addView(c);
        }
        return g;
    }

    // ------------------------------------------------------------------ dialogs

    /** Asks before an action that can't be undone. */
    public static void confirm(Context c, String title, String text, String confirm, Runnable onConfirm) {
        new MaterialAlertDialogBuilder(c).setTitle(title).setMessage(text)
                .setPositiveButton(confirm, (d, w) -> onConfirm.run())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** An empty dialog body to add fields to; [root] receives the scrolling wrapper to pass to setView. */
    public static LinearLayout dialogBody(Context c, View[] root) {
        View v = LayoutInflater.from(c).inflate(R.layout.dialog_body, null, false);
        root[0] = v;
        return v.findViewById(R.id.dialog_body);
    }
}
