package com.smartintern.student.ui.common;

import com.smartintern.student.IisApp;
import com.smartintern.student.R;
import com.smartintern.student.data.Models.UserDto;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Locales;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Tasks;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.student.ApplicationsFragment;
import com.smartintern.student.ui.student.ProgramsFragment;
import com.smartintern.student.ui.supervisor.MonitoringFragment;
import com.smartintern.student.ui.supervisor.SummaryFragment;

/** The "More" tab: the account, every other area of the app, the language and sign-out. */
public class MoreFragment extends Screen<Void> {
    private int unread;

    @Override protected String name() { return "more"; }
    @Override protected String title() { return getString(R.string.tab_more); }
    @Override protected boolean loads() { return false; }

    @Override
    protected void setup() {
        // The unread count only adds a badge; the menu works without it.
        Tasks.run(() -> Net.exec(IisApp.api().notifications()), n -> {
            unread = n.unread;
            if (getView() != null) redraw();
        }, e -> {});
    }

    @Override
    protected void render(Void d) {
        UserDto u = user();
        if (u == null) return;
        boolean sup = u.isSupervisor();
        var card = Ui.card(content, "m_profile", x -> push(new ProfileFragment()));
        var row = Ui.row(card);
        Ui.avatarStart(row, u.name, 52);
        var col = Ui.column(row);
        Ui.text(col, u.name, R.style.Text_Title);
        Ui.text(col, Ui.roleText(requireContext(), u.role) + " · " + u.email, R.style.Text_Small);

        Ui.menu(content, getString(R.string.notifications), R.drawable.ic_notifications, "m_notifications", unread, null, x -> push(new NotificationsFragment()));
        Ui.menu(content, getString(R.string.announcements), R.drawable.ic_campaign, "m_announcements", x -> push(new AnnouncementsFragment()));
        if (sup) {
            Ui.menu(content, getString(R.string.monitoring), R.drawable.ic_monitor_heart, "m_monitoring", x -> push(new MonitoringFragment()));
            Ui.menu(content, getString(R.string.summary_report), R.drawable.ic_assessment, "m_summary", x -> push(new SummaryFragment()));
        } else {
            Ui.menu(content, getString(R.string.programs), R.drawable.ic_search, "m_programs", x -> push(new ProgramsFragment()));
            Ui.menu(content, getString(R.string.applications), R.drawable.ic_assignment, "m_applications", x -> push(new ApplicationsFragment()));
        }
        Ui.menu(content, getString(R.string.attendance), R.drawable.ic_event_available, "m_attendance", x -> push(AttendanceFragment.of(0)));
        Ui.menu(content, getString(R.string.schedule), R.drawable.ic_calendar_month, "m_schedule", x -> push(new ScheduleFragment()));
        Ui.menu(content, getString(R.string.documents), R.drawable.ic_folder, "m_documents", x -> push(DocumentsFragment.of(0)));
        Ui.menu(content, getString(R.string.evaluations), R.drawable.ic_grade, "m_evaluations", x -> push(EvaluationsFragment.of(0)));
        Ui.menu(content, getString(R.string.certificates), R.drawable.ic_workspace_premium, "m_certificates", x -> push(new CertificatesFragment()));
        Ui.menu(content, getString(R.string.language), R.drawable.ic_language, "m_language", 0, getString(R.string.language_switch_hint),
                x -> Locales.toggle(requireActivity()));
        Ui.menu(content, getString(R.string.change_password), R.drawable.ic_lock, "m_password", x -> push(new PasswordFragment()));
        Ui.menu(content, getString(R.string.sign_out), R.drawable.ic_logout, "m_logout", x ->
                Ui.confirm(requireContext(), getString(R.string.sign_out), getString(R.string.sign_out_question), getString(R.string.sign_out), this::signOut));
    }

    private void signOut() {
        String failed = getString(R.string.signed_out_server_silent);
        // Revoke the token on the server; if that fails, say so, then forget it on this device anyway.
        Tasks.run(() -> Net.exec(IisApp.api().logout()), r -> IisApp.session().signOut(false), e -> {
            Ui.toast(failed + e.getMessage());
            IisApp.session().signOut(false);
        });
    }
}
