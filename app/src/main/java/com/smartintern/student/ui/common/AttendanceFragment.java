package com.smartintern.student.ui.common;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Attendance;
import com.smartintern.student.data.Models.AttendanceRes;
import com.smartintern.student.data.Models.CorrectReq;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.PunchReq;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Pickers;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.supervisor.AttendanceQrFragment;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Attendance. Students check in and out (button or the supervisor's QR code); supervisors correct a shift and show the QR code.
 * Placement 0 means every placement the user can see.
 */
public class AttendanceFragment extends Screen<AttendanceFragment.Data> {
    public static class Data {
        final AttendanceRes res;
        final List<Placement> placements;
        Data(AttendanceRes res, List<Placement> placements) { this.res = res; this.placements = placements; }
    }

    public static AttendanceFragment of(int placement) {
        Bundle b = new Bundle();
        b.putInt("placement", placement);
        return with(new AttendanceFragment(), b);
    }

    private int placement() { return intArg("placement"); }

    @Override protected String name() { return "attendance"; }
    @Override protected String title() { return getString(R.string.attendance); }

    @Override
    protected Data load(IisApi api) throws Exception {
        int p = placement();
        return new Data(Net.exec(api.attendance(p > 0 ? p : null, null)), Net.exec(api.placements("active", null)).items);
    }

    @Override
    protected void setup() {
        if (supervisor() && placement() > 0) action(R.drawable.ic_qr_code_2, "QR", () -> push(AttendanceQrFragment.of(placement())));
    }

    @Override
    protected void render(Data d) {
        boolean sup = supervisor();
        int placement = placement();
        Map<Integer, String> names = new HashMap<>();
        for (Placement p : d.placements) names.put(p.id, p.student != null ? p.student.name : Ui.or(p.program.title, ""));

        var tiles = Ui.tiles(content);
        Ui.tile(tiles, d.res.totals.days, getString(R.string.days), R.color.blue, null);
        Ui.tile(tiles, Fmt.one(d.res.totals.hours), getString(R.string.hours), R.color.green, null, null);
        Ui.tile(tiles, d.res.totals.open, getString(R.string.not_checked_out), R.color.orange, null);

        if (!sup) {
            boolean any = false;
            for (Placement p : d.placements) {
                if (placement != 0 && p.id != placement) continue;
                any = true;
                Attendance today = null;
                for (Attendance a : d.res.items) {
                    if (a.registration_id == p.id && Fmt.today().equals(Fmt.day(a.work_date))) { today = a; break; }
                }
                String action = today == null ? "in" : today.checked_out == null ? "out" : null;
                var c = Ui.card(content);
                Ui.text(c, Ui.or(p.program.title, ""), R.style.Text_Subtitle);
                String line = "in".equals(action) ? getString(R.string.not_checked_in_today)
                        : "out".equals(action) ? getString(R.string.checked_in_at, Fmt.time(today.checked_in))
                        : getString(R.string.done_today, Fmt.one(today.hours));
                Ui.text(c, line, R.style.Text_Small);
                if (action != null) {
                    Ui.space(c, 8);
                    var row = Ui.tiles(c);
                    boolean in = "in".equals(action);
                    MaterialButton punch = Ui.filled(row, in ? "Check-in" : "Check-out", in ? R.color.green : R.color.orange, "punch_" + action,
                            x -> act(getString(in ? R.string.checked_in : R.string.checked_out), api -> Net.exec(api.punch(p.id, new PunchReq(action)))));
                    punch.setEnabled(!isBusy());
                    MaterialButton scan = Ui.outlined(row, getString(R.string.scan_qr), R.drawable.ic_qr_code_scanner, "scan_qr", x -> push(ScanFragment.of(p.id)));
                    Ui.weight(scan, 1f);
                }
            }
            if (!any) Ui.text(Ui.card(content), getString(R.string.no_running_internship_attendance), R.style.Text_Muted);
        } else if (placement == 0) {
            Ui.section(content, getString(R.string.pick_student_attendance));
            for (Placement p : d.placements) {
                Ui.menu(content, p.student != null ? p.student.name : "", R.drawable.ic_person, "att_p" + p.id, 0, p.program.title,
                        x -> push(AttendanceFragment.of(p.id)));
            }
        }

        Ui.section(content, getString(R.string.history));
        if (d.res.items.isEmpty()) Ui.empty(content, getString(R.string.no_attendance));
        for (Attendance a : d.res.items) {
            var c = Ui.card(content, "shift_" + a.id, sup ? x -> correct(a) : null);
            var row = Ui.row(c);
            var col = Ui.column(row);
            Ui.text(col, Fmt.date(a.work_date), R.style.Text_Subtitle);
            if (sup && placement == 0) Ui.text(col, Ui.or(names.get(a.registration_id), ""), R.style.Text_Small);
            Ui.text(col, Fmt.time(a.checked_in) + " → " + Fmt.time(a.checked_out) + " · " + getString(R.string.n_hours, Fmt.one(a.hours)), R.style.Text_Small);
            if (a.note != null) Ui.text(col, a.note, R.style.Text_Tiny);
            var end = Ui.column(row);
            ((android.widget.LinearLayout.LayoutParams) end.getLayoutParams()).weight = 0;
            end.getLayoutParams().width = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
            end.setGravity(android.view.Gravity.END);
            Ui.pill(end, (a.method != null ? a.method : "manual").toUpperCase(java.util.Locale.ROOT), R.color.pill_blue, R.color.blue);
            if (a.corrected) Ui.text(end, getString(R.string.corrected), R.style.Text_Tiny, R.color.orange);
        }
        if (d.res.meta != null && d.res.meta.last_page > 1) Ui.text(content, getString(R.string.showing_of, d.res.items.size(), d.res.meta.total), R.style.Text_Tiny);
    }

    /** A supervisor corrects one shift; a reason is required. */
    private void correct(Attendance a) {
        OffsetDateTime inAt = Fmt.instant(a.checked_in), outAt = Fmt.instant(a.checked_out);
        int[] in = {inAt != null ? inAt.getHour() : 8, inAt != null ? inAt.getMinute() : 0};
        Integer[] out = {outAt != null ? outAt.getHour() : null, outAt != null ? outAt.getMinute() : 0};
        String[] note = {""};
        View[] root = new View[1];
        var body = Ui.dialogBody(requireContext(), root);
        MaterialButton inButton = Ui.outlined(body, getString(R.string.in_at, Fmt.hm(in[0], in[1])), 0, "pick_in", null);
        MaterialButton outButton = Ui.outlined(body, getString(R.string.out_at, out[0] != null ? Fmt.hm(out[0], out[1]) : "—"), 0, "pick_out", null);
        inButton.getLayoutParams().width = android.view.ViewGroup.LayoutParams.MATCH_PARENT;
        outButton.getLayoutParams().width = android.view.ViewGroup.LayoutParams.MATCH_PARENT;
        inButton.setOnClickListener(x -> Pickers.time(requireContext(), in[0], in[1], (h, m) -> {
            in[0] = h; in[1] = m;
            inButton.setText(getString(R.string.in_at, Fmt.hm(h, m)));
        }));
        outButton.setOnClickListener(x -> Pickers.time(requireContext(), out[0] != null ? out[0] : 17, out[1], (h, m) -> {
            out[0] = h; out[1] = m;
            outButton.setText(getString(R.string.out_at, Fmt.hm(h, m)));
        }));
        TextInputLayout reason = Ui.field(body, getString(R.string.reason_required), "correct_note", "", s -> note[0] = s);
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.correct_attendance, Fmt.date(a.work_date)))
                .setView(root[0])
                .setPositiveButton(R.string.save, (dl, w) -> {
                    CorrectReq req = new CorrectReq(Fmt.hm(in[0], in[1]), out[0] != null ? Fmt.hm(out[0], out[1]) : null, note[0]);
                    act(getString(R.string.attendance_corrected), api -> Net.exec(api.correctAttendance(a.id, req)));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
        Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        save.setTag("save_correction");
        save.setEnabled(false);
        reason.getEditText().addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { save.setEnabled(!s.toString().trim().isEmpty()); }
        });
    }
}
