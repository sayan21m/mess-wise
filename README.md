# MessWise

**MessWise** is a native Android app for managing a shared mess (hostel or shared-home kitchen). Members keep one shared fund, record meals, track dues and review a monthly summary, all backed by the MessWise API.

[![Live site](https://img.shields.io/badge/website-mess--wise.web.app-16845b?style=flat-square)](https://mess-wise.web.app)
[![Android](https://img.shields.io/badge/platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/sayan21m/mess-wise)

**Live site:** [mess-wise.web.app](https://mess-wise.web.app) · **Web app:** [mess-wise-full-stack.vercel.app](https://mess-wise-full-stack.vercel.app/) · **Download APK:** [MessWise.apk](https://github.com/sayan21m/mess-wise/raw/main/app/release/MessWise.apk)

The app talks to the Express API in the web repository, [MessWise-FullStack](https://github.com/sayan21m/MessWise-FullStack). It no longer uses Firebase.

---

## Features

- **Accounts:** sign in with email and password or Google, register, and reset a forgotten password. Email verification and invitation links open on the web.
- **Messes:** create a mess, switch between messes, and accept or decline invitations.
- **Home:** the mess balance, this month's cash in and cash out, meals this month, your due, today's meals and the latest transactions.
- **Funds:** transactions as list rows grouped by date, with signed amounts and a running balance. Filter by this month, last month or all time. Add, edit and delete with confirmation.
- **Meals:** a month switcher, per-member totals, a calendar per member, and an add or edit sheet for a single day or a date range.
- **Members:** search, filter by role, member details, role changes, removal, invitations, and monthly due history with clearing a due.
- **Summary:** monthly charts and a text report you can copy, share, send on WhatsApp or export as CSV or PDF.
- **Roles:** `ADMIN`, `MEAL_MANAGER`, `FUND_MANAGER` and `MEMBER`. The API enforces them and the app hides actions you cannot use.
- **In-app updates:** the app asks the API for the latest version and can download and install a newer APK directly.

## Design

- Jetpack Compose with Material 3, edge-to-edge layout and system insets.
- Bottom navigation inside a mess (Home, Funds, Meals, Members, Summary). On screens 600dp wide or more it becomes a side rail and the content is centred at a readable width.
- A top bar with the mess name that opens a mess switcher, plus invitations and account sheets.
- Bottom sheets for details and forms, and confirmation dialogs for destructive actions.
- Light and dark themes built from the MessWise green palette. The theme follows the system setting.
- Pull-to-refresh, loading, empty and error states, and proper keyboard types and IME actions on forms.
- Back from any tab returns to Home first. Your place is kept across rotation and theme changes.

---

## Tech stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Networking | OkHttp |
| Async | Kotlin coroutines |
| Sign-in | Credential Manager with Google ID |
| Session storage | EncryptedSharedPreferences (Android Keystore) |
| Min / target SDK | 24 / 36 |
| Build | Gradle (Groovy), Java 11 target |

---

## Getting started

### Prerequisites

- Android Studio (recent stable) and its bundled JDK
- A running MessWise API: either your own local copy or the production one

### Run against a local API

1. Start the API from [MessWise-FullStack](https://github.com/sayan21m/MessWise-FullStack) (it listens on port 3000).
2. Open this project in Android Studio, sync Gradle, and run the `app` module on an emulator.

Debug builds call `http://10.0.2.2:3000/api/v1`, which is how the emulator reaches your computer. Release builds call `https://messwise-backend.onrender.com/api/v1`.

### Build settings

You can override these in `local.properties` (not committed) or as environment variables:

| Key | Default | Purpose |
| --- | --- | --- |
| `API_BASE_URL` | `http://10.0.2.2:3000/api/v1` | API used by debug builds |
| `API_BASE_URL_RELEASE` | `https://messwise-backend.onrender.com/api/v1` | API used by release builds |
| `GOOGLE_WEB_CLIENT_ID` | the project's Web client ID | Google **Web** client ID. It is public and must match the API's `GOOGLE_CLIENT_ID`. |

### Google sign-in

Google sign-in needs an **Android** OAuth client in the same Google Cloud project, registered with the app's package name (`com.srtech.messwise`) and the SHA-1 of the key that signs the build. Debug and release keys have different SHA-1 values, so register both. Get the debug SHA-1 with:

```bash
./gradlew signingReport
```

### Build

```bash
./gradlew assembleDebug     # debug APK
./gradlew assembleRelease   # release APK, output name MessWise.apk
```

If Gradle cannot find Java, point `JAVA_HOME` at Android Studio's bundled JDK.

---

## Publishing an update

Installed apps check `GET /api/v1/app/version` on the API. To ship a new version:

1. Raise `versionCode` (and `versionName`) in `app/build.gradle`.
2. Build and sign the release APK, and host it at a direct HTTPS link.
3. On the API host, set `APP_LATEST_VERSION_CODE` to the new `versionCode` and `APP_APK_URL` to the APK link. Optionally set `APP_UPDATE_MESSAGE`.
4. Raise `APP_MIN_VERSION_CODE` only if older versions must update before they can be used.

Use a direct `.apk` link. A web page link cannot be installed from inside the app.

---

## Project structure

```text
app/src/main/java/com/srtech/messwise/
├── MainActivity.kt      # Entry point, theme, saved navigation state
├── AppState.kt          # Session, navigation stack, shared state
├── data/                # API client, models, session storage
├── update/              # APK update check and install
├── util/                # Formatting helpers
└── ui/
    ├── theme/           # Palette, typography, shapes
    ├── components/      # Shared buttons, fields, sheets, dialogs, list rows
    ├── icons/           # Icon set
    ├── shell/           # Top bar, switchers, account and invitation sheets
    ├── auth/            # Sign in, register, forgot password
    ├── home/            # Mess list and invitations
    ├── mess/            # Home, Funds, Meals, Members and Summary pages
    └── update/          # Update prompt
```

---

## Website

The marketing site in `docs/` is deployed with Firebase Hosting:

| Page | URL |
| --- | --- |
| Home | [mess-wise.web.app](https://mess-wise.web.app) |
| Privacy | [mess-wise.web.app/privacy.html](https://mess-wise.web.app/privacy.html) |
| Terms | [mess-wise.web.app/terms.html](https://mess-wise.web.app/terms.html) |
| Contact | [mess-wise.web.app/contact.html](https://mess-wise.web.app/contact.html) |

```bash
firebase deploy --only hosting
```

---

## Contact and security

- **General inquiries:** [srtechfly85@gmail.com](mailto:srtechfly85@gmail.com) or the [contact form](https://mess-wise.web.app/contact.html)
- **Security issues:** see [SECURITY.md](SECURITY.md). Please do not open public issues for security reports.

## License

Copyright (c) 2026 **SR Tech**. All rights reserved.
Unauthorized copying, distribution, or modification of this project is strictly prohibited. See [LICENSE](LICENSE) for full details.

---

Built for students by **SR Tech**.
