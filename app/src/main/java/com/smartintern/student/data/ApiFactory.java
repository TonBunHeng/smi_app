package com.smartintern.student.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Builds the HTTP client. Plain Java (no Android classes), so unit and integration tests use exactly the client the app uses. */
public final class ApiFactory {
    private ApiFactory() {}

    public static final Gson gson = new GsonBuilder().create();

    public static String normalize(String url) {
        String u = url.trim();
        if (u.isEmpty()) return u;
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://" + u;
        if (!u.endsWith("/")) u += "/";
        if (!u.endsWith("/api/")) u += "api/";
        return u;
    }

    /**
     * @param token          the current bearer token, read on every request
     * @param language       the Accept-Language value, km or en
     * @param onUnauthorized called when the server answers 401 to a request that carried a token
     */
    public static ApiClient create(String baseUrl, Supplier<String> token, Supplier<String> language, Runnable onUnauthorized, boolean log) {
        Interceptor headers = chain -> {
            String t = token.get();
            Request.Builder b = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("Accept-Language", language.get());
            if (t != null && !t.trim().isEmpty()) b.header("Authorization", "Bearer " + t);
            Response res = chain.proceed(b.build());
            if (res.code() == 401 && t != null && !t.trim().isEmpty()) onUnauthorized.run();
            return res;
        };
        OkHttpClient.Builder http = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .addInterceptor(headers);
        if (log) http.addInterceptor(new HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC));
        OkHttpClient client = http.build();
        String url = normalize(baseUrl);
        Retrofit retrofit = new Retrofit.Builder().baseUrl(url).client(client).addConverterFactory(GsonConverterFactory.create(gson)).build();
        return new ApiClient(url, retrofit.create(IisApi.class), client);
    }

    public static ApiClient create(String baseUrl, Supplier<String> token, Supplier<String> language, Runnable onUnauthorized) {
        return create(baseUrl, token, language, onUnauthorized, false);
    }
}
