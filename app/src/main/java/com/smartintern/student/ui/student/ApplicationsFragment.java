package com.smartintern.student.ui.student;

import android.view.View;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.smartintern.student.R;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.ApplicationItem;
import com.smartintern.student.data.Models.ApplicationsRes;
import com.smartintern.student.data.Models.ReasonReq;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

/** The student's applications and their status; a pending one can be withdrawn. */
public class ApplicationsFragment extends Screen<ApplicationsRes> {
    @Override protected String name() { return "applications"; }
    @Override protected String title() { return getString(R.string.applications); }
    @Override protected ApplicationsRes load(IisApi api) throws Exception { return Net.exec(api.applications()); }

    @Override
    protected void render(ApplicationsRes res) {
        var tiles = Ui.tiles(content);
        Ui.tile(tiles, res.counts.pending, getString(R.string.pending), R.color.blue, null);
        Ui.tile(tiles, res.counts.approved, getString(R.string.approved), R.color.green, null);
        Ui.tile(tiles, res.counts.rejected, getString(R.string.rejected), R.color.orange, null);
        Ui.tile(tiles, res.counts.completed, getString(R.string.completed), R.color.teal, null);
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_applications));
        for (ApplicationItem a : res.items) {
            var c = Ui.card(content, "application_" + a.id, a.program_id != null ? x -> push(ProgramDetailFragment.of(a.program_id)) : null);
            var row = Ui.row(c);
            var col = Ui.column(row);
            Ui.text(col, a.title, R.style.Text_Title);
            Ui.text(col, a.company, R.style.Text_Muted);
            Ui.text(col, getString(R.string.applied_on, a.applied_label), R.style.Text_Small);
            Ui.status(row, a.lifecycle_status != null ? a.lifecycle_status : a.status, null);
            if (a.can_withdraw) Ui.textButton(c, getString(R.string.withdraw), 0, R.color.red, "withdraw_" + a.id, x -> withdraw(a));
        }
    }

    private void withdraw(ApplicationItem a) {
        String[] reason = {""};
        View[] root = new View[1];
        var body = Ui.dialogBody(requireContext(), root);
        Ui.field(body, getString(R.string.reason_optional), "withdraw_reason", "", s -> reason[0] = s);
        new MaterialAlertDialogBuilder(requireContext()).setTitle(getString(R.string.withdraw_named, a.title)).setView(root[0])
                .setPositiveButton(R.string.withdraw, (d, w) -> act(null, api -> Net.exec(api.withdraw(a.id, new ReasonReq(Ui.blank(reason[0]) ? null : reason[0])))))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
