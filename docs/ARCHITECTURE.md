# Architecture

This document explains how CampusSpace works, one diagram at a time.

## 1. The three layers

The app is a single Android module with one activity. The code is split into three layers, and the repository also attempts real-time sync with Cloud Firestore when Firebase is configured.

```mermaid
flowchart TD
    S["1. Interface<br/>the screens"]
    R["2. Repository<br/>rules and current data"]
    H["3. Database helper<br/>SQL reads and writes"]
    F[("campus_space.db<br/>SQLite file on the phone")]
    FS[("Cloud Firestore<br/>users, reservations, messages")]

    S -->|"asks for an action"| R
    R -->|"saves and loads"| H
    H --> F
    R <-->|"snapshot listeners & writes"| FS
    R -.->|"sends fresh data"| S
```

| Layer | Role | Main files |
|---|---|---|
| **1. Interface** | Draws the screens and reacts to taps | `MainActivity.kt`, `ui/*.kt` |
| **2. Repository** | Applies the rules, keeps the live lists of rooms, bookings, messages and pending accounts, and syncs with Firestore | `data/UniversityRepository.kt` |
| **3. Database helper** | Stores everything in four SQLite tables | `data/CampusDatabaseHelper.kt` |

## 2. What happens when a user acts

Every action follows the same path. The example is a teacher who requests a room.

```mermaid
sequenceDiagram
    actor Teacher
    participant Screen as Screen
    participant Repo as Repository
    participant DB as Database
    participant FS as Firestore

    Teacher->>Screen: Sends a booking request
    Screen->>Repo: requestReservation()
    Repo->>DB: Save the booking
    Repo->>DB: Load all bookings
    Repo-->>Screen: New list of bookings
    Repo->>FS: Push booking (if configured)
    Screen-->>Teacher: Booking shown as "Pending"
```

The screens never read the database themselves. They display the lists that the repository publishes, and they redraw when a list changes.

## 3. Navigation

After sign-in, the app shows a bottom bar with four tabs. The first tab depends on the role.

```mermaid
flowchart TD
    L["Login screen"] --> Q{"Which role?"}
    Q -->|"Teacher or Club"| T["Spaces · Bookings · Messages · Profile"]
    Q -->|"Admin"| A["Approvals · Spaces · Messages · Profile"]
    T --> O["Sign out (Profile tab)"]
    A --> O
    O --> L
```

| Tab | Screen | Teacher and Club | Admin |
|---|---|---|---|
| **Spaces** | `SpectateurScreen` | Browse rooms and request a booking | Browse rooms |
| **Bookings** / **Approvals** | `TeacherDashboardScreen` / `AdminDashboardScreen` | Follow their own requests | Approve or reject every booking and pending account registration (badge counts both) |
| **Messages** | `ChatScreen` | Shared chat room | Shared chat room |
| **Profile** | `ProfileScreen` | Account details, sign out | Account details, sign out |

## 4. Account registration and approval

Teachers and clubs can request a new account from the login screen (**Request Access**). New accounts are saved with `isApproved = false` and cannot sign in until an administrator approves them.

```mermaid
stateDiagram-v2
    [*] --> PENDING_APPROVAL: Teacher or Club calls registerAccount()
    PENDING_APPROVAL --> APPROVED: Admin approves (approveUserAccount)
    PENDING_APPROVAL --> DELETED: Admin rejects (rejectUserAccount)
    APPROVED --> [*]: Can sign in
    DELETED --> [*]
```

## 5. Life of a booking

A booking is created as **Pending**. Only an administrator can change its status, and the decision is final.

```mermaid
stateDiagram-v2
    [*] --> PENDING: Teacher or Club sends a request
    PENDING --> APPROVED: Admin approves
    PENDING --> REJECTED: Admin rejects
    APPROVED --> [*]
    REJECTED --> [*]
```

| Status | Meaning | Does it block the time slot? |
|---|---|:-:|
| `PENDING` | Waiting for the administrator | No |
| `APPROVED` | Accepted | Yes |
| `REJECTED` | Refused | No |

A day has four fixed time slots: 08:00 - 10:00, 10:00 - 12:00, 13:00 - 15:00 and 15:00 - 17:00.

## 6. Database

The database is the file `campus_space.db` (schema version **6**), created on the phone at first launch. It has four tables.

```mermaid
erDiagram
    ROOMS ||--o{ RESERVATIONS : "is booked by"

    USERS {
        text username PK
        text password_hash
        text full_name
        text role
        text department
        text email
        text title
        int is_approved
    }
    ROOMS {
        text room_id PK
        text name
        text type
        int capacity
        text building
        text department
        int is_available
    }
    RESERVATIONS {
        text reservation_id PK
        text room_id FK
        text room_name
        text user_id
        text user_name
        text user_role
        text date
        text time_slot
        text status
        text purpose
        int created_at
    }
    MESSAGES {
        text message_id PK
        text sender_id
        text sender_name
        text text
        int timestamp
        text sender_role
    }
```

| Table | Contents | Filled at first launch with |
|---|---|---|
| `users` | Accounts | 7 demo accounts |
| `rooms` | Rooms that can be booked | 53 rooms in 10 buildings |
| `reservations` | Booking requests and their status | 3 sample bookings |
| `messages` | Chat messages | 3 sample messages |

Only `reservations.room_id` is a real foreign key. The `user_id` and `sender_id` columns hold a username, but the database does not enforce the link.

## 7. Technical choices

| Topic | Choice |
|---|---|
| Screens | Jetpack Compose with Material 3, no XML layouts |
| Navigation | One variable in `MainActivity` holds the selected tab; no navigation library is used |
| Shared data | Four `StateFlow` lists in `UniversityRepository` (`rooms`, `reservations`, `messages`, `pendingUsers`), observed by the screens |
| Local storage | `SQLiteOpenHelper`, schema version 6 (`onOpen` also ensures `users.is_approved` exists and syncs seeded rooms) |
| Cloud sync | Cloud Firestore real-time snapshot listeners and writes on `users`, `reservations`, and `messages` (wrapped in `runCatching` so the app stays usable offline or without Firebase config) |
| Session | Kept in memory in `MainActivity` |

## 8. Known limitations

| Limitation | Where it comes from |
|---|---|
| Cloud sync is inactive until Firebase is configured | `google-services.json` and the Google Services Gradle plugin are not in the repo, so Firestore calls fail silently inside `runCatching` |
| Passwords are stored as plain text | `users.password_hash` (and the Firestore `users` document) holds the password itself |
| Two bookings can be approved for the same slot | `updateReservationStatus` does not check for conflicts |
| The room list opens on 2023-11-20 | Default dates are written in the code |
| Rotating the phone signs the user out | The session is not saved across screen rotations |
| A schema upgrade erases all data | `onUpgrade` drops and recreates the tables |
| `firebase-auth-ktx` and `navigation-compose` are declared but unused | `app/build.gradle` |
