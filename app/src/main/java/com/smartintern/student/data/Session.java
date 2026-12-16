package com.smartintern.student.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.smartintern.student.data.Models.LoginRes;
import com.smartintern.student.data.Models.UserDto;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Who is signed in: the token and user, kept on the device. The token stays in memory too, so the HTTP layer reads it
 * without blocking. Listeners hear about every sign-in and sign-out on the main thread.
 */
public final class Session {
    public interface Listener { void onSessionChanged(); }

    private static final String K_TOKEN = "token", K_USER = "user", K_LOGIN = "last_login";

    private final SharedPreferences prefs;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private volatile String token;
    private volatile UserDto user;
    private volatile boolean expired;

    public Session(Context context) {
        prefs = context.getSharedPreferences("iis_session", Context.MODE_PRIVATE);
        token = prefs.getString(K_TOKEN, null);
        String json = prefs.getString(K_USER, null);
        try { user = json == null ? null : ApiFactory.gson.fromJson(json, UserDto.class); } catch (Exception e) { user = null; }
        if (token == null || user == null) { token = null; user = null; }
    }

    public String token() { return token; }
    public UserDto user() { return user; }
    /** True when the last sign-out happened because the server refused the token. */
    public boolean expired() { return expired; }
    public String lastLogin() { return prefs.getString(K_LOGIN, ""); }

    public void addListener(Listener l) { listeners.add(l); }
    public void removeListener(Listener l) { listeners.remove(l); }

    public void signIn(LoginRes res, String login) {
        token = res.token;
        user = res.user;
        expired = false;
        prefs.edit().putString(K_TOKEN, res.token).putString(K_USER, ApiFactory.gson.toJson(res.user)).putString(K_LOGIN, login).apply();
        changed();
    }

    public void updateUser(UserDto u) {
        user = u;
        prefs.edit().putString(K_USER, ApiFactory.gson.toJson(u)).apply();
        changed();
    }

    /** Forgets the token. [expired] tells the sign-in screen to explain why. */
    public void signOut(boolean expired) {
        token = null;
        user = null;
        this.expired = expired;
        prefs.edit().remove(K_TOKEN).remove(K_USER).apply();
        changed();
    }

    private void changed() {
        main.post(() -> { for (Listener l : listeners) l.onSessionChanged(); });
    }
}
