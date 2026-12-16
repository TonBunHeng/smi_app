# IIS mobile app (students and supervisors)

Kotlin and Jetpack Compose (MVVM, Retrofit with Gson). One app for both mobile roles: after sign-in, `user.role` from the server opens the student area or the supervisor area. Administrators and Super Admins use the web system; the server refuses them here.

The app talks only to the IIS API (`smi_system`, documented in `docs/API.md`). It has no offline or demo data: a failed request shows the server's message and a retry button.

## Screens

| Student | Supervisor |
|---|---|
| Home (stats, current internship, next meeting) | Home (counts, students needing attention, upcoming events) |
| Internship: placements, programs, program details, apply, applications and their status, withdraw | Students: assigned students by status, search, student details and contacts |
| Placement: company, supervisor contact, progress | Monitoring: progress and issues, attention filter |
| Attendance: check in/out, scan the supervisor's QR code, history | Attendance: history, correct a shift, show the QR code (renews every 5 minutes) |
| Reports: weekly and final, write, save draft, submit, edit, resubmit, comment | Reviews: pending first, approve or reject with feedback, comment |
| Documents: upload, open, delete | Documents: open, verify or reject |
| Schedule | Schedule: create meetings and deadlines, cancel |
| Evaluations, certificates (with verification link) | Evaluate by criterion, evaluations, certificates, summary report |
| Messages, notifications, announcements, profile and CV, password | Messages, notifications, announcements, profile, password |

## Server address

| Build | Address |
|---|---|
| Debug | `http://localhost:8000/api/`. `run.sh` forwards the device's port 8000 to this computer (`adb reverse tcp:8000 tcp:8000`), for the emulator and for a phone on USB. Change it with `-Piis.baseUrl=…` |
| Release | `https://iis.example.edu.kh/api/`: set the real one with `-Piis.releaseBaseUrl=https://…/api/`. Release builds allow HTTPS only |

A phone on Wi-Fi without USB: `php artisan serve --host=0.0.0.0`, then `./run.sh http://192.168.x.x:8000/api/` with the computer's address.

## Run

1. Start the backend: `cd ~/Desktop/smi_system && php artisan serve`
2. Start an emulator (Android Studio → Device Manager) or connect a phone.
3. `./run.sh` builds, installs and opens the app, and forwards the device's localhost:8000 to the backend. Run it again after restarting the emulator, since the forwarding is reset.

Or open the folder in Android Studio and press Run.

Gradle needs Java 17 or newer. `run.sh` uses the Java bundled with Android Studio when `JAVA_HOME` isn't set; in a plain terminal, `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` first. The Gradle wrapper is 9.1, which runs on that Java (25).

## Build

```
./gradlew assembleDebug                                   # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease -Piis.releaseBaseUrl=https://…/api/
```

## Tests

| Command | What it checks |
|---|---|
| `./gradlew testDebugUnitTest` | The HTTP client against a fake server: headers, token, error messages, 401 sign-out, date formatting |
| `./gradlew testDebugUnitTest -Piis.server=http://127.0.0.1:8765 -Piis.db=smart_internship_audit` | **Connection test**: the Super Admin's web actions and the app's API calls on one running server, checked in the database. Writes `app/build/reports/iis-connection.md`. Refuses any database whose name doesn't end in `_audit` |
| `./gradlew connectedDebugAndroidTest -Piis.baseUrl=http://10.0.2.2:8765/api/` | On an emulator: signs in as the demo student and supervisor and opens every screen; fails on any error screen |

Run the server for the connection and emulator tests against a copy of the database, never the live one:

```
cd smi_system/public
DB_DATABASE=smart_internship_audit MAIL_MAILER=array APP_URL=http://127.0.0.1:8765 PHP_CLI_SERVER_WORKERS=4 \
  php -S 127.0.0.1:8765 ../vendor/laravel/framework/src/Illuminate/Foundation/resources/server.php
```
