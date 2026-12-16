package com.smartintern.student.ui.student;

import android.os.Bundle;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.MyApplication;
import com.smartintern.student.data.Models.ProgramDetail;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

/** One program, with Apply while it takes applications. */
public class ProgramDetailFragment extends Screen<ProgramDetail> {
    public static ProgramDetailFragment of(int id) {
        Bundle b = new Bundle();
        b.putInt("id", id);
        return with(new ProgramDetailFragment(), b);
    }

    @Override protected String name() { return "program"; }
    @Override protected String title() { return getString(R.string.program); }
    @Override protected ProgramDetail load(IisApi api) throws Exception { return Net.exec(api.program(intArg("id"))); }

    @Override
    protected void render(ProgramDetail p) {
        var c = Ui.card(content);
        Ui.text(c, p.title, R.style.Text_Heading);
        Ui.text(c, Ui.or(p.company.name, ""), R.style.Text_Body, R.color.blue);
        Ui.space(c, 6);
        Ui.info(c, getString(R.string.department), p.department);
        Ui.info(c, getString(R.string.type), getString("part_time".equals(p.employment_type) ? R.string.part_time : R.string.full_time));
        Ui.info(c, getString(R.string.dates), Fmt.date(p.start_date) + " – " + Fmt.date(p.end_date));
        Ui.info(c, getString(R.string.places_left), p.slots_left + " / " + p.slots);
        if (p.description != null) { Ui.space(c, 6); Ui.text(c, p.description, R.style.Text_Body); }

        var co = Ui.card(content);
        Ui.section(co, getString(R.string.company));
        Ui.info(co, getString(R.string.industry), p.company.industry);
        Ui.info(co, getString(R.string.address), p.company.address);
        if (p.company.description != null) Ui.text(co, p.company.description, R.style.Text_Muted);

        MyApplication mine = p.my_application;
        if (mine != null) {
            var m = Ui.card(content, "my_application", null);
            var row = Ui.row(m);
            Ui.weight(Ui.text(row, getString(R.string.your_application), R.style.Text_Body), 1f);
            Ui.status(row, mine.status, null);
        } else if (p.accepting) {
            Ui.primary(content, getString(isBusy() ? R.string.sending : R.string.apply), 0, R.color.green, "apply",
                    x -> act(null, api -> Net.exec(api.apply(p.id)))).setEnabled(!isBusy());
        } else {
            Ui.text(content, getString(R.string.program_closed), R.style.Text_Body, R.color.orange);
        }
    }
}
