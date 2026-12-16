package com.smartintern.student.ui.common;

import android.content.Context;
import android.os.Bundle;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.CommentReq;
import com.smartintern.student.data.Models.Feedback;
import com.smartintern.student.data.Models.NotesReq;
import com.smartintern.student.data.Models.Report;
import com.smartintern.student.data.Models.ReviewReq;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.student.ReportEditorFragment;

import java.util.ArrayList;
import java.util.List;

/** A report and its review thread. Students edit, resubmit and comment; supervisors approve, reject and comment. */
public class ReportDetailFragment extends Screen<Report> {
    public static ReportDetailFragment of(int id) {
        Bundle b = new Bundle();
        b.putInt("id", id);
        return with(new ReportDetailFragment(), b);
    }

    private String comment = "", feedback = "", resubmit = "";

    @Override protected String name() { return "report"; }
    @Override protected String title() { return getString(R.string.report); }
    @Override protected Report load(IisApi api) throws Exception { return Net.exec(api.report(intArg("id"))); }

    @Override
    protected void render(Report r) {
        boolean sup = supervisor();
        String state = r.reviewState();
        var c = Ui.card(content);
        var row = Ui.row(c);
        var col = Ui.column(row);
        Ui.text(col, r.title, R.style.Text_Title).setTextSize(17);
        List<String> who = new ArrayList<>();
        if (r.student != null) who.add(r.student.name);
        if (r.program != null) who.add(r.program);
        if (r.company != null) who.add(r.company);
        Ui.text(col, android.text.TextUtils.join(" · ", who), R.style.Text_Small);
        Ui.status(row, state, sup ? r.status_label : null);
        Ui.info(c, getString(R.string.type), "final".equals(r.type) ? getString(R.string.final_report)
                : getString(R.string.weekly_week_n, r.week_number != null ? String.valueOf(r.week_number) : "-"));
        Ui.info(c, getString(R.string.period), !Ui.blank(r.period_label) ? r.period_label : Fmt.date(r.period_start) + " – " + Fmt.date(r.period_end));
        Ui.info(c, getString(R.string.submitted_on), Fmt.dateTime(r.submitted_at));
        Ui.space(c, 6);
        Ui.text(c, !Ui.blank(r.notes) ? r.notes : getString(R.string.no_content), R.style.Text_Body).setTag("report_notes");
        if (!Ui.blank(r.feedback)) {
            Ui.space(c, 8);
            Ui.text(c, getString(R.string.feedback_is, r.feedback), R.style.Text_Muted, R.color.blue);
        }

        if (!sup && ("draft".equals(state) || "pending".equals(state))) {
            var edit = Ui.outlined(content, getString(R.string.edit), R.drawable.ic_edit, "edit_report", x -> push(ReportEditorFragment.edit(r.id)));
            edit.getLayoutParams().width = android.view.ViewGroup.LayoutParams.MATCH_PARENT;
            Ui.space(content, 10);
        }
        if (r.can_review) {
            var box = Ui.card(content, "review_box", null);
            Ui.section(box, getString(R.string.review));
            Ui.field(box, getString(R.string.feedback_required_to_reject), "review_feedback", feedback, 2, 0, null, s -> feedback = s);
            Ui.space(box, 8);
            var buttons = Ui.tiles(box);
            Ui.filled(buttons, getString(R.string.approve), R.color.green, "approve",
                    x -> act(getString(R.string.approved_done), api -> Net.exec(api.reviewReport(r.id, new ReviewReq("approved", blankToNull(feedback)))))).setEnabled(!isBusy());
            Ui.filled(buttons, getString(R.string.reject), R.color.red, "reject",
                    x -> act(getString(R.string.rejected_done), api -> Net.exec(api.reviewReport(r.id, new ReviewReq("rejected", blankToNull(feedback)))))).setEnabled(!isBusy());
        }
        if (r.can_resubmit) {
            var box = Ui.card(content, "resubmit_box", null);
            Ui.section(box, getString(R.string.revise_resubmit));
            Ui.field(box, getString(R.string.revised_content), "resubmit_notes", resubmit, 4, 0, null, s -> resubmit = s);
            Ui.space(box, 8);
            Ui.primary(box, getString(R.string.resubmit), "resubmit", x -> {
                if (Ui.blank(resubmit)) return;
                String notes = resubmit;
                act(getString(R.string.resubmitted), true, api -> Net.exec(api.resubmitReport(r.id, new NotesReq(notes))), x2 -> { resubmit = ""; });
            });
        }

        Ui.section(content, getString(R.string.thread) + " (" + r.thread.size() + ")");
        for (Feedback f : r.thread) {
            var fc = Ui.card(content);
            var fr = Ui.row(fc);
            Ui.weight(Ui.text(fr, f.author != null ? f.author.name : "", R.style.Text_Subtitle), 1f);
            Ui.status(fr, f.decision, decisionText(requireContext(), f.decision));
            if (f.comment != null) Ui.text(fc, f.comment, R.style.Text_Body);
            Ui.text(fc, Fmt.dateTime(f.created_at), R.style.Text_Tiny);
        }
        if (!"draft".equals(state)) {
            var cr = Ui.row(content);
            Ui.weight(Ui.field(cr, getString(R.string.write_comment), "comment_input", comment, s -> comment = s), 1f);
            var send = Ui.textButton(cr, "", R.drawable.ic_send, R.color.blue, "comment_send", x -> {
                if (Ui.blank(comment)) return;
                String text = comment;
                act(getString(R.string.comment_sent), true, api -> Net.exec(api.commentReport(r.id, new CommentReq(text))), x2 -> { comment = ""; });
            });
            send.setContentDescription(getString(R.string.send));
        }
    }

    private static String blankToNull(String s) { return Ui.blank(s) ? null : s; }

    public static String decisionText(Context c, String d) {
        switch (d) {
            case "approved": return c.getString(R.string.decision_approved);
            case "rejected": return c.getString(R.string.decision_rejected);
            case "comment": return c.getString(R.string.decision_comment);
            case "resubmitted": return c.getString(R.string.decision_resubmitted);
            case "submitted": return c.getString(R.string.decision_submitted);
            default: return d;
        }
    }
}
