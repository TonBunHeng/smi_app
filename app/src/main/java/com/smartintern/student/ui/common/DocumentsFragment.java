package com.smartintern.student.ui.common;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.smartintern.student.R;
import com.smartintern.student.data.Fmt;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Models.Document;
import com.smartintern.student.data.Models.DocumentKind;
import com.smartintern.student.data.Models.DocumentReviewReq;
import com.smartintern.student.data.Models.DocumentsRes;
import com.smartintern.student.data.Models.Placement;
import com.smartintern.student.data.Models.UserDto;
import com.smartintern.student.data.Net;
import com.smartintern.student.ui.Files;
import com.smartintern.student.ui.Screen;
import com.smartintern.student.ui.Tasks;
import com.smartintern.student.ui.Ui;

import java.util.Collections;
import java.util.List;

/** Documents of one placement (or all, for placement 0): upload, open, and for supervisors verify or reject. */
public class DocumentsFragment extends Screen<DocumentsFragment.Data> {
    public static class Data {
        final DocumentsRes res;
        final List<Placement> placements;
        Data(DocumentsRes res, List<Placement> placements) { this.res = res; this.placements = placements; }
    }

    public static DocumentsFragment of(int placement) {
        Bundle b = new Bundle();
        b.putInt("placement", placement);
        return with(new DocumentsFragment(), b);
    }

    private int target;
    private String kind = "";
    private final ActivityResultLauncher<String[]> picker = registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::upload);

    private int placement() { return intArg("placement"); }

    @Override protected String name() { return "documents"; }
    @Override protected String title() { return getString(R.string.documents); }

    @Override
    protected Data load(IisApi api) throws Exception {
        int p = placement();
        return new Data(Net.exec(api.documents(p > 0 ? p : null, null)),
                p > 0 ? Collections.emptyList() : Net.exec(api.placements("active", null)).items);
    }

    @Override
    protected void setup() {
        showFab(R.drawable.ic_upload, getString(R.string.upload), "add_document", () -> { if (data != null) chooseUpload(data); });
    }

    @Override
    protected void render(Data d) {
        boolean sup = supervisor();
        UserDto me = user();
        if (d.res.items.isEmpty()) Ui.empty(content, getString(R.string.no_documents));
        for (Document doc : d.res.items) {
            var c = Ui.card(content, "doc_" + doc.id, null);
            var row = Ui.row(c);
            Ui.icon(row, R.drawable.ic_description, R.color.blue, 24);
            var col = Ui.column(row);
            Ui.text(col, doc.name, R.style.Text_Subtitle).setMaxLines(2);
            Ui.text(col, doc.kind_label + " · " + (doc.uploaded_by != null ? doc.uploaded_by.name : "") + " · " + Fmt.dateTime(doc.uploaded_at), R.style.Text_Tiny);
            Ui.status(row, doc.status, doc.status_label);
            if (doc.review_note != null) Ui.text(c, getString(R.string.note_is, doc.review_note), R.style.Text_Small, R.color.orange);
            var buttons = Ui.row(c);
            Ui.textButton(buttons, getString(R.string.open), R.drawable.ic_download, 0, "open_" + doc.id, x -> open(doc));
            if (sup && "submitted".equals(doc.status)) Ui.textButton(buttons, getString(R.string.review), 0, 0, "review_" + doc.id, x -> review(doc));
            if (me != null && doc.uploaded_by != null && doc.uploaded_by.id == me.id && !"verified".equals(doc.status)) {
                Ui.textButton(buttons, getString(R.string.delete), 0, R.color.red, "delete_" + doc.id, x ->
                        Ui.confirm(requireContext(), getString(R.string.delete_document), getString(R.string.delete_named, doc.name), getString(R.string.delete),
                                () -> act(getString(R.string.deleted), api -> Net.exec(api.deleteDocument(doc.id)))));
            }
        }
    }

    /** Picks the placement (when there is a choice) and the kind, then the file. */
    private void chooseUpload(Data d) {
        List<Placement> choices = placement() > 0 ? Collections.emptyList() : d.placements;
        target = placement() > 0 ? placement() : (choices.isEmpty() ? 0 : choices.get(0).id);
        kind = d.res.kinds.isEmpty() ? "" : d.res.kinds.get(0).key;
        View[] root = new View[1];
        var body = Ui.dialogBody(requireContext(), root);
        if (placement() == 0 && choices.isEmpty()) Ui.text(body, getString(R.string.no_running_internship), R.style.Text_Body, R.color.red);
        if (choices.size() > 1) {
            android.widget.RadioGroup g = new android.widget.RadioGroup(requireContext());
            body.addView(g);
            for (Placement p : choices) {
                Ui.radio(g, p.student != null ? p.student.name : Ui.or(p.program.title, ""), p.id == target, "target_" + p.id, () -> target = p.id);
            }
        }
        Ui.text(body, getString(R.string.type), R.style.Text_Subtitle);
        android.widget.RadioGroup kinds = new android.widget.RadioGroup(requireContext());
        body.addView(kinds);
        for (DocumentKind k : d.res.kinds) Ui.radio(kinds, k.label, k.key.equals(kind), "kind_" + k.key, () -> kind = k.key);
        Ui.text(body, getString(R.string.document_types), R.style.Text_Tiny);
        var dialog = new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.upload_document).setView(root[0])
                .setPositiveButton(R.string.choose_file, (dl, w) -> picker.launch(Files.DOCUMENTS_AND_IMAGES))
                .setNegativeButton(R.string.cancel, null)
                .show();
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setEnabled(target > 0 && !kind.isEmpty());
    }

    private void upload(Uri uri) {
        if (uri == null || target == 0) return;
        var ctx = requireContext().getApplicationContext();
        int t = target;
        String k = kind;
        act(getString(R.string.document_uploaded), api -> Net.exec(api.uploadDocument(Files.text(String.valueOf(t)), Files.text(k), Files.part(ctx, uri, "file"))));
    }

    private void review(Document doc) {
        String[] reason = {""};
        View[] root = new View[1];
        var body = Ui.dialogBody(requireContext(), root);
        Ui.field(body, getString(R.string.reason_when_rejecting), "doc_reason", "", s -> reason[0] = s);
        new MaterialAlertDialogBuilder(requireContext()).setTitle(getString(R.string.review_named, doc.name)).setView(root[0])
                .setPositiveButton(R.string.verify, (dl, w) -> act(getString(R.string.verified_done), api -> Net.exec(api.reviewDocument(doc.id, new DocumentReviewReq("verified", null)))))
                .setNegativeButton(R.string.reject, (dl, w) -> act(getString(R.string.rejected_done),
                        api -> Net.exec(api.reviewDocument(doc.id, new DocumentReviewReq("rejected", Ui.blank(reason[0]) ? null : reason[0])))))
                .setNeutralButton(R.string.cancel, null)
                .show();
    }

    /** Downloads the document into the app's cache and opens it in another app. */
    private void open(Document doc) {
        var ctx = requireContext().getApplicationContext();
        Tasks.run(() -> Files.download(ctx, doc), f -> { if (isAdded()) Files.open(requireContext(), f, doc.name); }, e -> Ui.toast(e.detail()));
    }
}
