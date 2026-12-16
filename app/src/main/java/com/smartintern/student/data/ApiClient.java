package com.smartintern.student.data;

import okhttp3.OkHttpClient;

/** A configured connection to one IIS server. */
public final class ApiClient {
    public final String baseUrl;
    public final IisApi api;
    public final OkHttpClient http;

    public ApiClient(String baseUrl, IisApi api, OkHttpClient http) {
        this.baseUrl = baseUrl;
        this.api = api;
        this.http = http;
    }
}
