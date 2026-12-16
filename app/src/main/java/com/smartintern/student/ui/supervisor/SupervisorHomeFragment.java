package com.smartintern.student.ui.supervisor;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Announcement;
import com.smartintern.student.data.Models.Meeting;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.SupervisorDashboard;
import com.smartintern.student.data.Models.SupervisorStats;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Cards;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.common.AnnouncementsFragment;
import com.smartintern.student.ui.common.AttendanceFragment;
import com.smartintern.student.ui.common.DocumentsFragment;
import com.smartintern.student.ui.common.NotificationsFragment;
import com.smartintern.student.ui.common.PlacementFragment;
import com.smartintern.student.ui.common.ScheduleFragment;

/** The supervisor's home tab: counts, students who need attention, upcoming events and announcements. */
public class SupervisorHomeFragment extends Screen<SupervisorDashboard> {
    @Override protected String name() { return "v_home"; }
    @Override protected String title() { return getString(R.string.hello_name, user() != null ? user().name : ""); }
    @Override protected SupervisorDashboard load(IisApi api) throws Exception { return Net.exec(api.supervisorDashboard()); }

    @Override
    protected void setup() {
        action(R.drawable.ic_notifications, getString(R.string.notifications), () -> push(new NotificationsFragment()));
    }

    @Override
    protected void render(SupervisorDashboard d) {
        SupervisorStats s = d.stats;
        var row1 = Ui.tiles(content);
        Ui.tile(row1, String.valueOf(s.students), getString(R.string.students), R.color.blue, "stat_students", x -> main().selectTab(R.id.tab_v_students));
        Ui.tile(row1, s.present_today, getString(R.string.present_today), R.color.green, x -> push(AttendanceFragment.of(0)));
        Ui.tile(row1, String.valueOf(s.reports_to_review), getString(R.string.reports_to_review), R.color.orange, "stat_reports", x -> main().selectTab(R.id.tab_v_reviews));
        var row2 = Ui.tiles(content);
        Ui.tile(row2, s.documents_to_review, getString(R.string.documents_to_review), R.color.teal, x -> push(DocumentsFragment.of(0)));
        Ui.tile(row2, s.needing_attention, getString(R.string.need_attention), R.color.red, x -> push(new MonitoringFragment()));
        Ui.tile(row2, s.evaluations_due, getString(R.string.to_evaluate), R.color.blue, x -> push(new MonitoringFragment()));

        Ui.section(content, getString(R.string.needs_attention));
        if (d.attention.isEmpty()) Ui.text(Ui.card(content), getString(R.string.no_students_need_attention), R.style.Text_Muted);
        for (Placement p : d.attention) Cards.placement(content, p, x -> push(PlacementFragment.of(p.id)));

        Ui.section(content, getString(R.string.upcoming));
        if (d.upcoming.isEmpty()) Ui.text(Ui.card(content), getString(R.string.no_meetings), R.style.Text_Muted);
        for (Meeting m : d.upcoming) {
            var c = Ui.card(content, null, x -> push(new ScheduleFragment()));
            Ui.text(c, m.title, R.style.Text_Subtitle);
            Ui.text(c, Fmt.dateTime(m.starts_at) + " · " + (m.student != null ? m.student.name : ""), R.style.Text_Small);
        }
        if (!d.announcements.isEmpty()) {
            Ui.section(content, getString(R.string.announcements));
            for (Announcement a : d.announcements) {
                var c = Ui.card(content, null, x -> push(new AnnouncementsFragment()));
                Ui.text(c, a.title, R.style.Text_Subtitle);
                Ui.text(c, a.body, R.style.Text_Small).setMaxLines(2);
            }
        }
    }
}
