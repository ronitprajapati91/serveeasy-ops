# ServeEasy Ops

Android operations app for the ServeEasy Service Booking System. Admins and field staff manage bookings, see them on a map, get push alerts, share live location while a job is in progress, and edit the service catalogue.

- **Native (Kotlin + Jetpack Compose):** auth, bookings, offline sync, WebSocket live updates, map, FCM, location service
- **Flutter (add-to-app):** service catalogue, connected through custom MethodChannel and EventChannel

## Toolchain

| Tool                            | Version                        |
|---------------------------------|--------------------------------|
| Android Studio                  | Panda or newer (AGP 9.4)       |
| JDK                             | 17+ (built and tested with 25) |
| Gradle                          | 9.6 (wrapper)                  |
| Kotlin                          | 2.4.21 (AGP built-in Kotlin)   |
| Flutter                         | 3.47.x stable (Dart 3.13)      |
| minSdk / targetSdk / compileSdk | 26 / 37 / 37                   |

## Setup

```bash
git clone <repo>
cd ServeEasyOps

# 1. Build the Flutter module as local AARs (re-run after any change in flutter_catalogue/)
./scripts/build_flutter_aar.sh

# 2. Add your secrets to local.properties (never committed)
cat >> local.properties <<'EOF'
MAPS_API_KEY=your_google_maps_key
EOF

# 3. Build
./gradlew :app:assembleMockDebug
```

### Google Maps key
1. In Google Cloud Console, enable **Maps SDK for Android** and create an API key.
2. Restrict it to the Android app `com.ronit.serveeasyops` and your debug SHA-1 (`./gradlew signingReport`).
3. Put it in `local.properties` as `MAPS_API_KEY=...`. It is injected into the manifest with `manifestPlaceholders`.

### Firebase (FCM, Crashlytics, Analytics)
`google-services.json` is not committed. Without it the app still runs, and Firebase calls are skipped.
1. Create a Firebase project and add an Android app with package `com.ronit.serveeasyops`.
2. Download `google-services.json` into `app/`. The Google Services and Crashlytics Gradle plugins turn on automatically when the file is present.
3. **Send a test push.** Sign in once, then copy the FCM token from Logcat (`adb logcat -d -s FCM`). Send a **data** message from the FCM HTTP v1 API (or the Firebase console, under *Additional options → Custom data*):
   ```json
   {
     "message": {
       "token": "<device token>",
       "data": { "type": "new_booking", "booking_id": "b-101",
                 "title": "New booking", "body": "AC Repair at Thamel, 2:00 PM" }
     }
   }
   ```
   Use `"type": "booking_cancelled"` to test the second notification channel. Tapping the notification opens `serveeasy-ops://bookings/b-101`.
   Test the deep link without FCM:
   `adb shell am start -a android.intent.action.VIEW -d "serveeasy-ops://bookings/b-101"`

## Build variants

| Flavor    | Base URL                                 | Notes                                                        |
|-----------|------------------------------------------|--------------------------------------------------------------|
| `mock`    | `http://127.0.0.1:8089/`                 | In-process MockWebServer (REST + WebSocket), `app/src/mock/` |
| `staging` | `https://staging-api.serveeasy.example/` | Real backend, HTTPS only                                     |

```bash
./gradlew :app:assembleMockDebug         # debug APK (for the GitHub release)
./gradlew :app:assembleStagingDebug
./gradlew :app:bundleStagingRelease      # R8-minified release AAB
```

### Signed release AAB
Signing values come from environment variables or `local.properties`:

```bash
export RELEASE_STORE_FILE=/abs/path/release.jks
export RELEASE_STORE_PASSWORD=...
export RELEASE_KEY_ALIAS=serveeasy
export RELEASE_KEY_PASSWORD=...
./gradlew :app:bundleStagingRelease
# -> app/build/outputs/bundle/stagingRelease/app-staging-release.aab
```

## Mock login credentials

| Role                     | Email                     | Password       |
|--------------------------|---------------------------|----------------|
| ADMIN                    | `admin@serveeasy.test`    | `Admin@123`    |
| STAFF                    | `staff@serveeasy.test`    | `Staff@123`    |
| CUSTOMER (rejected, 403) | `customer@serveeasy.test` | `Customer@123` |

### Roles
| Action                                    | ADMIN | STAFF                        |
|-------------------------------------------|-------|------------------------------|
| Sign in, dashboard, bookings, map, push   | ✅    | ✅                           |
| Confirm or cancel a booking               | ✅    | ❌                           |
| Start (IN_PROGRESS) or complete a booking | ✅    | ✅ (starts location sharing) |
| View the service catalogue                | ✅    | ✅ (read-only)               |
| Create, edit or (de)activate services     | ✅    | ❌                           |

ADMIN runs the office; STAFF are field technicians who carry out the jobs. The rules live in `features/bookings/domain/rules/RolePermissions.kt` and sit on top of the status rules (`BookingStatusTransitions`):
- `UpdateBookingStatusUseCase` rejects a change the role may not make (`AppError.RoleNotAllowed`), so hiding buttons is not the only guard.
- The booking screen only shows actions that are valid for the status **and** allowed for the role.
- The mock server applies the same rules and returns **403**; a queued offline change rejected with 403 is rolled back with a message.
- The Flutter catalogue asks for the role over the MethodChannel (`getUserRole`) on every open and becomes read-only for STAFF.

### Simulated errors (mock flavor)
- Wrong password → **400**. CUSTOMER role → **403**. Missing or unknown token → **401**, which signs the user out.
- Unknown booking or service → **404**. Invalid or stale status transition → **409**.
- Search for customer `boom`, or send header `X-Mock-Fail: 500` → **500**.
- STAFF editing a service, or confirming/cancelling a booking → **403**.
- WebSocket: every 45 s, a random new booking or status change is pushed.

## Tests and checks

```bash
./gradlew :app:testMockDebugUnitTest                  # status rules, use case, ViewModels (Turbine)
./gradlew :app:connectedMockDebugAndroidTest          # Room DAO test + Compose UI test
./gradlew :app:ktlintCheck
cd flutter_catalogue && flutter analyze && flutter test
```

## Architecture

> TODO: half-page write-up (modules, data flow, offline/WebSocket sync, background work, Kotlin↔Flutter).

```
app/src/main/java/com/ronit/serveeasyops/
├── ServeEasyApp.kt, MainActivity.kt   app entry points
├── navigation/    AppNavHost + Routes (app-level graph across features)
├── core/          shared framework, no feature logic
│   ├── di/            Hilt modules (dispatchers, Room, Retrofit/OkHttp, location client)
│   ├── network/       AuthInterceptor, connectivity, session events, HTTP error mapping, common DTOs
│   ├── database/      AppDatabase (Room)
│   ├── error/         AppError
│   ├── push/          FCM service, device registration
│   ├── notifications/ analytics/ common/
│   └── ui/            theme, formatters
└── features/      one folder per business module, each split data / domain / presentation
    ├── auth/          login, TokenStorage, User/Role/Session
    ├── bookings/      list + detail, Room DAOs, WebSocket, offline sync (data/sync),
    │                  location sharing, status state machine (domain/rules), use cases
    ├── dashboard/     presentation only (uses bookings + auth domain)
    ├── map/           presentation only (uses bookings domain)
    └── catalogue/     Flutter bridge (cached FlutterEngine, channels) + catalogue API
app/src/mock/      MockWebServer backend (mock flavor only)
flutter_catalogue/ Flutter module: lib/bridge, lib/data, lib/features/catalogue (flutter_bloc)
```

**Flutter state management:** flutter_bloc (Cubit). States are explicit and immutable (Equatable). Cubits are tested with `bloc_test`, and the pattern matches the native MVVM + StateFlow approach.

## Known limitations
- **Location points are not queued offline.** `LocationSharingService` uploads a point every 60 s while a booking is IN_PROGRESS. If an upload fails (no network, 5xx), the point is logged and dropped, not retried. A production version would buffer points in Room and flush them in batches with WorkManager, like the status outbox.
- **Approximate location.** If the user grants only approximate (coarse) location, sharing still runs at lower accuracy (`PRIORITY_BALANCED_POWER_ACCURACY`) and the booking screen says so. If permission is denied, nothing is shared and a message is shown.
- **The mock backend runs on loopback inside the app,** so REST calls work without a connection. Use airplane mode to see the offline banner, the paused WebSocket and the queued status sync. `POST /staff/location` is accepted and discarded by the mock.

## Devices tested
> TODO: API 26 emulator, API 34+ emulator, small and large screen, plus any fragmentation issues found.

## Build notes
- The Flutter module is integrated as **AARs** (`flutter build aar` → `flutter_catalogue/build/host/outputs/repo`), not as a source project. The source option (`include_flutter.groovy`) broke Android Studio sync on AGP 9 ("Missing ExternalProject for :"), and it also needed `android.newDsl=false` and a disabled configuration cache.
- `scripts/build_flutter_aar.sh` runs Gradle on JDK 17. Dokka in the Flutter module's build cannot parse JDK 25 version strings. Override the JDK with `FLUTTER_AAR_JDK=/path/to/jdk17`.
- Compose BOM is pinned to `2026.09.00`. Newer BOMs need compileSdk 37.1.
