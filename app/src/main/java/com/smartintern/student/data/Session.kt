package com.smartintern.student.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

private val Context.store by preferencesDataStore("iis_session")

/** Who is signed in. [user] is null when nobody is. */
data class SessionState(val ready: Boolean = false, val token: String? = null, val user: UserDto? = null, val expired: Boolean = false)

/** The sign-in token and user, kept on the device. The token stays in memory too, so the HTTP layer reads it without blocking. */
class Session(private val context: Context) {
    private val kToken = stringPreferencesKey("token")
    private val kUser = stringPreferencesKey("user")
    private val kServer = stringPreferencesKey("server") // no longer used; removed from older installs on load
    private val kLogin = stringPreferencesKey("last_login")

    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state
    @Volatile var token: String? = null
        private set
    var lastLogin: String = ""
        private set

    suspend fun load() {
        val p = context.store.data.first()
        token = p[kToken]
        lastLogin = p[kLogin].orEmpty()
        val user = p[kUser]?.let { runCatching { ApiFactory.gson.fromJson(it, UserDto::class.java) }.getOrNull() }
        if (token != null && user == null) token = null
        _state.value = SessionState(true, token, if (token != null) user else null)
        if (p[kServer] != null) context.store.edit { it.remove(kServer) }
    }

    suspend fun signIn(res: LoginRes, login: String) {
        token = res.token
        lastLogin = login
        context.store.edit { it[kToken] = res.token; it[kUser] = ApiFactory.gson.toJson(res.user); it[kLogin] = login }
        _state.value = SessionState(true, res.token, res.user)
    }

    suspend fun updateUser(user: UserDto) {
        context.store.edit { it[kUser] = ApiFactory.gson.toJson(user) }
        _state.value = _state.value.copy(user = user)
    }

    /** Forgets the token. [expired] tells the sign-in screen to explain why. */
    suspend fun signOut(expired: Boolean = false) {
        token = null
        context.store.edit { it.remove(kToken); it.remove(kUser) }
        _state.value = SessionState(true, null, null, expired)
    }
}
