package com.smartintern.student.ui.supervisor;

import android.os.Bundle;
import android.widget.TextView;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Criterion;
import com.smartintern.student.data.Models.EvaluationReq;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The supervisor scores a student on each criterion; the grade is previewed before it is sent. */
public class EvaluateFragment extends Screen<EvaluateFragment.Data> {
    public static class Data {
        final Placement placement;
        final List<Criterion> criteria;
        Data(Placement placement, List<Criterion> criteria) { this.placement = placement; this.criteria = criteria; }
    }

    public static EvaluateFragment of(int placement) {
        Bundle b = new Bundle();
        b.putInt("placement", placement);
        return with(new EvaluateFragment(), b);
    }

    private final Map<Integer, String> scores = new HashMap<>();
    private String notes = "";
    private TextView preview;

    @Override protected String name() { return "evaluate"; }
    @Override protected String title() { return getString(R.string.evaluate); }

    @Override
    protected Data load(IisApi api) throws Exception {
        int p = intArg("placement");
        return new Data(Net.exec(api.placement(p)), Net.exec(api.criteria()).items);
    }

    @Override
    protected void render(Data d) {
        refresh.setEnabled(false);
        var c = Ui.card(content);
        Ui.text(c, d.placement.student != null ? d.placement.student.name : "", R.style.Text_Title);
        Ui.text(c, Ui.or(d.placement.program.title, ""), R.style.Text_Muted);
        if (d.placement.evaluated) Ui.text(c, getString(R.string.already_evaluated_replace), R.style.Text_Small, R.color.orange);
        if (d.criteria.isEmpty()) Ui.text(content, getString(R.string.no_criteria), R.style.Text_Body, R.color.orange);
        for (Criterion cr : d.criteria) {
            var cc = Ui.card(content);
            Ui.text(cc, getString(R.string.criterion_line, cr.name, Fmt.whole(cr.max_score), cr.weight), R.style.Text_Subtitle);
            if (cr.description != null) Ui.text(cc, cr.description, R.style.Text_Small);
            Ui.field(cc, getString(R.string.score), "score_" + cr.id, scores.get(cr.id), 1, Ui.DECIMAL, null, s -> { scores.put(cr.id, s); update(); });
        }
        Ui.field(content, getString(R.string.comments_required), "evaluation_notes", notes, 3, 0, null, s -> { notes = s; update(); });
        preview = Ui.text(content, "", R.style.Text_Body, R.color.blue);
        Ui.primary(content, getString(R.string.submit_evaluation), "submit_evaluation", x -> submit());
        update();
    }

    /** The scores as numbers, or null while one is missing or not a number. */
    private Map<String, Double> parsed() {
        if (data == null || data.criteria.isEmpty()) return null;
        Map<String, Double> out = new LinkedHashMap<>();
        for (Criterion cr : data.criteria) {
            String s = scores.get(cr.id);
            if (s == null) return null;
            try { out.put(String.valueOf(cr.id), Double.parseDouble(s.replace(',', '.').trim())); } catch (NumberFormatException e) { return null; }
        }
        return out;
    }

    private void update() {
        if (preview == null) return;
        Map<String, Double> p = parsed();
        if (p == null || Ui.blank(notes)) { preview.setText(""); return; }
        double sum = 0, weights = 0;
        for (Criterion cr : data.criteria) {
            sum += p.get(String.valueOf(cr.id)) / cr.max_score * cr.weight;
            weights += cr.weight;
        }
        preview.setText(getString(R.string.estimated_grade, Fmt.one(sum / weights * 100)));
    }

    private void submit() {
        Map<String, Double> p = parsed();
        if (p == null || Ui.blank(notes)) { Ui.toast(getString(R.string.fill_every_score)); return; }
        int placement = intArg("placement");
        String n = notes;
        act(getString(R.string.evaluation_saved), false, api -> Net.exec(api.evaluate(new EvaluationReq(placement, n, p))), e -> back());
    }
}
