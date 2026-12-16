package com.smartintern.student.ui.supervisor;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Evaluation;
import com.smartintern.student.data.Models.EvaluationsRes;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.SupervisorDashboard;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.common.PlacementFragment;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A summary of every assigned student: attendance, reports, evaluation and outcome. */
public class SummaryFragment extends Screen<SummaryFragment.Data> {
    public static class Data {
        final SupervisorDashboard dash;
        final List<Placement> running, completed;
        final EvaluationsRes evaluations;
        Data(SupervisorDashboard dash, List<Placement> running, List<Placement> completed, EvaluationsRes evaluations) {
            this.dash = dash; this.running = running; this.completed = completed; this.evaluations = evaluations;
        }
    }

    @Override protected String name() { return "summary"; }
    @Override protected String title() { return getString(R.string.summary_report); }

    @Override
    protected Data load(IisApi api) throws Exception {
        return new Data(Net.exec(api.supervisorDashboard()), Net.exec(api.progress(null)).items,
                Net.exec(api.placements("completed", null)).items, Net.exec(api.evaluations(null)));
    }

    @Override
    protected void render(Data d) {
        Map<Integer, Evaluation> grades = new HashMap<>();
        for (Evaluation e : d.evaluations.items) grades.put(e.registration_id, e);
        double hours = 0;
        for (Placement p : d.running) if (p.progress != null) hours += p.progress.hours;
        int passed = 0;
        double sum = 0;
        for (Evaluation e : d.evaluations.items) { if (e.passed) passed++; sum += e.grade; }

        var c = Ui.card(content);
        Ui.section(c, getString(R.string.totals));
        Ui.info(c, getString(R.string.active_students), String.valueOf(d.running.size()));
        Ui.info(c, getString(R.string.completed), String.valueOf(d.completed.size()));
        Ui.info(c, getString(R.string.present_today), String.valueOf(d.dash.stats.present_today));
        Ui.info(c, getString(R.string.total_hours), Fmt.one(hours));
        Ui.info(c, getString(R.string.reports_to_review), String.valueOf(d.dash.stats.reports_to_review));
        Ui.info(c, getString(R.string.evaluations), getString(R.string.evaluations_passed, d.evaluations.items.size(), passed));
        Ui.info(c, getString(R.string.average_grade), d.evaluations.items.isEmpty() ? null : Fmt.one(sum / d.evaluations.items.size()));

        Ui.section(content, getString(R.string.running));
        for (Placement p : d.running) row(p, grades.get(p.id));
        if (!d.completed.isEmpty()) {
            Ui.section(content, getString(R.string.completed));
            for (Placement p : d.completed) row(p, grades.get(p.id));
        }
    }

    private void row(Placement p, Evaluation e) {
        var c = Ui.card(content, null, x -> push(PlacementFragment.of(p.id)));
        Ui.text(c, p.student != null ? p.student.name : "", R.style.Text_Title);
        Ui.text(c, Ui.or(p.program.title, ""), R.style.Text_Small);
        if (p.progress != null) Ui.text(c, getString(R.string.summary_progress, p.progress.days_attended, Fmt.one(p.progress.hours),
                p.progress.weekly_approved, p.progress.weekly_due), R.style.Text_Body).setTextSize(12);
        String grade = e == null ? getString(R.string.not_evaluated_yet)
                : getString(R.string.grade_line, Fmt.one(e.grade), Ui.or(e.band, ""), getString(e.passed ? R.string.passed : R.string.failed));
        Ui.text(c, grade, R.style.Text_Small, e != null && e.passed ? R.color.green : R.color.muted);
    }
}
