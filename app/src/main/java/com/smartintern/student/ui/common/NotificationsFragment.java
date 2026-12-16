package com.smartintern.student.ui.common;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.AppNotification;
import com.smartintern.student.data.Models.NotificationsRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

/** The account's notifications. Tapping an unread one marks it read. */
public class NotificationsFragment extends Screen<NotificationsRes> {
    @Override protected String name() { return "notifications"; }
    @Override protected String title() { return getString(R.string.notifications); }
    @Override protected NotificationsRes load(IisApi api) throws Exception { return Net.exec(api.notifications()); }

    @Override
    protected void setup() {
        action(R.drawable.ic_done_all, getString(R.string.mark_all_read), () -> act(getString(R.string.all_marked_read), api -> Net.exec(api.readAllNotifications())));
    }

    @Override
    protected void render(NotificationsRes res) {
        Ui.text(content, getString(R.string.unread_count, res.unread), R.style.Text_Small);
        Ui.space(content, 10);
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_notifications));
        for (AppNotification n : res.items) {
            var c = Ui.card(content, "notification_" + n.id, n.read ? null : x -> act(null, api -> Net.exec(api.readNotification(n.id))));
            var row = Ui.row(c);
            if (!n.read) Ui.dot(row, R.color.orange);
            var title = Ui.text(row, n.title, n.read ? R.style.Text_Body : R.style.Text_Title);
            Ui.weight(title, 1f);
            if (n.body != null) Ui.text(c, n.body, R.style.Text_Muted);
            Ui.text(c, n.ago + " · " + Fmt.dateTime(n.created_at), R.style.Text_Tiny);
        }
    }
}
