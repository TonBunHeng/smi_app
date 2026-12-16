package com.smartintern.student.ui.student;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.PlacementsRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.common.PlacementFragment;

/** The student's "Internship" tab: programs, applications and every placement. */
public class InternshipHubFragment extends Screen<PlacementsRes> {
    @Override protected String name() { return "s_internship"; }
    @Override protected String title() { return getString(R.string.internship); }
    @Override protected PlacementsRes load(IisApi api) throws Exception { return Net.exec(api.placements(null, null)); }

    @Override
    protected void render(PlacementsRes res) {
        var row = Ui.tiles(content);
        Ui.weight(Ui.menu(row, getString(R.string.programs), R.drawable.ic_search, "hub_programs", 0, getString(R.string.browse), x -> push(new ProgramsFragment())), 1f);
        Ui.weight(Ui.menu(row, getString(R.string.applications), R.drawable.ic_assignment, "hub_applications", 0, getString(R.string.status), x -> push(new ApplicationsFragment())), 1f);

        Ui.section(content, getString(R.string.placements));
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_placements));
        for (Placement p : res.items) {
            var c = Ui.card(content, "placement_" + p.id, x -> push(PlacementFragment.of(p.id)));
            var r = Ui.row(c);
            var col = Ui.column(r);
            Ui.text(col, Ui.or(p.program.title, ""), R.style.Text_Title);
            Ui.text(col, Ui.or(p.company.name, ""), R.style.Text_Muted);
            Ui.text(col, Fmt.date(p.program.start_date) + " – " + Fmt.date(p.program.end_date), R.style.Text_Small);
            Ui.text(col, getString(R.string.supervisor_is, p.supervisor != null ? p.supervisor.name : getString(R.string.not_assigned_yet)), R.style.Text_Small);
            Ui.status(r, p.status, p.status_label);
        }
    }
}
