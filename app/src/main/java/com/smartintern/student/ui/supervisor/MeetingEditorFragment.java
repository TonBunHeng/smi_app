package com.smartintern.student.ui.supervisor;

import android.widget.RadioGroup;

import com.google.android.material.button.MaterialButton;
import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.MeetingReq;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.PlacementsRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Pickers;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

import java.time.LocalDate;
import java.util.Arrays;

/** Schedules a meeting or deadline for one assigned student; the student is notified. */
public class MeetingEditorFragment extends Screen<PlacementsRes> {
    private Integer target;
    private String kind = "meeting", title = "", topic = "";
    private LocalDate day;
    private int startH = 9, startM = 0;
    private Integer endH = 10;
    private int endM = 0;

    @Override protected String name() { return "meeting_editor"; }
    @Override protected String title() { return getString(R.string.new_event); }
    @Override protected PlacementsRes load(IisApi api) throws Exception { return Net.exec(api.placements("active", null)); }

    @Override
    protected void render(PlacementsRes res) {
        refresh.setEnabled(false);
        if (day == null) day = Fmt.today().plusDays(1);
        if (res.items.isEmpty()) { Ui.text(content, getString(R.string.no_active_students), R.style.Text_Body, R.color.orange); return; }
        if (target == null) target = res.items.get(0).id;
        var c = Ui.card(content);
        Ui.text(c, getString(R.string.student), R.style.Text_Subtitle);
        RadioGroup g = new RadioGroup(requireContext());
        c.addView(g);
        for (Placement p : res.items) Ui.radio(g, p.student != null ? p.student.name : "", target == p.id, "pick_" + p.id, () -> target = p.id);

        Ui.chips(content, Arrays.asList(new String[]{"meeting", getString(R.string.meeting)}, new String[]{"deadline", getString(R.string.deadline)}),
                kind, "kind_", k -> { kind = k; if ("deadline".equals(k)) endH = null; else if (endH == null) endH = startH + 1; redraw(); });
        ((android.view.View) content.getChildAt(content.getChildCount() - 1)).setPadding(0, 0, 0, Ui.dp(requireContext(), 8));
        Ui.field(content, getString(R.string.title), "meeting_title", title, s -> title = s);
        Ui.field(content, getString(R.string.topic), "meeting_topic", topic, s -> topic = s);
        wide(Ui.outlined(content, getString(R.string.date_is, Fmt.date(day)), 0, "pick_day",
                x -> Pickers.date(requireContext(), day, d -> { day = d; redraw(); })));
        wide(Ui.outlined(content, getString(R.string.start_is, Fmt.hm(startH, startM)), 0, "pick_start",
                x -> Pickers.time(requireContext(), startH, startM, (h, m) -> { startH = h; startM = m; redraw(); })));
        if ("meeting".equals(kind)) wide(Ui.outlined(content, getString(R.string.end_is, endH != null ? Fmt.hm(endH, endM) : "—"), 0, "pick_end",
                x -> Pickers.time(requireContext(), endH != null ? endH : 10, endM, (h, m) -> { endH = h; endM = m; redraw(); })));
        Ui.space(content, 8);
        Ui.primary(content, getString(R.string.save), "save_meeting", x -> save());
    }

    private static void wide(MaterialButton b) { b.getLayoutParams().width = android.view.ViewGroup.LayoutParams.MATCH_PARENT; }

    private void save() {
        if (target == null || Ui.blank(title)) { Ui.toast(getString(R.string.title_required)); return; }
        MeetingReq req = new MeetingReq(target, kind, title, Ui.blank(topic) ? null : topic, Fmt.localStamp(day, startH, startM),
                endH != null && "meeting".equals(kind) ? Fmt.localStamp(day, endH, endM) : null);
        act(getString(R.string.event_created), false, api -> Net.exec(api.createMeeting(req)), m -> back());
    }
}
