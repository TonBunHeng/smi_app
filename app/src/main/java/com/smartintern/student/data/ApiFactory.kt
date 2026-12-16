package com.smartintern.student.data

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** A configured connection to one IIS server. */
class ApiClient(val baseUrl: String, val api: IisApi, val http: OkHttpClient)

/**
 * Builds the HTTP client. Plain JVM code (no Android classes), so unit and integration tests use exactly the client the app uses.
 *
 * @param token the current bearer token, read on every request
 * @param language the Accept-Language value, km or en
 * @param onUnauthorized called when the server answers 401 to a request that carried a token
 */
object ApiFactory {
    val gson: Gson = GsonBuilder().create()

    fun normalize(url: String): String {
        var u = url.trim()
        if (u.isEmpty()) return u
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://$u"
        if (!u.endsWith("/")) u += "/"
        if (!u.endsWith("/api/")) u += "api/"
        return u
    }

    fun create(
        baseUrl: String,
        token: () -> String?,
        language: () -> String = { "km" },
        onUnauthorized: () -> Unit = {},
        log: Boolean = false,
    ): ApiClient {
        val headers = Interceptor { chain ->
            val t = token()
            val req = chain.request().newBuilder()
                .header("Accept", "application/json")
                .header("Accept-Language", language())
                .apply { if (!t.isNullOrBlank()) header("Authorization", "Bearer $t") }
                .build()
            val res = chain.proceed(req)
            if (res.code == 401 && !t.isNullOrBlank()) onUnauthorized()
            res
        }
        val http = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(headers)
            .apply { if (log) addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC)) }
            .build()
        val url = normalize(baseUrl)
        val retrofit = Retrofit.Builder().baseUrl(url).client(http).addConverterFactory(GsonConverterFactory.create(gson)).build()
        return ApiClient(url, retrofit.create(IisApi::class.java), http)
    }
}
