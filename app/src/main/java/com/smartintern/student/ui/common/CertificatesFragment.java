package com.smartintern.student.ui.common;

import android.content.Intent;
import android.net.Uri;

import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Certificate;
import com.smartintern.student.data.Models.CertificatesRes;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

import java.util.Map;

/** Certificates issued after completed internships, with a link to the public verification page. */
public class CertificatesFragment extends Screen<CertificatesRes> {
    @Override protected String name() { return "certificates"; }
    @Override protected String title() { return getString(R.string.certificates); }
    @Override protected CertificatesRes load(IisApi api) throws Exception { return Net.exec(api.certificates()); }

    @Override
    protected void render(CertificatesRes res) {
        if (res.items.isEmpty()) Ui.empty(content, getString(R.string.no_certificates));
        for (Certificate cert : res.items) {
            var c = Ui.card(content, "certificate_" + cert.id, null);
            var row = Ui.row(c);
            Ui.icon(row, R.drawable.ic_workspace_premium, cert.valid ? R.color.green : R.color.red, 36);
            var col = Ui.column(row);
            Ui.text(col, cert.serial, R.style.Text_Title);
            Ui.text(col, getString(R.string.issued_on, Fmt.date(cert.issued_at)), R.style.Text_Small);
            if (cert.valid) Ui.pill(row, getString(R.string.valid), R.color.pill_green, R.color.green);
            else Ui.pill(row, getString(R.string.revoked), R.color.pill_red, R.color.red);
            if (cert.details != null) {
                for (Map.Entry<String, Object> e : cert.details.entrySet()) {
                    Object v = e.getValue();
                    if (v == null || v instanceof Map || v instanceof java.util.List) continue;
                    String s = v.toString();
                    if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
                    Ui.info(c, e.getKey().replace('_', ' '), s);
                }
            }
            if (cert.revoked_reason != null) Ui.text(c, getString(R.string.reason_is, cert.revoked_reason), R.style.Text_Small, R.color.red);
            Ui.textButton(c, getString(R.string.open_and_verify), R.drawable.ic_open_in_browser, 0, "verify_" + cert.id,
                    x -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(cert.verify_url))));
        }
    }
}
