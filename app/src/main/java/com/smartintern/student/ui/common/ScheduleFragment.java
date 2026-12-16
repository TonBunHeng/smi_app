package com.smartintern.student.ui.common;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Meeting;
import com.smartintern.student.data.Models.ProgramEnd;
import com.smartintern.student.data.Models.ScheduleRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.supervisor.MeetingEditorFragment;

/** Meetings and deadlines ahead, and when each internship ends. Supervisors add and cancel events. */
public class ScheduleFragment extends Screen<ScheduleRes> {
    @Override protected String name() { return "schedule"; }
    @Override protected String title() { return getString(R.string.schedule); }
    @Override protected ScheduleRes load(IisApi api) throws Exception { return Net.exec(api.schedule(null, null)); }

    @Override
    protected void setup() {
        if (supervisor()) showFab(R.drawable.ic_add, getString(R.string.new_item), "add_meeting", () -> push(new MeetingEditorFragment()));
    }

    @Override
    protected void render(ScheduleRes res) {
        boolean sup = supervisor();
        Ui.text(content, Fmt.date(res.from) + " – " + Fmt.date(res.to), R.style.Text_Small);
        Ui.space(content, 10);
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_meetings_period));
        for (Meeting m : res.items) {
            boolean deadline = "deadline".equals(m.kind);
            var c = Ui.card(content, "meeting_" + m.id, null);
            var row = Ui.row(c);
            Ui.icon(row, deadline ? R.drawable.ic_alarm : R.drawable.ic_groups, deadline ? R.color.orange : R.color.blue, 24);
            var col = Ui.column(row);
            Ui.text(col, m.title, R.style.Text_Subtitle);
            Ui.text(col, Fmt.dateTime(m.starts_at) + (m.ends_at != null ? " – " + Fmt.time(m.ends_at) : ""), R.style.Text_Small);
            if (m.student != null) Ui.text(col, m.student.name, R.style.Text_Small);
            if (m.topic != null) Ui.text(col, m.topic, R.style.Text_Body).setTextSize(13);
            if (sup) {
                var cancel = Ui.textButton(row, "", R.drawable.ic_delete, R.color.red, "cancel_" + m.id, x ->
                        Ui.confirm(requireContext(), getString(R.string.cancel_event), getString(R.string.cancel_event_question, m.title), getString(R.string.cancel_event),
                                () -> act(getString(R.string.cancelled_done), api -> Net.exec(api.cancelMeeting(m.id)))));
                cancel.setContentDescription(getString(R.string.cancel_event));
            }
        }
        if (!res.program_ends.isEmpty()) {
            Ui.section(content, getString(R.string.internship_end_dates));
            for (ProgramEnd e : res.program_ends) {
                var c = Ui.card(content);
                Ui.text(c, e.program, R.style.Text_Body);
                Ui.text(c, Fmt.date(e.date), R.style.Text_Small, R.color.orange);
            }
        }
    }
}
