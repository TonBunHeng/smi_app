package com.smartintern.student.ui.common;

import com.smartintern.student.IisApp;
import com.smartintern.student.R;
import com.smartintern.student.data.AppException;
import com.smartintern.student.data.Models.PasswordReq;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Tasks;
import com.smartintern.student.ui.Ui;

/** Changing the password. The server signs out the account's other devices. */
public class PasswordFragment extends Screen<Void> {
    private String current = "", next = "", confirm = "";
    private AppException error;
    private boolean sending;

    @Override protected String name() { return "password"; }
    @Override protected String title() { return getString(R.string.change_password); }
    @Override protected boolean loads() { return false; }

    @Override
    protected void render(Void d) {
        var c = Ui.card(content);
        Ui.field(c, getString(R.string.current_password), "pw_current", current, 1, Ui.PASSWORD, error == null ? null : error.field("current_password"), s -> { current = s; });
        Ui.field(c, getString(R.string.new_password), "pw_new", next, 1, Ui.PASSWORD, error == null ? null : error.field("password"), s -> { next = s; });
        Ui.field(c, getString(R.string.confirm_new_password), "pw_confirm", confirm, 1, Ui.PASSWORD, null, s -> { confirm = s; });
        if (error != null && error.fieldErrors.isEmpty()) Ui.text(c, error.getMessage(), R.style.Text_Body, R.color.red);
        Ui.space(c, 12);
        Ui.primary(c, getString(R.string.save), "pw_save", x -> save()).setEnabled(!sending);
        Ui.text(c, getString(R.string.other_devices_signed_out), R.style.Text_Tiny);
    }

    private void save() {
        if (current.isEmpty() || next.isEmpty()) return;
        sending = true;
        error = null;
        redraw();
        PasswordReq req = new PasswordReq(current, next, confirm);
        Tasks.run(() -> Net.exec(IisApp.api().changePassword(req)), r -> {
            sending = false;
            if (!isAdded()) return;
            Ui.toast(r != null && !Ui.blank(r.message) ? r.message : getString(R.string.password_changed));
            back();
        }, e -> {
            sending = false;
            error = e;
            if (getView() != null) redraw();
        });
    }
}
