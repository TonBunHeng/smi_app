package com.smartintern.student.ui;

import com.smartintern.student.R;
import com.smartintern.student.data.AppException;
import com.smartintern.student.data.Models.RegisterReq;
import com.smartintern.student.data.Net;

/** A student asks for an account; an administrator approves it on the web. */
public class RegisterFragment extends Screen<Void> {
    private String name = "", email = "", studentId = "", pass = "", pass2 = "", done;
    private AppException error;
    private boolean sending;

    @Override protected String name() { return "register"; }
    @Override protected String title() { return getString(R.string.register); }
    @Override protected boolean loads() { return false; }

    @Override
    protected void setup() {
        action(R.drawable.ic_language, getString(R.string.other_language), () -> Locales.toggle(requireActivity()));
    }

    @Override
    protected void render(Void d) {
        if (done != null) {
            var c = Ui.card(content);
            Ui.text(c, done, R.style.Text_Body, R.color.green).setTag("register_done");
            Ui.space(c, 12);
            Ui.primary(c, getString(R.string.back_to_sign_in), null, x -> back());
            return;
        }
        var c = Ui.card(content);
        Ui.field(c, getString(R.string.full_name), "reg_name", name, 1, 0, field("name"), s -> name = s);
        Ui.field(c, getString(R.string.email), "reg_email", email, 1, Ui.EMAIL, field("email"), s -> email = s.trim());
        Ui.field(c, getString(R.string.student_id_optional), "reg_sid", studentId, 1, 0, field("student_id"), s -> studentId = s.trim());
        Ui.field(c, getString(R.string.password), "reg_pass", pass, 1, Ui.PASSWORD, field("password"), s -> pass = s);
        Ui.field(c, getString(R.string.confirm_password), "reg_pass2", pass2, 1, Ui.PASSWORD, null, s -> pass2 = s);
        if (error != null && error.fieldErrors.isEmpty()) Ui.text(c, error.getMessage(), R.style.Text_Body, R.color.red);
        Ui.space(c, 12);
        Ui.primary(c, getString(sending ? R.string.sending : R.string.register), "register_send", x -> send()).setEnabled(!sending);
    }

    private String field(String key) { return error == null ? null : error.field(key); }

    private void send() {
        sending = true;
        error = null;
        redraw();
        RegisterReq req = new RegisterReq(name, email, studentId.isEmpty() ? null : studentId, pass, pass2);
        Tasks.run(() -> Net.exec(com.smartintern.student.IisApp.api().register(req)), r -> {
            sending = false;
            if (!isAdded()) return;
            done = r != null && !Ui.blank(r.message) ? r.message : getString(R.string.registered_wait);
            if (getView() != null) redraw();
        }, e -> {
            sending = false;
            error = e;
            if (getView() != null) redraw();
        });
    }
}
