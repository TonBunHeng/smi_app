package com.smartintern.student.ui.common;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Announcement;
import com.smartintern.student.data.Models.AnnouncementsRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

/** Announcements published by the institution. */
public class AnnouncementsFragment extends Screen<AnnouncementsRes> {
    @Override protected String name() { return "announcements"; }
    @Override protected String title() { return getString(R.string.announcements); }
    @Override protected AnnouncementsRes load(IisApi api) throws Exception { return Net.exec(api.announcements()); }

    @Override
    protected void render(AnnouncementsRes res) {
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_announcements));
        for (Announcement a : res.items) {
            var c = Ui.card(content);
            Ui.text(c, a.title, R.style.Text_Title);
            Ui.text(c, Ui.or(a.author, "") + " · " + Fmt.dateTime(a.published_at), R.style.Text_Tiny);
            Ui.space(c, 6);
            Ui.text(c, a.body, R.style.Text_Body);
        }
    }
}
