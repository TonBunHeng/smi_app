package com.smartintern.student.ui.supervisor;

import android.os.Bundle;
import android.view.View;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Report;
import com.smartintern.student.data.Models.ReportsRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.common.ReportDetailFragment;

import java.util.Arrays;

/** Reports to review, waiting ones first. Placement 0 lists every assigned student's reports (the "Reviews" tab). */
public class ReviewQueueFragment extends Screen<ReportsRes> {
    public static ReviewQueueFragment of(int placement) {
        Bundle b = new Bundle();
        b.putInt("placement", placement);
        return with(new ReviewQueueFragment(), b);
    }

    private String status;
    private boolean statusSet;

    private int placement() { return intArg("placement"); }

    @Override protected String name() { return "reviews"; }
    @Override protected String title() { return getString(R.string.review_reports); }

    @Override
    protected ReportsRes load(IisApi api) throws Exception {
        return Net.exec(api.reports(null, status, placement() > 0 ? placement() : null, null));
    }

    @Override
    protected void setup() {
        if (!statusSet) { status = placement() == 0 ? "pending" : null; statusSet = true; }
        header.setVisibility(View.VISIBLE);
        Ui.space(header, 12);
        Ui.chips(header, Arrays.asList(new String[]{"pending", getString(R.string.pending)}, new String[]{"approved", getString(R.string.approved)},
                new String[]{"rejected", getString(R.string.rejected)}, new String[]{null, getString(R.string.all)}), status, "rfilter_", k -> { status = k; reload(false); });
    }

    @Override
    protected void render(ReportsRes res) {
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_reports));
        for (Report r : res.items) {
            var c = Ui.card(content, "review_" + r.id, x -> push(ReportDetailFragment.of(r.id)));
            var row = Ui.row(c);
            var col = Ui.column(row);
            Ui.text(col, r.student != null ? r.student.name : "", R.style.Text_Title);
            Ui.text(col, r.title, R.style.Text_Body).setTextSize(13);
            Ui.text(col, getString(R.string.sent_on, Fmt.dateTime(r.submitted_at)), R.style.Text_Tiny);
            Ui.status(row, r.status, r.status_label);
        }
        if (res.meta != null && res.meta.last_page > 1) Ui.text(content, getString(R.string.showing_of, res.items.size(), res.meta.total), R.style.Text_Tiny);
    }
}
