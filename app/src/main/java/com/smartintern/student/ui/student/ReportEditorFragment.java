package com.smartintern.student.ui.student;

import android.os.Bundle;
import android.widget.RadioGroup;

import com.google.android.material.button.MaterialButton;
import com.smartintern.student.R;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.Report;
import com.smartintern.student.data.Models.ReportReq;
import com.smartintern.student.data.Models.ReportUpdate;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

import java.util.List;

/** Writes a new report, or edits a draft or pending one. */
public class ReportEditorFragment extends Screen<ReportEditorFragment.Data> {
    public static class Data {
        final Report report;
        final List<Placement> placements;
        Data(Report report, List<Placement> placements) { this.report = report; this.placements = placements; }
    }

    public static ReportEditorFragment create(String type) {
        Bundle b = new Bundle();
        b.putString("type", type);
        return with(new ReportEditorFragment(), b);
    }

    public static ReportEditorFragment edit(int id) {
        Bundle b = new Bundle();
        b.putString("type", "weekly");
        b.putInt("id", id);
        return with(new ReportEditorFragment(), b);
    }

    private String notes;
    private Integer target;

    private Integer id() { int i = intArg("id"); return i > 0 ? i : null; }
    private String type() { String t = strArg("type"); return data != null && data.report != null ? data.report.type : t != null ? t : "weekly"; }

    @Override protected String name() { return "report_editor"; }

    @Override
    protected String title() {
        if (id() != null) return getString(R.string.edit_report);
        return getString("final".equals(strArg("type")) ? R.string.new_final_report : R.string.new_weekly_report);
    }

    @Override
    protected Data load(IisApi api) throws Exception {
        Integer id = id();
        return new Data(id != null ? Net.exec(api.report(id)) : null, Net.exec(api.placements("active", null)).items);
    }

    @Override
    protected void render(Data d) {
        refresh.setEnabled(false); // a pull would throw away the text
        if (notes == null) notes = d.report != null && d.report.notes != null ? d.report.notes : "";
        if (target == null && !d.placements.isEmpty()) target = d.placements.get(0).id;
        if (id() == null && d.placements.isEmpty()) {
            Ui.text(Ui.card(content), getString(R.string.reports_need_internship), R.style.Text_Body, R.color.orange).setTag("no_placement");
            return;
        }
        if (id() == null && d.placements.size() > 1) {
            var c = Ui.card(content);
            Ui.text(c, getString(R.string.internship), R.style.Text_Subtitle);
            RadioGroup g = new RadioGroup(requireContext());
            c.addView(g);
            for (Placement p : d.placements) Ui.radio(g, Ui.or(p.program.title, ""), target != null && target == p.id, "target_" + p.id, () -> target = p.id);
        }
        boolean fin = "final".equals(type());
        var counter = new android.widget.TextView[1];
        Ui.field(content, getString(fin ? R.string.internship_summary : R.string.work_this_week), "report_text", notes, 8, 0, null, s -> {
            notes = s;
            if (counter[0] != null) counter[0].setText(getString(R.string.max_chars, s.length()));
        });
        counter[0] = Ui.text(content, getString(R.string.max_chars, notes.length()), R.style.Text_Tiny);
        Ui.space(content, 10);
        var row = Ui.tiles(content);
        if (d.report == null || "draft".equals(d.report.reviewState())) {
            MaterialButton draft = Ui.outlined(row, getString(R.string.save_draft), 0, "save_draft", x -> save(false));
            Ui.weight(draft, 1f);
        }
        Ui.filled(row, getString(R.string.submit), R.color.green, "submit_report", x -> { if (!Ui.blank(notes)) save(true); });
    }

    private void save(boolean submit) {
        Integer id = id();
        String text = Ui.blank(notes) ? null : notes;
        String type = type();
        Integer t = target;
        act(getString(submit ? R.string.submitted_done : R.string.draft_saved), false, (IisApi api) -> id == null
                ? Net.exec(api.createReport(new ReportReq(type, text, submit, t)))
                : Net.exec(api.updateReport(id, new ReportUpdate(text, submit))), r -> back());
    }
}
