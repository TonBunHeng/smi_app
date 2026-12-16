package com.smartintern.student.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/** The app's HTTP client against a fake server: headers, error mapping and the sign-out signal. */
class ApiClientTest {
    private lateinit var web: MockWebServer
    private var token: String? = "abc"
    private var expired = 0
    private lateinit var api: IisApi

    @Before fun setUp() {
        web = MockWebServer().apply { start() }
        api = ApiFactory.create(web.url("/api/").toString(), { token }, { "km" }, { expired++ }).api
    }
    @After fun tearDown() = web.shutdown()

    @Test fun sendsHeaders() = runBlocking {
        web.enqueue(MockResponse().setBody("""{"user":{"id":2,"name":"A","email":"a@x","role":"student"}}"""))
        val me = api.me()
        val req = web.takeRequest()
        assertEquals("Bearer abc", req.getHeader("Authorization"))
        assertEquals("application/json", req.getHeader("Accept"))
        assertEquals("km", req.getHeader("Accept-Language"))
        assertEquals("/api/me", req.path)
        assertEquals("student", me.user.role)
    }

    @Test fun validationErrorsKeepServerMessages() = runBlocking {
        web.enqueue(MockResponse().setResponseCode(422).setBody("""{"message":"The notes field is required.","code":"validation_failed","errors":{"notes":["The notes field is required."]}}"""))
        val e = runCatching { call { api.resubmitReport(1, NotesReq("")) } }.exceptionOrNull() as AppException
        assertEquals(422, e.status)
        assertEquals("validation_failed", e.code)
        assertEquals("The notes field is required.", e.fieldErrors["notes"]!!.first())
        assertEquals(0, expired)
    }

    @Test fun unauthorizedSignsOut() = runBlocking {
        web.enqueue(MockResponse().setResponseCode(401).setBody("""{"message":"Unauthenticated.","code":"unauthenticated"}"""))
        val e = runCatching { call { api.me() } }.exceptionOrNull() as AppException
        assertTrue(e.isUnauthenticated)
        assertEquals(1, expired)
    }

    @Test fun wrongPasswordDoesNotSignOut() = runBlocking {
        token = null
        web.enqueue(MockResponse().setResponseCode(422).setBody("""{"message":"Wrong","code":"invalid_credentials"}"""))
        val e = runCatching { call { api.login(LoginReq("x", "y")) } }.exceptionOrNull() as AppException
        assertEquals("invalid_credentials", e.code)
        assertEquals(0, expired)
        assertNull(web.takeRequest().getHeader("Authorization"))
    }

    @Test fun forbiddenWithoutBodyGetsReadableMessage() = runBlocking {
        web.enqueue(MockResponse().setResponseCode(403).setBody(""))
        val e = runCatching { call { api.placements() } }.exceptionOrNull() as AppException
        assertEquals(403, e.status)
        assertTrue(e.message.isNotBlank())
    }

    @Test fun unreachableServerIsANetworkError() = runBlocking {
        web.shutdown()
        val e = runCatching { call { api.placements() } }.exceptionOrNull() as AppException
        assertTrue(e.isNetwork)
    }

    @Test fun missingFieldsTakeDefaults() = runBlocking {
        web.enqueue(MockResponse().setBody("""{"id":5,"status":"in_progress","program":{"title":"P"},"company":{},"progress":{"elapsed_percent":10}}"""))
        val p = api.placement(5)
        assertEquals("P", p.program.title)
        assertNull(p.supervisor)
        assertEquals(0, p.progress!!.days_left)
        assertTrue(p.progress!!.issues.isEmpty())
    }

    @Test fun normalizesServerAddresses() {
        assertEquals("http://10.0.2.2:8765/api/", ApiFactory.normalize("10.0.2.2:8765"))
        assertEquals("https://iis.example/api/", ApiFactory.normalize("https://iis.example/api"))
        assertEquals("http://h/api/", ApiFactory.normalize("http://h/"))
    }

    @Test fun formatsCambodiaTime() {
        assertEquals("09:00", Fmt.time("2026-12-18T02:00:00Z"))
        assertEquals("16 ធ្នូ 2026", Fmt.date("2026-12-16"))
        assertEquals("2026-12-18T09:05", Fmt.localStamp(java.time.LocalDate.of(2026, 12, 18), 9, 5))
    }
}

class InitialsTest {
    @Test fun initials() {
        assertEquals("DS", com.smartintern.student.ui.initials("Demo Supervisor"))
        assertEquals("AN", com.smartintern.student.ui.initials("anna"))
        assertEquals("", com.smartintern.student.ui.initials("  "))
    }
}
