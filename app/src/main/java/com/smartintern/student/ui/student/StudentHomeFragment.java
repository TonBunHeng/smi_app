package com.smartintern.student.ui.student;

import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.badge.BadgeUtils;
import com.google.android.material.badge.ExperimentalBadgeUtils;
import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.LegacyMeeting;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.StudentDashboard;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.common.AttendanceFragment;
import com.smartintern.student.ui.common.DocumentsFragment;
import com.smartintern.student.ui.common.NotificationsFragment;
import com.smartintern.student.ui.common.PlacementFragment;
import com.smartintern.student.ui.common.ScheduleFragment;

import java.util.List;

/** The student's home tab: counts, the current internship, quick actions and the next meeting. */
public class StudentHomeFragment extends Screen<StudentHomeFragment.Data> {
    public static class Data {
        final StudentDashboard dash;
        final List<Placement> placements;
        final int unread;
        Data(StudentDashboard dash, List<Placement> placements, int unread) { this.dash = dash; this.placements = placements; this.unread = unread; }
    }

    private MenuItem bell;
    private BadgeDrawable badge;

    @Override protected String name() { return "s_home"; }
    @Override protected String title() { return getString(R.string.hello_name, user() != null ? user().name : ""); }

    @Override
    protected Data load(IisApi api) throws Exception {
        return new Data(Net.exec(api.studentDashboard()), Net.exec(api.placements(null, null)).items, Net.exec(api.notifications()).unread);
    }

    @Override
    protected void setup() {
        bell = action(R.drawable.ic_notifications, getString(R.string.notifications), () -> push(new NotificationsFragment()));
        badge = null;
    }

    @Override
    @ExperimentalBadgeUtils
    protected void render(Data d) {
        // The bell's badge: unread notifications.
        if (badge == null) {
            badge = BadgeDrawable.create(requireContext());
            BadgeUtils.attachBadgeDrawable(badge, toolbar, bell.getItemId());
        }
        badge.setNumber(d.unread);
        badge.setVisible(d.unread > 0);

        Placement current = null;
        for (Placement p : d.placements) if (p.active) { current = p; break; }
        Placement cur = current;

        var tiles = Ui.tiles(content);
        Ui.tile(tiles, d.dash.stats.applications, getString(R.string.applications), R.color.blue, x -> push(new ApplicationsFragment()));
        Ui.tile(tiles, d.dash.stats.approved, getString(R.string.accepted), R.color.green, x -> push(new ApplicationsFragment()));
        Ui.tile(tiles, d.dash.stats.activities, getString(R.string.activities), R.color.teal, x -> main().selectTab(R.id.tab_s_reports));

        Ui.section(content, getString(R.string.current_internship));
        if (cur == null) {
            var c = Ui.card(content);
            Ui.text(c, getString(R.string.no_running_internship_you), R.style.Text_Muted);
            Ui.space(c, 8);
            Ui.primary(c, getString(R.string.browse_programs), R.drawable.ic_search, R.color.blue, "browse_programs", x -> push(new ProgramsFragment()));
        } else {
            var c = Ui.card(content, "current_placement", x -> push(PlacementFragment.of(cur.id)));
            var row = Ui.row(c);
            var col = Ui.column(row);
            Ui.text(col, Ui.or(cur.program.title, ""), R.style.Text_Title);
            Ui.text(col, Ui.or(cur.company.name, ""), R.style.Text_Muted);
            Ui.text(col, getString(R.string.supervisor_is, cur.supervisor != null ? cur.supervisor.name : getString(R.string.not_assigned_yet)), R.style.Text_Small);
            Ui.status(row, cur.status, cur.status_label);

            var actions = Ui.tiles(content);
            quick(actions, getString(R.string.attendance), R.drawable.ic_event_available, "qa_attendance", x -> push(AttendanceFragment.of(cur.id)));
            quick(actions, getString(R.string.report_short), R.drawable.ic_edit_note, "qa_report", x -> push(ReportEditorFragment.create("weekly")));
            quick(actions, getString(R.string.documents), R.drawable.ic_folder, "qa_documents", x -> push(DocumentsFragment.of(cur.id)));
            quick(actions, getString(R.string.schedule), R.drawable.ic_calendar_month, "qa_schedule", x -> push(new ScheduleFragment()));
        }

        Ui.section(content, getString(R.string.next_meeting));
        LegacyMeeting m = d.dash.next_meeting;
        var mc = Ui.card(content, "next_meeting", x -> push(new ScheduleFragment()));
        if (m == null) Ui.text(mc, getString(R.string.no_meetings), R.style.Text_Muted);
        else {
            var row = Ui.row(mc);
            var date = new LinearLayout(requireContext());
            date.setOrientation(LinearLayout.VERTICAL);
            date.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            date.setBackgroundResource(R.drawable.bg_date);
            int px = Ui.dp(requireContext(), 12), py = Ui.dp(requireContext(), 6);
            date.setPadding(px, py, px, py);
            date.setMinimumWidth(Ui.dp(requireContext(), 52));
            row.addView(date);
            Ui.text(date, m.day, R.style.Text_Heading, R.color.blue).setTextSize(20);
            Ui.text(date, Fmt.month(m.month), R.style.Text_Tiny, R.color.blue);
            var col = Ui.marginStart(Ui.column(row), 12);
            Ui.text(col, m.title, R.style.Text_Subtitle);
            Ui.text(col, m.time, R.style.Text_Small);
            if (m.topic != null) Ui.text(col, m.topic, R.style.Text_Small);
        }
    }

    private void quick(LinearLayout row, String text, @DrawableRes int icon, String tag, View.OnClickListener onClick) {
        View v = Ui.inflate(row, R.layout.item_quick_action);
        ((ImageView) v.findViewById(R.id.qa_icon)).setImageResource(icon);
        ((TextView) v.findViewById(R.id.qa_text)).setText(text);
        v.setTag(tag);
        v.setOnClickListener(onClick);
    }
}
