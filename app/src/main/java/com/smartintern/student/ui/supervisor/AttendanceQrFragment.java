package com.smartintern.student.ui.supervisor;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.AttendanceCode;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Tasks;
import com.smartintern.student.ui.Ui;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Locale;

/** The attendance QR code for a student to scan. It expires after five minutes and is then replaced. */
public class AttendanceQrFragment extends Screen<AttendanceCode> {
    public static AttendanceQrFragment of(int placement) {
        Bundle b = new Bundle();
        b.putInt("placement", placement);
        return with(new AttendanceQrFragment(), b);
    }

    private TextView countdown;
    private boolean renewing;
    private final Runnable tick = new Runnable() {
        @Override public void run() { update(); Tasks.later(this, 1000); }
    };

    @Override protected String name() { return "qr"; }
    @Override protected String title() { return getString(R.string.attendance_qr); }
    @Override protected AttendanceCode load(IisApi api) throws Exception { return Net.exec(api.attendanceCode(intArg("placement"))); }

    @Override public void onResume() { super.onResume(); Tasks.later(tick, 1000); }
    @Override public void onPause() { Tasks.cancel(tick); super.onPause(); }

    @Override
    protected void render(AttendanceCode c) {
        renewing = false;
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        boolean in = "in".equals(c.action);
        Ui.text(content, in ? "Check-in" : "Check-out", R.style.Text_Heading, in ? R.color.green : R.color.orange).setTextSize(22);
        Ui.text(content, getString(R.string.qr_explain), R.style.Text_Muted).setTextSize(14);
        ImageView image = Ui.inflate(content, R.layout.item_qr);
        try {
            Bitmap bitmap = new BarcodeEncoder().encodeBitmap(c.url, BarcodeFormat.QR_CODE, 720, 720);
            image.setImageBitmap(bitmap);
        } catch (Exception e) {
            Ui.toast(e.getMessage());
        }
        countdown = Ui.text(content, "", R.style.Text_Body);
        countdown.setTag("qr_countdown");
        Ui.space(content, 12);
        Ui.outlined(content, getString(R.string.new_code), R.drawable.ic_refresh, "new_code", x -> reload(false));
        update();
    }

    private void update() {
        if (countdown == null || data == null || getView() == null) return;
        OffsetDateTime expires = Fmt.instant(data.expires_at);
        long left = expires == null ? 0 : Duration.between(OffsetDateTime.now(), expires).getSeconds();
        if (left > 0) countdown.setText(getString(R.string.expires_in, String.format(Locale.US, "%d:%02d", left / 60, left % 60)));
        else {
            countdown.setText(R.string.making_new_code);
            if (!renewing) { renewing = true; reload(true); }
        }
    }
}
