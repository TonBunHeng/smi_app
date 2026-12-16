package com.smartintern.student.ui.common;

import android.os.Bundle;
import android.view.Gravity;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Evaluation;
import com.smartintern.student.data.Models.EvaluationsRes;
import com.smartintern.student.data.Models.Score;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.supervisor.EvaluateFragment;

/** Evaluations of one placement (or all, for placement 0): the grade, the band and each criterion's score. */
public class EvaluationsFragment extends Screen<EvaluationsRes> {
    public static EvaluationsFragment of(int placement) {
        Bundle b = new Bundle();
        b.putInt("placement", placement);
        return with(new EvaluationsFragment(), b);
    }

    private int placement() { return intArg("placement"); }

    @Override protected String name() { return "evaluations"; }
    @Override protected String title() { return getString(R.string.evaluations); }
    @Override protected EvaluationsRes load(IisApi api) throws Exception { return Net.exec(api.evaluations(placement() > 0 ? placement() : null)); }

    @Override
    protected void setup() {
        if (supervisor() && placement() > 0) action(R.drawable.ic_rate_review, getString(R.string.evaluate), () -> push(EvaluateFragment.of(placement())));
    }

    @Override
    protected void render(EvaluationsRes res) {
        Ui.text(content, getString(R.string.pass_mark, Fmt.whole(res.pass_mark)), R.style.Text_Small);
        Ui.space(content, 10);
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_evaluations));
        for (Evaluation e : res.items) {
            var c = Ui.card(content, "evaluation_" + e.id, null);
            var row = Ui.row(c);
            var col = Ui.column(row);
            Ui.text(col, e.student != null ? e.student.name : e.program != null ? e.program : getString(R.string.evaluation), R.style.Text_Title);
            Ui.text(col, (e.supervisor != null ? e.supervisor.name : "") + " · " + Fmt.date(e.evaluated_on), R.style.Text_Small);
            var end = new android.widget.LinearLayout(requireContext());
            end.setOrientation(android.widget.LinearLayout.VERTICAL);
            end.setGravity(Gravity.END);
            row.addView(end);
            Ui.text(end, Fmt.one(e.grade), R.style.Text_Stat, e.passed ? R.color.green : R.color.red);
            Ui.text(end, Ui.or(e.band, "") + " · " + getString(e.passed ? R.string.passed : R.string.failed), R.style.Text_Small);
            for (Score s : e.scores) {
                var sr = Ui.row(c);
                sr.setPadding(0, Ui.dp(requireContext(), 4), 0, 0);
                Ui.weight(Ui.text(sr, Ui.or(s.name, ""), R.style.Text_Body), 1f).setTextSize(13);
                Ui.text(sr, Fmt.one(s.score) + " / " + Fmt.whole(s.max_score), R.style.Text_Muted);
            }
            if (e.notes != null) {
                Ui.space(c, 6);
                Ui.text(c, e.notes, R.style.Text_Body).setTextSize(13);
            }
        }
    }
}
