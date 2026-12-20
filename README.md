# CampusSpace

CampusSpace is an Android app for booking university rooms. Teachers and student clubs can request an account, request a room for a time slot, and coordinate in a shared chat, while an administrator approves or rejects accounts and booking requests.

| Topic | Detail |
|---|---|
| **Platform** | Android 7.0 or newer (API 24+) |
| **Language** | Kotlin 1.8 |
| **Interface** | Jetpack Compose, Material 3 |
| **Storage** | Local SQLite (`campus_space.db`, v6) with optional Cloud Firestore real-time sync |
| **Build** | Gradle 8.0, Android Gradle Plugin 8.0.2, JDK 17 |

## What each role can do

| Role | Create account | Browse rooms | Request a booking | Approve accounts & bookings | Messages |
|---|:-:|:-:|:-:|:-:|:-:|
| **Teacher** | Yes (needs Admin approval) | Yes | Yes | No | Yes |
| **Club** | Yes (needs Admin approval) | Yes | Yes | No | Yes |
| **Admin** | No | Yes | No | Yes | Yes |

## Quick start

1. Install **Android Studio** and **JDK 17**.
2. Clone the repository and open the folder in Android Studio.
3. Press **Run**.

The full guide, including the command-line route and a troubleshooting table, is in [docs/INSTALLATION.md](docs/INSTALLATION.md).

## Demo accounts

The login screen lists these accounts. Tap one to fill in the form.

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Teacher | `prof.smith` | `teacher123` |
| Club | `Open Source` | `club123` |

## How it works

The app has three layers, plus optional real-time synchronization with Cloud Firestore.

```mermaid
flowchart TD
    UI["Screens<br/>what the user sees"]
    REPO["Repository<br/>rules and current data"]
    DB["Database helper<br/>reads and writes"]
    FILE[("SQLite file<br/>on the phone")]
    FS[("Cloud Firestore<br/>optional real-time sync")]

    UI --> REPO --> DB --> FILE
    REPO <-->|"when Firebase is configured"| FS
```

More diagrams (navigation, account approval, booking lifecycle, database tables) are in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Repository layout

```text
campus-space/
├── app/
│   ├── build.gradle              App settings and libraries
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/myapplication/
│       │   │   ├── MainActivity.kt      Entry point, session, bottom bar
│       │   │   ├── data/                Models, rules, database
│       │   │   └── ui/                  Screens and visual components
│       │   └── res/                     Icons, colours, strings
│       ├── test/                        Tests that run on the computer
│       └── androidTest/                 Tests that run on a device
├── docs/                         Project documentation
├── gradle/wrapper/               Pinned Gradle version
├── build.gradle                  Plugin versions
└── settings.gradle               Module list
```

A diagram for every source file is in [docs/PROJECT_STRUCTURE.md](docs/PROJECT_STRUCTURE.md).

## Documentation

| Document | Read it when you want to |
|---|---|
| [Installation](docs/INSTALLATION.md) | Build and run the app on your machine |
| [Architecture](docs/ARCHITECTURE.md) | Understand how the app works |
| [Project structure](docs/PROJECT_STRUCTURE.md) | Find which file to open |

## Tests

| Command | What it runs | Needs a device |
|---|---|:-:|
| `gradlew testDebugUnitTest` | 5 tests, 4 of them on the repository rules | No |
| `gradlew connectedDebugAndroidTest` | 4 tests, 3 of them on the SQLite database | Yes |
