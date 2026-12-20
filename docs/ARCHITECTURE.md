# Architecture

This document explains how CampusSpace works, one diagram at a time.

## 1. The three layers

The app is a single Android module with one activity. The code is split into three layers, and each layer only talks to the one below it. The repository also keeps an online copy up to date, so that every phone shows the same bookings and messages.

```mermaid
flowchart TD
    S["1. Interface<br/>the screens"]
    R["2. Repository<br/>rules and current data"]
    H["3. Database helper<br/>SQL reads and writes"]
    F[("campus_space.db<br/>SQLite file on the phone")]
    C[("Cloud Firestore<br/>online copy shared by all phones")]

    S -->|"asks for an action"| R
    R -->|"saves and loads"| H
    H --> F
    R <-->|"sends and receives changes"| C
    R -.->|"sends fresh data"| S
```

| Layer | Role | Main files |
|---|---|---|
| **1. Interface** | Draws the screens and reacts to taps | `MainActivity.kt`, `ui/*.kt` |
| **2. Repository** | Applies the rules and keeps the current lists of rooms, bookings and messages | `data/UniversityRepository.kt` |
| **3. Database helper** | Stores everything in four SQLite tables | `data/CampusDatabaseHelper.kt` |
| **Cloud sync** | Signs users in, sends bookings and messages online and receives the changes made on other phones | `data/CloudSync.kt` |

## 2. What happens when a user acts

Every action follows the same path. The example is a teacher who requests a room.

```mermaid
sequenceDiagram
    actor Teacher
    participant Screen as Screen
    participant Repo as Repository
    participant DB as Database

    Teacher->>Screen: Sends a booking request
    Screen->>Repo: requestReservation()
    Repo->>DB: Save the booking
    Repo->>DB: Load all bookings
    Repo-->>Screen: New list of bookings
    Screen-->>Teacher: Booking shown as "Pending"
```

The screens never read the database themselves. They display the lists that the repository publishes, and they redraw when a list changes.

## 3. Navigation

After sign-in, the app shows a bottom bar: four tabs for teachers and clubs, five for the administrator. The first tab depends on the role.

```mermaid
flowchart TD
    L["Login screen"] --> Q{"Which role?"}
    Q -->|"Teacher or Club"| T["Spaces · Bookings · Messages · Profile"]
    Q -->|"Admin"| A["Approvals · Accounts · Spaces · Messages · Profile"]
    T --> O["Sign out (Profile tab)"]
    A --> O
    O --> L
```

| Tab | Screen | Teacher and Club | Admin |
|---|---|---|---|
| **Spaces** | `SpectateurScreen` | Browse rooms and request a booking | Browse rooms |
| **Bookings** / **Approvals** | `TeacherDashboardScreen` / `AdminDashboardScreen` | Follow their own requests | Approve or reject every request |
| **Accounts** | `AccountRequestsScreen` | Not shown | Approve or reject the teachers' account requests |
| **Messages** | `ChatScreen` | Shared chat room | Shared chat room |
| **Profile** | `ProfileScreen` | Account details, sign out | Account details, sign out |

## 4. Life of a booking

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

Three rules protect a slot:

| Rule | Effect |
|---|---|
| Several requests, one approval | Teachers and clubs can all request the same room and slot. The administrator can approve one of them; the others can then only be rejected. |
| An approved slot is closed | Nobody can send a new request for a room and slot that already has an approved booking. |
| The clock decides | A room is shown as occupied only while an approved booking is running. When the slot ends, the room is free again. A slot that has ended can no longer be requested. |

## 5. Teacher accounts

Clubs and the administrator use accounts created by the organisation. A teacher can also ask for an account from the login screen. The account works only after the administrator has approved the request.

```mermaid
sequenceDiagram
    actor Teacher
    participant F as Firebase
    actor Admin

    Teacher->>F: Request: username, name, email, password
    F-->>Admin: New request in the Accounts tab
    Admin->>F: Approve
    Teacher->>F: Sign in
    F-->>Teacher: Access granted
```

| Request status | What the teacher sees at sign-in |
|---|---|
| `PENDING` | A message: the request is waiting for the administrator |
| `APPROVED` | The app opens |
| `REJECTED` | A message: the request was refused |

The password is kept by Firebase Authentication. It is never written to the database, and the administrator never sees it.

## 6. Database

The database is the file `campus_space.db`, created on the phone at first launch. It has four tables.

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
| `users` | Demo accounts, used only in local demo mode | 7 demo accounts |
| `rooms` | Rooms that can be booked | 53 rooms in 10 buildings |
| `reservations` | Booking requests and their status | 3 sample bookings |
| `messages` | Chat messages | 3 sample messages |

Only `reservations.room_id` is a real foreign key. The `user_id` and `sender_id` columns hold a username, but the database does not enforce the link.

## 7. Real-time sync

Bookings and messages are shared between phones through Cloud Firestore. The local SQLite file stays the place the screens read from; the online copy keeps every phone's file identical.

```mermaid
sequenceDiagram
    participant A as Phone A (teacher)
    participant C as Cloud Firestore
    participant B as Phone B (admin)

    A->>A: Save the booking in SQLite
    A->>C: Send the booking
    C-->>B: New booking
    B->>B: Copy it into SQLite and refresh the screen
```

| Data | Shared online? |
|---|:-:|
| Bookings (`reservations`) | Yes |
| Messages (`messages`) | Yes |
| Rooms | No, the same list is built into every copy of the app |
| Teacher account requests (`accountRequests`) | Yes, without the password |
| Profiles of the accounts created by the organisation (`users`) | Yes, read-only for the app. Passwords stay in Firebase Authentication. |

- **Signing in needs the network.** Once signed in, the app keeps working without it, and changes are sent when the connection returns.
- **First contact** with the server: a phone uploads the rows that only it has, then mirrors the online copy.
- **Without `app/google-services.json`**, the app runs in local demo mode: demo accounts, local data only.

## 8. Security

Online, nothing can be read or written without signing in. Firebase Authentication checks the identifier and the password. The security rules in `firestore.rules` then decide, on the server, what the signed-in user may do.

```mermaid
flowchart LR
    U["User<br/>identifier and password"] --> A["Firebase Authentication<br/>checks the password"]
    A --> R["Security rules<br/>check the role"]
    R -->|"allowed"| D[("Cloud Firestore")]
    R -->|"refused"| X["Request rejected"]
```

| Who | Bookings | Messages | Account requests |
|---|---|---|---|
| **Not signed in** | No access | No access | No access |
| **Teacher or club** | Read all. Request in their own name, as Pending. | Read all. Post in their own name. | Their own request only |
| **Administrator** | Read all. Approve or reject. | Read all. Post in their own name. | Read all. Approve or reject. |

| Point | How it works |
|---|---|
| **Role** | It comes from the server: a `users` document for an account created by the organisation, or an approved `accountRequests` document for a teacher who asked for an account. The app cannot write a `users` document, and only the administrator changes the status of a request. |
| **Sign-in address** | Firebase signs in with an email, so the app builds one from the identifier: `<identifier>@<project-id>.firebaseapp.com`. The email typed in an account request is contact information only. |
| **Passwords** | Held by Firebase Authentication. None is stored in the online database, and no online password is in the app or in this repository. |
| **Deletion** | Nobody can delete a booking, a message or an account request from the app. A message cannot be edited. |
| **Local demo mode** | Built without `app/google-services.json`, the app has no online access at all. Its three demo accounts are checked on the phone. |

## 9. Technical choices

| Topic | Choice |
|---|---|
| Screens | Jetpack Compose with Material 3, no XML layouts |
| Navigation | One variable in `MainActivity` holds the selected tab; no navigation library is used |
| Shared data | Three `StateFlow` lists in `UniversityRepository`, observed by the screens |
| Storage | `SQLiteOpenHelper`, schema version 5 |
| Session | Kept in memory in `MainActivity` |
| Network | Cloud Firestore for bookings, messages and account requests; the app still works offline |
| Sign-in | Firebase Authentication (email and password) online; checked on the phone in local demo mode |
| Access control | Security rules by role, in `firestore.rules` |

## 10. Known limitations

| Limitation | Where it comes from |
|---|---|
| Signing in needs internet | Online, identities are checked by Firebase Authentication |
| A password cannot be changed or reset from the app | The sign-in address is built from the identifier, so Firebase cannot email a reset link. The administrator resets passwords in the Firebase console. |
| Anyone who has the app can send account requests | Requests are open by design, and Firebase App Check is not enabled, so automated requests are not blocked |
| Club and administrator accounts are created in the Firebase console | The app has no screen to manage accounts or rooms |
| Rooms are not shared between phones | The same list is built into every copy of the app |
| Two administrators approving at the same second could both succeed | The one-approval rule is checked on the phone, not on the server |
| The local demo mode stores its demo passwords as plain text | `users.password_hash` holds the password itself. These passwords do not exist online. |
| The released APK is a debug build | No release signing key is configured |
| The online data is hosted in the United States (`nam5`) | The location was set when the database was created and cannot be changed |
| The sample bookings are dated 2023 | Starting data written in the code |
| Rotating the phone signs the user out | The session is not saved across screen rotations |
| A schema upgrade erases all data | `onUpgrade` drops and recreates the tables |
| The Navigation library is declared but unused | `app/build.gradle` |
