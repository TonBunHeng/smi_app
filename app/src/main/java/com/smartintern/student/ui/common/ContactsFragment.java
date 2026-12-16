package com.smartintern.student.ui.common;

import com.smartintern.student.R;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Contact;
import com.smartintern.student.data.Models.ContactsRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

/** The "Messages" tab: the people this account can write to. */
public class ContactsFragment extends Screen<ContactsRes> {
    @Override protected String name() { return "contacts"; }
    @Override protected String title() { return getString(R.string.messages); }
    @Override protected ContactsRes load(IisApi api) throws Exception { return Net.exec(api.contacts()); }

    @Override
    protected void render(ContactsRes res) {
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_contacts));
        for (Contact c : res.items) {
            var card = Ui.card(content, "contact_" + c.id, x -> push(ChatFragment.of(c.id, c.name)));
            var row = Ui.row(card);
            Ui.avatarStart(row, c.name, 44);
            var col = Ui.column(row);
            Ui.text(col, c.name, R.style.Text_Subtitle);
            Ui.text(col, Ui.roleText(requireContext(), c.role), R.style.Text_Small);
            if (c.unread > 0) Ui.pill(row, String.valueOf(c.unread), R.color.orange, R.color.white);
        }
    }
}
