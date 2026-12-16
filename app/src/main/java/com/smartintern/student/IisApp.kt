package com.smartintern.student

import android.app.Application
import com.smartintern.student.data.ApiClient
import com.smartintern.student.data.ApiFactory
import com.smartintern.student.data.IisApi
import com.smartintern.student.data.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The application: one session and one API client for the whole app. */
class IisApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Iis.init(this)
    }
}

object Iis {
    lateinit var session: Session
        private set
    @Volatile lateinit var client: ApiClient
        private set
    val api: IisApi get() = client.api
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** The server set at build time (see app/build.gradle.kts). */
    val defaultServer: String get() = BuildConfig.BASE_URL

    fun init(app: Application) {
        session = Session(app)
        connect(defaultServer)
        scope.launch { session.load() }
    }

    fun connect(url: String) {
        client = ApiFactory.create(url, token = { session.token }, onUnauthorized = ::expire, log = BuildConfig.DEBUG)
    }

    /** The server refused our token (revoked, expired, account deactivated): go back to sign-in. */
    private fun expire() {
        scope.launch { if (session.token != null) session.signOut(expired = true) }
    }
}
