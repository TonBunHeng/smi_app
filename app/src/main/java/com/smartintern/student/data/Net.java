package com.smartintern.student.data;

import retrofit2.Call;
import retrofit2.Response;

/** Runs requests on the calling thread (never the main thread) and turns every failure into an {@link AppException}. */
public final class Net {
    private Net() {}

    /** The response body, or an AppException with the server's message. */
    public static <T> T exec(Call<T> call) throws AppException {
        Response<T> r = send(call);
        if (!r.isSuccessful()) throw error(r);
        return r.body();
    }

    /** The whole response, for downloads. A failed status is still thrown. */
    public static <T> Response<T> send(Call<T> call) throws AppException {
        try {
            return call.execute();
        } catch (Throwable e) {
            throw AppException.from(e);
        }
    }

    public static AppException error(Response<?> r) {
        String raw = null;
        try (okhttp3.ResponseBody b = r.errorBody()) { if (b != null) raw = b.string(); } catch (Exception ignored) {}
        return AppException.http(r.code(), raw);
    }
}
