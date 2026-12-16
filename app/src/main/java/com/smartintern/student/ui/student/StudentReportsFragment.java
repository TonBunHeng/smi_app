package com.smartintern.student.ui.student;

import android.view.View;

import com.google.android.material.tabs.TabLayout;
import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Report;
import com.smartintern.student.data.Models.ReportsRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.common.ReportDetailFragment;

/** The student's "Reports" tab: weekly and final reports, and a button for a new one. */
public class StudentReportsFragment extends Screen<ReportsRes> {
    private String type = "weekly";

    @Override protected String name() { return "reports"; }
    @Override protected String title() { return getString(R.string.reports); }
    @Override protected ReportsRes load(IisApi api) throws Exception { return Net.exec(api.reports(type, null, null, null)); }

    @Override
    protected void setup() {
        showFab(R.drawable.ic_add, getString(R.string.new_item), "new_report", () -> push(ReportEditorFragment.create(type)));
        header.setVisibility(View.VISIBLE);
        TabLayout tabs = Ui.inflate(header, R.layout.item_tabs);
        TabLayout.Tab weekly = tabs.newTab().setText(R.string.weekly).setTag("weekly");
        TabLayout.Tab fin = tabs.newTab().setText(R.string.final_short).setTag("final");
        tabs.addTab(weekly, "weekly".equals(type));
        tabs.addTab(fin, "final".equals(type));
        weekly.view.setTag("tab_weekly");
        fin.view.setTag("tab_final");
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab t) { type = (String) t.getTag(); data = null; reload(false); }
            @Override public void onTabUnselected(TabLayout.Tab t) {}
            @Override public void onTabReselected(TabLayout.Tab t) {}
        });
    }

    @Override
    protected void render(ReportsRes res) {
        if (res.items.isEmpty()) Ui.empty(content, getString("weekly".equals(type) ? R.string.no_weekly_reports : R.string.no_final_report));
        for (Report r : res.items) {
            var c = Ui.card(content, "report_" + r.id, x -> push(ReportDetailFragment.of(r.id)));
            var row = Ui.row(c);
            var col = Ui.column(row);
            Ui.text(col, r.title, R.style.Text_Subtitle);
            Ui.text(col, !Ui.blank(r.period_label) ? r.period_label : Fmt.dateTime(r.submitted_at), R.style.Text_Small);
            Ui.status(row, r.reviewState(), null);
            if (!Ui.blank(r.feedback)) Ui.text(c, r.feedback, R.style.Text_Small, R.color.blue).setMaxLines(2);
        }
    }
}
