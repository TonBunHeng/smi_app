package com.smartintern.student.ui.common;

import android.net.Uri;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Cv;
import com.smartintern.student.data.Models.Profile;
import com.smartintern.student.data.Models.ProfileUpdate;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Files;
import com.smartintern.student.ui.Pickers;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

import java.time.LocalDate;

/** The signed-in person's profile. Phone, location and birth date can be changed here; the rest only by an administrator. */
public class ProfileFragment extends Screen<Profile> {
    private final ActivityResultLauncher<String[]> pickCv = registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::upload);

    @Override protected String name() { return "profile"; }
    @Override protected String title() { return getString(R.string.profile); }
    @Override protected Profile load(IisApi api) throws Exception { return Net.exec(api.profile()); }

    @Override
    protected void setup() {
        action(R.drawable.ic_edit, getString(R.string.edit), () -> { if (data != null) edit(data); });
    }

    @Override
    protected void render(Profile p) {
        boolean sup = supervisor();
        var top = Ui.card(content);
        var row = Ui.row(top);
        Ui.avatarStart(row, p.name, 60);
        var col = Ui.column(row);
        Ui.text(col, p.name, R.style.Text_Heading);
        Ui.text(col, Ui.roleText(requireContext(), p.role), R.style.Text_Body, R.color.blue);
        if (!p.email_verified) Ui.text(col, getString(R.string.email_not_verified), R.style.Text_Tiny, R.color.orange);

        var info = Ui.card(content);
        Ui.info(info, getString(R.string.email), p.email, R.drawable.ic_email);
        Ui.info(info, getString(R.string.phone), p.phone, R.drawable.ic_phone);
        if (!sup) {
            Ui.info(info, getString(R.string.student_id), p.student_id, R.drawable.ic_badge);
            Ui.info(info, getString(R.string.location), p.location, R.drawable.ic_place);
            Ui.info(info, getString(R.string.birth_date), p.birth_date_label != null ? p.birth_date_label : Fmt.date(p.birth_date), R.drawable.ic_cake);
            Ui.info(info, getString(R.string.major), p.major, R.drawable.ic_school);
            Ui.info(info, getString(R.string.cohort), p.cohort, R.drawable.ic_groups);
        }
        Ui.info(info, getString(R.string.department), p.department, R.drawable.ic_apartment);

        if (sup) return;
        var cvCard = Ui.card(content);
        Ui.section(cvCard, "CV");
        Cv cv = p.cv;
        if (cv == null) Ui.text(cvCard, getString(R.string.no_cv), R.style.Text_Muted);
        else {
            Ui.text(cvCard, cv.name, R.style.Text_Subtitle).setTag("cv_name");
            Ui.text(cvCard, cv.size + " · " + cv.uploaded, R.style.Text_Small);
        }
        Ui.space(cvCard, 8);
        var buttons = Ui.row(cvCard);
        Ui.outlined(buttons, getString(cv == null ? R.string.upload : R.string.replace), R.drawable.ic_upload, "upload_cv", x -> pickCv.launch(Files.DOCUMENTS));
        if (cv != null) {
            MaterialButton del = Ui.outlined(buttons, getString(R.string.delete), 0, "delete_cv", x ->
                    Ui.confirm(requireContext(), getString(R.string.delete_cv), getString(R.string.delete_cv_question), getString(R.string.delete),
                            () -> act(null, api -> Net.exec(api.deleteCv()))));
            del.setTextColor(Ui.color(requireContext(), R.color.red));
            Ui.marginStart(del, 8);
        }
        Ui.text(cvCard, getString(R.string.cv_types), R.style.Text_Tiny);
    }

    private void upload(Uri uri) {
        if (uri == null) return;
        var ctx = requireContext().getApplicationContext();
        act(getString(R.string.cv_uploaded), api -> Net.exec(api.uploadCv(Files.part(ctx, uri, "file"))));
    }

    private LocalDate birth;

    private void edit(Profile p) {
        boolean sup = supervisor();
        String[] phone = {Ui.or(p.phone, "")}, location = {Ui.or(p.location, "")};
        birth = Fmt.day(p.birth_date);
        View[] root = new View[1];
        var body = Ui.dialogBody(requireContext(), root);
        Ui.field(body, getString(R.string.phone), "edit_phone", phone[0], 1, Ui.PHONE, null, s -> phone[0] = s);
        if (!sup) {
            Ui.field(body, getString(R.string.location), "edit_location", location[0], s -> location[0] = s);
            MaterialButton pick = Ui.outlined(body, getString(R.string.birth_date_is, Fmt.date(birth)), 0, "edit_birth", null);
            pick.setOnClickListener(x -> Pickers.date(requireContext(), birth != null ? birth : Fmt.today().minusYears(20), d -> {
                birth = d;
                pick.setText(getString(R.string.birth_date_is, Fmt.date(d)));
            }));
        }
        Ui.text(body, getString(R.string.admin_only_fields), R.style.Text_Tiny);
        new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.edit_profile).setView(root[0])
                .setPositiveButton(R.string.save, (d, w) -> {
                    ProfileUpdate req = sup ? new ProfileUpdate(phone[0], null, null)
                            : new ProfileUpdate(phone[0], location[0], birth != null ? birth.toString() : null);
                    act(getString(R.string.saved), api -> Net.exec(api.updateProfile(req)));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
