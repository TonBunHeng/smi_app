package com.smartintern.student;

import android.app.Application;

import com.smartintern.student.data.ApiClient;
import com.smartintern.student.data.ApiFactory;
import com.smartintern.student.data.IisApi;
import com.smartintern.student.data.Lang;
import com.smartintern.student.data.Session;
import com.smartintern.student.ui.Locales;

/** The application: one session and one API client for the whole app. */
public class IisApp extends Application {
    private static IisApp instance;
    private Session session;
    private volatile ApiClient client;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        Locales.init(this);
        session = new Session(this);
        connect(BuildConfig.BASE_URL);
    }

    public static IisApp get() { return instance; }
    public static Session session() { return instance.session; }
    public static IisApi api() { return instance.client.api; }

    public void connect(String url) {
        client = ApiFactory.create(url, session::token, Lang::code, this::expire, BuildConfig.DEBUG);
    }

    /** The server refused our token (revoked, expired, account deactivated): go back to sign-in. */
    private void expire() {
        if (session.token() != null) session.signOut(true);
    }
}
