package com.smartintern.student.ui.common;

import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;

import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import com.smartintern.student.BuildConfig;
import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Attendance;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.ScanReq;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Ui;

/** The student scans the supervisor's QR code; the server checks its signature and expiry. */
public class ScanFragment extends Screen<Placement> {
    public static ScanFragment of(int placement) {
        Bundle b = new Bundle();
        b.putInt("placement", placement);
        return with(new ScanFragment(), b);
    }

    private final ActivityResultLauncher<ScanOptions> scanner = registerForActivityResult(new ScanContract(), r -> {
        if (r.getContents() != null) send(r.getContents());
    });
    private Attendance result;
    private String manual = "";

    @Override protected String name() { return "scan"; }
    @Override protected String title() { return getString(R.string.scan_attendance_qr); }
    @Override protected Placement load(IisApi api) throws Exception { return Net.exec(api.placement(intArg("placement"))); }

    @Override
    protected void render(Placement p) {
        var c = Ui.card(content);
        Ui.text(c, Ui.or(p.program.title, ""), R.style.Text_Title);
        Ui.text(c, getString(R.string.scan_explain), R.style.Text_Muted);
        Ui.primary(content, getString(R.string.open_camera), R.drawable.ic_qr_code_scanner, R.color.blue, "open_camera", x ->
                scanner.launch(new ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                        .setPrompt(getString(R.string.scan_attendance_prompt)).setBeepEnabled(false).setOrientationLocked(false))).setEnabled(!isBusy());
        Ui.space(content, 12);
        if (result != null) {
            var r = Ui.card(content, "scan_result", null);
            Ui.text(r, result.checked_out == null ? getString(R.string.checked_in_at, Fmt.time(result.checked_in))
                    : getString(R.string.checked_out_at, Fmt.time(result.checked_out)), R.style.Text_Title, R.color.green);
            Ui.text(r, getString(R.string.method_is, Ui.or(result.method, "")), R.style.Text_Small);
        }
        if (BuildConfig.DEBUG) {
            // Emulators have no real camera: paste the code's link instead. Debug builds only.
            Ui.field(content, "QR link (debug)", "manual_qr", manual, s -> manual = s.trim());
            Ui.outlined(content, getString(R.string.send), 0, "manual_scan", x -> { if (!manual.isEmpty()) send(manual); });
        }
    }

    private void send(String url) {
        act(null, false, api -> Net.exec(api.scan(new ScanReq(url))), a -> { result = a; redraw(); });
    }
}
