package com.smartintern.student.data;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A failed request, with the message to show. Nothing here pretends a failed request worked:
 * every failure becomes one of these and is shown to the user as it is.
 */
public class AppException extends Exception {
    /** The server's error body: {message, code, errors?}. */
    static class ErrorBody { String message; String code; Map<String, List<String>> errors; }

    public final int status;
    public final String code;
    public final Map<String, List<String>> fieldErrors;

    public AppException(int status, String code, String message, Map<String, List<String>> fieldErrors, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
        this.fieldErrors = fieldErrors == null ? Collections.emptyMap() : fieldErrors;
    }

    public boolean isUnauthenticated() { return status == 401; }
    public boolean isNetwork() { return status == 0; }

    /** The first error for one form field, or null. */
    public String field(String name) {
        List<String> l = fieldErrors.get(name);
        return l == null || l.isEmpty() ? null : l.get(0);
    }

    /** The message plus every field error, for a toast or an error card. */
    public String detail() {
        if (fieldErrors.isEmpty()) return getMessage();
        Set<String> all = new LinkedHashSet<>();
        for (List<String> l : fieldErrors.values()) all.addAll(l);
        StringBuilder b = new StringBuilder();
        for (String s : all) { if (b.length() > 0) b.append('\n'); b.append(s); }
        return b.toString();
    }

    /** A request the server answered with an error status. [raw] is its body, if any. */
    public static AppException http(int code, String raw) {
        ErrorBody body = null;
        try { if (raw != null && !raw.trim().isEmpty()) body = ApiFactory.gson.fromJson(raw, ErrorBody.class); } catch (Exception ignored) {}
        String fallback;
        if (code == 401) fallback = Lang.tr("សម័យប្រើប្រាស់បានផុតកំណត់។ សូមចូលម្តងទៀត។", "Your session has expired. Please sign in again.");
        else if (code == 403) fallback = Lang.tr("អ្នកមិនមានសិទ្ធិធ្វើសកម្មភាពនេះទេ។", "You are not allowed to do this.");
        else if (code == 404) fallback = Lang.tr("រកមិនឃើញទិន្នន័យ។", "Not found.");
        else if (code == 429) fallback = Lang.tr("ស្នើច្រើនដងពេក។ សូមរង់ចាំបន្តិច។", "Too many requests. Please wait a moment.");
        else if (code >= 500 && code <= 599) fallback = Lang.tr("ម៉ាស៊ីនមេមានបញ្ហា (" + code + ")។ សូមព្យាយាមម្តងទៀត។", "Server error (" + code + "). Please try again.");
        else fallback = Lang.tr("សំណើបរាជ័យ (" + code + ")។", "Request failed (" + code + ").");
        String message = body != null && body.message != null && !body.message.trim().isEmpty() ? body.message : fallback;
        return new AppException(code, body != null && body.code != null ? body.code : "http_" + code, message, body != null ? body.errors : null, null);
    }

    public static AppException from(Throwable e) {
        if (e instanceof AppException) return (AppException) e;
        String what = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        if (e instanceof UnknownHostException || e instanceof ConnectException)
            return new AppException(0, "network", Lang.tr("មិនអាចភ្ជាប់ទៅម៉ាស៊ីនមេបានទេ។ សូមពិនិត្យអ៊ីនធឺណិត ឬអាសយដ្ឋានម៉ាស៊ីនមេ។",
                    "Cannot reach the server. Check your internet connection or the server address."), null, e);
        if (e instanceof SocketTimeoutException)
            return new AppException(0, "timeout", Lang.tr("ម៉ាស៊ីនមេឆ្លើយយឺតពេក។ សូមព្យាយាមម្តងទៀត។", "The server took too long to answer. Please try again."), null, e);
        if (e instanceof IOException)
            return new AppException(0, "network", Lang.tr("បញ្ហាបណ្តាញ៖ ", "Network problem: ") + what, null, e);
        return new AppException(-1, "app_error", Lang.tr("កំហុសក្នុងកម្មវិធី៖ ", "App error: ") + what, null, e);
    }
}
