package com.smartintern.student.ui;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.Progress;

/** Cards that more than one screen shows. */
public final class Cards {
    private Cards() {}

    /** How far an internship has come: time, attendance and reports. */
    public static void progress(ViewGroup parent, Progress pr) {
        var c = Ui.card(parent, "progress", null);
        var ctx = parent.getContext();
        Ui.section(c, ctx.getString(R.string.progress));
        LinearProgressIndicator bar = new LinearProgressIndicator(ctx);
        bar.setMax(100);
        bar.setProgress(pr.elapsed_percent);
        bar.setIndicatorColor(Ui.color(ctx, R.color.blue));
        bar.setTrackColor(Ui.color(ctx, R.color.line));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = lp.bottomMargin = Ui.dp(ctx, 6);
        c.addView(bar, lp);
        Ui.text(c, ctx.getString(R.string.progress_line, pr.elapsed_percent, pr.days_left), R.style.Text_Small);
        Ui.info(c, ctx.getString(R.string.days_attended), ctx.getString(R.string.days_hours, pr.days_attended, Fmt.one(pr.hours)));
        Ui.info(c, ctx.getString(R.string.last_attended), Fmt.date(pr.last_attended));
        Ui.info(c, ctx.getString(R.string.weekly_reports), ctx.getString(R.string.weekly_counts, pr.weekly_sent, pr.weekly_approved, pr.weekly_due));
        Ui.info(c, ctx.getString(R.string.final_report), pr.final_status != null ? Ui.statusText(ctx, pr.final_status) : ctx.getString(R.string.not_sent_yet));
        if (!pr.issues.isEmpty()) {
            Ui.space(c, 4);
            for (String issue : pr.issues) Ui.text(c, "• " + issue, R.style.Text_Small, R.color.orange);
        }
    }

    /** One student's placement, for the supervisor's lists. */
    public static void placement(ViewGroup parent, Placement p, View.OnClickListener onClick) {
        var ctx = parent.getContext();
        var c = Ui.card(parent, "student_" + p.id, onClick);
        var row = Ui.row(c);
        Ui.avatarStart(row, p.student != null ? p.student.name : "?", 44);
        var col = Ui.column(row);
        Ui.text(col, p.student != null ? p.student.name : "", R.style.Text_Title);
        Ui.text(col, Ui.or(p.program.title, "") + " · " + Ui.or(p.company.name, ""), R.style.Text_Small).setMaxLines(1);
        if (p.progress != null) {
            Progress pr = p.progress;
            Ui.text(col, ctx.getString(R.string.placement_progress_line, pr.elapsed_percent, pr.days_attended, pr.weekly_sent, pr.weekly_due), R.style.Text_Tiny);
            if (!pr.issues.isEmpty()) Ui.text(col, pr.issues.get(0), R.style.Text_Tiny, R.color.orange).setMaxLines(1);
        }
        Ui.status(row, p.status, p.status_label);
    }
}
