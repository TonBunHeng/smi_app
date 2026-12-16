package com.smartintern.student.ui.supervisor;

import android.view.View;

import com.smartintern.student.R;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.PlacementsRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Cards;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.common.PlacementFragment;

import java.util.Arrays;

/** Every running internship with its progress; optionally only those that need attention. */
public class MonitoringFragment extends Screen<PlacementsRes> {
    private boolean attention;

    @Override protected String name() { return "monitoring"; }
    @Override protected String title() { return getString(R.string.monitoring); }
    @Override protected PlacementsRes load(IisApi api) throws Exception { return Net.exec(api.progress(attention ? 1 : null)); }

    @Override
    protected void setup() {
        header.setVisibility(View.VISIBLE);
        Ui.space(header, 12);
        Ui.chips(header, Arrays.asList(new String[]{"all", getString(R.string.all)}, new String[]{"attention", getString(R.string.needs_attention)}),
                attention ? "attention" : "all", "mfilter_", k -> { attention = "attention".equals(k); reload(false); });
    }

    @Override
    protected void render(PlacementsRes res) {
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_running_internships));
        for (Placement p : res.items) {
            Cards.placement(content, p, x -> push(PlacementFragment.of(p.id)));
            if (p.progress != null) Cards.progress(content, p.progress);
        }
    }
}
