package com.smartintern.student.ui.common;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Person;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Cards;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;
import com.smartintern.student.ui.supervisor.AttendanceQrFragment;
import com.smartintern.student.ui.supervisor.EvaluateFragment;
import com.smartintern.student.ui.supervisor.ReviewQueueFragment;

import java.util.ArrayList;
import java.util.List;

/** One placement: the internship, company, the other person's contact, progress and links to its records. */
public class PlacementFragment extends Screen<Placement> {
    public static PlacementFragment of(int id) {
        Bundle b = new Bundle();
        b.putInt("id", id);
        return with(new PlacementFragment(), b);
    }

    private int id() { return intArg("id"); }

    @Override protected String name() { return "placement"; }
    @Override protected String title() { return getString(supervisor() ? R.string.student_info : R.string.placement); }
    @Override protected Placement load(IisApi api) throws Exception { return Net.exec(api.placement(id())); }

    @Override
    protected void render(Placement p) {
        boolean sup = supervisor();
        var c = Ui.card(content);
        var row = Ui.row(c);
        var col = Ui.column(row);
        Ui.text(col, Ui.or(p.program.title, ""), R.style.Text_Title).setTextSize(17);
        Ui.text(col, Ui.or(p.company.name, ""), R.style.Text_Muted);
        Ui.status(row, p.status, p.status_label);
        Ui.space(c, 8);
        Ui.info(c, getString(R.string.dates), Fmt.date(p.program.start_date) + " – " + Fmt.date(p.program.end_date), R.drawable.ic_date_range);
        Ui.info(c, getString(R.string.department), p.program.department, R.drawable.ic_apartment);
        Ui.info(c, getString(R.string.applied), Fmt.date(p.applied_on), R.drawable.ic_send);
        Ui.info(c, getString(R.string.started), Fmt.dateTime(p.started_at), R.drawable.ic_play_arrow);
        if (p.completed_at != null) Ui.info(c, getString(R.string.completed), Fmt.dateTime(p.completed_at), R.drawable.ic_flag);
        if (p.cancelled_reason != null) Ui.info(c, getString(R.string.cancel_reason), p.cancelled_reason, R.drawable.ic_info);
        if (p.checked_in_now) Ui.text(c, getString(R.string.at_work_now), R.style.Text_Small, R.color.green);

        Person other = sup ? p.student : p.supervisor;
        var contact = Ui.card(content, "contact_card", null);
        Ui.section(contact, getString(sup ? R.string.student : R.string.supervisor));
        if (other == null) Ui.text(contact, getString(R.string.no_supervisor_yet), R.style.Text_Muted);
        else {
            var r = Ui.row(contact);
            Ui.avatarStart(r, other.name, 44);
            var oc = Ui.column(r);
            Ui.text(oc, other.name, R.style.Text_Subtitle).setTag("other_name");
            List<String> parts = new ArrayList<>();
            for (String s : new String[]{other.student_id, other.major, other.cohort}) if (s != null) parts.add(s);
            Ui.text(oc, android.text.TextUtils.join(" · ", parts), R.style.Text_Small);
            var msg = new android.widget.ImageButton(requireContext());
            msg.setImageResource(R.drawable.ic_chat);
            msg.setImageTintList(android.content.res.ColorStateList.valueOf(Ui.color(requireContext(), R.color.blue)));
            msg.setBackgroundResource(android.R.color.transparent);
            msg.setContentDescription(getString(R.string.message));
            msg.setTag("message_other");
            msg.setOnClickListener(x -> push(ChatFragment.of(other.id, other.name)));
            r.addView(msg, Ui.dp(requireContext(), 48), Ui.dp(requireContext(), 48));
            if (other.email != null) Ui.textButton(contact, other.email, R.drawable.ic_email, 0, null,
                    x -> startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + other.email))));
            if (other.phone != null) Ui.textButton(contact, other.phone, R.drawable.ic_phone, 0, null,
                    x -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + other.phone))));
        }

        var co = Ui.card(content);
        Ui.section(co, getString(R.string.company));
        Ui.info(co, getString(R.string.name), p.company.name, R.drawable.ic_business);
        Ui.info(co, getString(R.string.industry), p.company.industry, R.drawable.ic_category);
        Ui.info(co, getString(R.string.address), p.company.address, R.drawable.ic_place);
        Ui.info(co, getString(R.string.contact_person), p.company.contact_name, R.drawable.ic_person);
        Ui.info(co, getString(R.string.phone), p.company.phone, R.drawable.ic_phone);
        Ui.info(co, getString(R.string.email), p.company.email, R.drawable.ic_email);

        if (p.progress != null) Cards.progress(content, p.progress);

        var res = Ui.card(content);
        Ui.section(res, getString(R.string.results));
        Ui.info(res, getString(R.string.evaluation), p.evaluation != null ? Fmt.one(p.evaluation.grade) + " / 100" : getString(R.string.not_yet), R.drawable.ic_grade);
        Ui.info(res, getString(R.string.certificate), p.certificate != null
                ? p.certificate.serial + (p.certificate.valid ? "" : " " + getString(R.string.revoked_paren)) : getString(R.string.not_yet), R.drawable.ic_workspace_premium);

        Ui.section(content, getString(R.string.records));
        Ui.menu(content, getString(R.string.attendance), R.drawable.ic_event_available, "p_attendance", x -> push(AttendanceFragment.of(p.id)));
        if (sup) Ui.menu(content, getString(R.string.reports), R.drawable.ic_description, "p_reports", x -> push(ReviewQueueFragment.of(p.id)));
        Ui.menu(content, getString(R.string.documents), R.drawable.ic_folder, "p_documents", x -> push(DocumentsFragment.of(p.id)));
        Ui.menu(content, getString(R.string.evaluation), R.drawable.ic_grade, "p_evaluations", x -> push(EvaluationsFragment.of(p.id)));
        if (sup && p.active) {
            Ui.menu(content, getString(R.string.attendance_qr), R.drawable.ic_qr_code_2, "p_qr", x -> push(AttendanceQrFragment.of(p.id)));
            Ui.menu(content, getString(R.string.evaluate_student), R.drawable.ic_rate_review, "p_evaluate", 0,
                    p.evaluated ? getString(R.string.already_evaluated) : null, x -> push(EvaluateFragment.of(p.id)));
        }
    }
}
