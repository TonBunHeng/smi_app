package com.smartintern.student.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.smartintern.student.data.Models.LoginReq;
import com.smartintern.student.data.Models.MeRes;
import com.smartintern.student.data.Models.NotesReq;
import com.smartintern.student.data.Models.Placement;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDate;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/** The app's HTTP client against a fake server: headers, error mapping and the sign-out signal. */
public class ApiClientTest {
    private MockWebServer web;
    private String token = "abc";
    private int expired;
    private IisApi api;

    @Before
    public void setUp() throws Exception {
        web = new MockWebServer();
        web.start();
        Lang.setCode(Lang.KM);
        api = ApiFactory.create(web.url("/api/").toString(), () -> token, () -> "km", () -> expired++).api;
    }

    @After
    public void tearDown() throws Exception {
        web.shutdown();
        Lang.setCode(Lang.KM);
    }

    private interface Request { void run() throws Exception; }

    private static AppException failure(Request r) {
        try {
            r.run();
        } catch (AppException e) {
            return e;
        } catch (Exception e) {
            return AppException.from(e);
        }
        fail("expected the request to fail");
        return null;
    }

    @Test
    public void sendsHeaders() throws Exception {
        web.enqueue(new MockResponse().setBody("{\"user\":{\"id\":2,\"name\":\"A\",\"email\":\"a@x\",\"role\":\"student\"}}"));
        MeRes me = Net.exec(api.me());
        RecordedRequest req = web.takeRequest();
        assertEquals("Bearer abc", req.getHeader("Authorization"));
        assertEquals("application/json", req.getHeader("Accept"));
        assertEquals("km", req.getHeader("Accept-Language"));
        assertEquals("/api/me", req.getPath());
        assertEquals("student", me.user.role);
    }

    @Test
    public void languageFollowsTheSetting() throws Exception {
        api = ApiFactory.create(web.url("/api/").toString(), () -> token, Lang::code, () -> {}).api;
        Lang.setCode(Lang.EN);
        web.enqueue(new MockResponse().setBody("{}"));
        Net.exec(api.me());
        assertEquals("en", web.takeRequest().getHeader("Accept-Language"));
    }

    @Test
    public void validationErrorsKeepServerMessages() {
        web.enqueue(new MockResponse().setResponseCode(422).setBody("{\"message\":\"The notes field is required.\",\"code\":\"validation_failed\",\"errors\":{\"notes\":[\"The notes field is required.\"]}}"));
        AppException e = failure(() -> Net.exec(api.resubmitReport(1, new NotesReq(""))));
        assertEquals(422, e.status);
        assertEquals("validation_failed", e.code);
        assertEquals("The notes field is required.", e.field("notes"));
        assertEquals(0, expired);
    }

    @Test
    public void unauthorizedSignsOut() {
        web.enqueue(new MockResponse().setResponseCode(401).setBody("{\"message\":\"Unauthenticated.\",\"code\":\"unauthenticated\"}"));
        AppException e = failure(() -> Net.exec(api.me()));
        assertTrue(e.isUnauthenticated());
        assertEquals(1, expired);
    }

    @Test
    public void wrongPasswordDoesNotSignOut() throws Exception {
        token = null;
        web.enqueue(new MockResponse().setResponseCode(422).setBody("{\"message\":\"Wrong\",\"code\":\"invalid_credentials\"}"));
        AppException e = failure(() -> Net.exec(api.login(new LoginReq("x", "y"))));
        assertEquals("invalid_credentials", e.code);
        assertEquals(0, expired);
        assertNull(web.takeRequest().getHeader("Authorization"));
    }

    @Test
    public void forbiddenWithoutBodyGetsReadableMessage() {
        web.enqueue(new MockResponse().setResponseCode(403).setBody(""));
        AppException e = failure(() -> Net.exec(api.placements(null, null)));
        assertEquals(403, e.status);
        assertFalse(e.getMessage().trim().isEmpty());
        Lang.setCode(Lang.EN);
        web.enqueue(new MockResponse().setResponseCode(403).setBody(""));
        assertEquals("You are not allowed to do this.", failure(() -> Net.exec(api.placements(null, null))).getMessage());
    }

    @Test
    public void unreachableServerIsANetworkError() throws Exception {
        web.shutdown();
        AppException e = failure(() -> Net.exec(api.placements(null, null)));
        assertTrue(e.isNetwork());
    }

    @Test
    public void missingFieldsTakeDefaults() throws Exception {
        web.enqueue(new MockResponse().setBody("{\"id\":5,\"status\":\"in_progress\",\"program\":{\"title\":\"P\"},\"company\":{},\"progress\":{\"elapsed_percent\":10}}"));
        Placement p = Net.exec(api.placement(5));
        assertEquals("P", p.program.title);
        assertNull(p.supervisor);
        assertEquals(0, p.progress.days_left);
        assertTrue(p.progress.issues.isEmpty());
    }

    @Test
    public void normalizesServerAddresses() {
        assertEquals("http://10.0.2.2:8765/api/", ApiFactory.normalize("10.0.2.2:8765"));
        assertEquals("https://iis.example/api/", ApiFactory.normalize("https://iis.example/api"));
        assertEquals("http://h/api/", ApiFactory.normalize("http://h/"));
    }

    @Test
    public void formatsCambodiaTime() {
        assertEquals("09:00", Fmt.time("2026-12-18T02:00:00Z"));
        assertEquals("16 ធ្នូ 2026", Fmt.date("2026-12-16"));
        assertEquals("2026-12-18T09:05", Fmt.localStamp(LocalDate.of(2026, 12, 18), 9, 5));
        Lang.setCode(Lang.EN);
        assertEquals("16 Dec 2026", Fmt.date("2026-12-16"));
        assertEquals("Dec", Fmt.month("ធ្នូ"));
        assertEquals("4.5", Fmt.one(4.5));
    }
}
