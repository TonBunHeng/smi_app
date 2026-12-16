package com.smartintern.student.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;

import com.smartintern.student.data.Fmt;

import java.time.LocalDate;
import java.util.function.Consumer;

/** Date and time pickers. They show months and buttons in the app's language (see Locales). */
public final class Pickers {
    private Pickers() {}

    public interface TimeChosen { void picked(int hour, int minute); }

    public static void date(Context c, LocalDate initial, Consumer<LocalDate> onPick) {
        LocalDate d = initial != null ? initial : Fmt.today();
        new DatePickerDialog(c, (view, y, m, day) -> onPick.accept(LocalDate.of(y, m + 1, day)), d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth()).show();
    }

    public static void time(Context c, int hour, int minute, TimeChosen onPick) {
        new TimePickerDialog(c, (view, h, m) -> onPick.picked(h, m), hour, minute, true).show();
    }
}
