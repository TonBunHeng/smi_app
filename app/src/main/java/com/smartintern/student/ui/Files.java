package com.smartintern.student.ui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.core.content.FileProvider;

import com.smartintern.student.IisApp;
import com.smartintern.student.R;
import com.smartintern.student.data.Models.Document;
import com.smartintern.student.data.Net;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Response;

/** Uploading a picked file and opening a downloaded one. Both read or write files: call them off the main thread. */
public final class Files {
    private Files() {}

    public static final String[] DOCUMENTS = {"application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"};
    public static final String[] DOCUMENTS_AND_IMAGES = {"application/pdf", "application/msword", "image/jpeg", "image/png",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"};

    /** Reads a picked file into a multipart part. */
    public static MultipartBody.Part part(Context c, Uri uri, String field) throws Exception {
        String name = "file";
        try (Cursor cur = c.getContentResolver().query(uri, null, null, null, null)) {
            if (cur != null && cur.moveToFirst()) {
                int i = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0 && cur.getString(i) != null) name = cur.getString(i);
            }
        }
        byte[] bytes;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalStateException(c.getString(R.string.cannot_read_file));
            bytes = readAll(in);
        }
        String type = c.getContentResolver().getType(uri);
        RequestBody body = RequestBody.create(bytes, MediaType.parse(type != null ? type : "application/octet-stream"));
        return MultipartBody.Part.createFormData(field, name, body);
    }

    public static RequestBody text(String s) { return RequestBody.create(s, MediaType.parse("text/plain")); }

    /** Downloads a document into the app's cache. */
    public static File download(Context c, Document doc) throws Exception {
        Response<ResponseBody> res = Net.send(IisApp.api().downloadDocument(doc.id));
        if (!res.isSuccessful() || res.body() == null) throw Net.error(res);
        File dir = new File(c.getCacheDir(), "documents");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        String safe = doc.name.replaceAll("[^\\p{L}\\p{N}._ -]", "_");
        if (safe.trim().isEmpty()) safe = "document-" + doc.id;
        File f = new File(dir, doc.id + "-" + safe);
        try (InputStream in = res.body().byteStream(); OutputStream out = new FileOutputStream(f)) {
            copy(in, out);
        }
        return f;
    }

    /** Opens a downloaded file in another app. */
    public static void open(Context c, File f, String title) {
        Uri uri = FileProvider.getUriForFile(c, c.getPackageName() + ".files", f);
        String type = c.getContentResolver().getType(uri);
        Intent view = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, type != null ? type : "application/octet-stream")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            c.startActivity(Intent.createChooser(view, title));
        } catch (ActivityNotFoundException e) {
            Ui.toast(c.getString(R.string.no_app_for_file));
        }
    }

    private static void copy(InputStream in, OutputStream out) throws java.io.IOException {
        byte[] buf = new byte[16384];
        for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
    }

    private static byte[] readAll(InputStream in) throws java.io.IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        copy(in, out);
        return out.toByteArray();
    }
}
