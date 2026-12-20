# CampusSpace

CampusSpace is an Android app for booking university rooms. Teachers and student clubs request a room for a time slot, and an administrator approves or rejects each request.

| Topic | Detail |
|---|---|
| **Platform** | Android 7.0 or newer (API 24+) |
| **Language** | Kotlin 1.8 |
| **Interface** | Jetpack Compose, Material 3 |
| **Storage** | SQLite on the device, shared between phones in real time through Cloud Firestore |
| **Security** | Sign-in with Firebase Authentication; access rights by role in `firestore.rules` |
| **Build** | Gradle 8.0, Android Gradle Plugin 8.0.2, JDK 17 |

## What each role can do

| Role | Browse rooms | Request a booking | Approve or reject | Messages |
|---|:-:|:-:|:-:|:-:|
| **Teacher** | Yes | Yes | No | Yes |
| **Club** | Yes | Yes | No | Yes |
| **Admin** | Yes | No | Yes | Yes |

A new teacher asks for an account from the login screen. The account works once the administrator has approved it in the **Accounts** tab. Club and administrator accounts are created by the organisation.

Several users can request the same room and time slot, but the administrator can approve only one of them. A room is shown as occupied only while an approved booking is running.

## Quick start

To install the app without building it, download the APK from the [Releases page](https://github.com/sarahtoad/campus-space/releases) on an Android phone and open it.

To build it yourself:

1. Install **Android Studio** and **JDK 17**.
2. Clone the repository and open the folder in Android Studio.
3. Press **Run**.

The full guide, including the command-line route and a troubleshooting table, is in [docs/INSTALLATION.md](docs/INSTALLATION.md).

## Accounts

The app runs in one of two modes.

| Mode | When | Who can sign in |
|---|---|---|
| **Online** | The app is built with `app/google-services.json`, as the released APK is | The accounts registered in Firebase. Their passwords are not in the code: the project administrator hands them out. |
| **Local demo** | The app is built without that file | The three demo accounts below, listed on the login screen. Data stays on the phone. |

| Role | Username | Password (local demo only) |
|---|---|---|
| Admin | `admin` | `admin123` |
| Teacher | `prof.smith` | `teacher123` |
| Club | `Open Source` | `club123` |

## How it works

The app has three layers. Each layer only talks to the one below it.

```mermaid
flowchart TD
    UI["Screens<br/>what the user sees"]
    REPO["Repository<br/>rules and current data"]
    DB["Database helper<br/>reads and writes"]
    FILE[("SQLite file<br/>on the phone")]
    CLOUD[("Cloud Firestore<br/>shared by all phones")]

    UI --> REPO --> DB --> FILE
    REPO <-->|"real-time sync"| CLOUD
```

Bookings and messages are also sent online, so every phone sees the same data within a second or two. Nothing online can be read or written without signing in, and the server checks what each role may do.

More diagrams (navigation, booking lifecycle, database tables, security) are in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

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
│       │   │   ├── data/                Models, rules, database, cloud sync
│       │   │   └── ui/                  Screens and visual components
│       │   └── res/                     Icons, colours, strings
│       ├── test/                        Tests that run on the computer
│       └── androidTest/                 Tests that run on a device
├── docs/                         Project documentation
├── gradle/wrapper/               Pinned Gradle version
├── build.gradle                  Plugin versions
├── firestore.rules               Who may read and write the online copy
└── settings.gradle               Module list
```

A diagram for every source file is in [docs/PROJECT_STRUCTURE.md](docs/PROJECT_STRUCTURE.md).

## Documentation

| Document | Read it when you want to |
|---|---|
| [Installation](docs/INSTALLATION.md) | Build and run the app on your machine |
| [Architecture](docs/ARCHITECTURE.md) | Understand how the app works |
| [Project structure](docs/PROJECT_STRUCTURE.md) | Find which file to open |
| [Testing](docs/TESTING.md) | Test the app, report a defect or prepare a hotfix |

## Tests

| Command | What it runs | Needs a device |
|---|---|:-:|
| `gradlew testDebugUnitTest` | 16 tests on sign-in, booking rules, room status and account requests | No |
| `gradlew connectedDebugAndroidTest` | 4 tests, 3 of them on the SQLite database | Yes |
