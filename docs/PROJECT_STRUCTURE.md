# Project structure

This document shows where everything is, and what each source file contains.

## 1. Folder tree

A box inside another box is a folder inside another folder.

```mermaid
flowchart TB
    subgraph ROOT["campus-space/"]
        direction TB
        subgraph APP["app/ · the Android app"]
            direction TB
            subgraph MAIN["src/main/ · the app itself"]
                direction LR
                MA["MainActivity.kt<br/>entry point"]
                DATA["data/<br/>models, rules, database"]
                UI["ui/<br/>screens"]
                RES["res/<br/>icons, colours, strings"]
            end
            subgraph TESTS["Tests"]
                direction LR
                TEST["src/test/<br/>run on the computer"]
                ATEST["src/androidTest/<br/>run on a device"]
            end
        end
        subgraph OTHER["Around the app"]
            direction LR
            DOCS["docs/<br/>documentation"]
            GRADLE["Gradle files<br/>build configuration"]
        end
    end
```

All Kotlin code lives under `app/src/main/java/com/example/myapplication/`.

## 2. Where the code is

The project has 19 Kotlin files and 5,331 lines. Almost two thirds of them are screens.

```mermaid
pie showData
    title Lines of Kotlin by area
    "Screens (ui/)" : 3479
    "Data (data/)" : 1218
    "Entry point (MainActivity)" : 259
    "Tests" : 211
    "Theme (ui/theme/)" : 164
```

## 3. How the files work together

```mermaid
flowchart TD
    MA["MainActivity.kt"]
    SC["Screens<br/>ui/*.kt"]
    CC["CommonComponents.kt<br/>shared badges and cards"]
    REPO["UniversityRepository.kt"]
    DBH["CampusDatabaseHelper.kt"]
    MOD["Models.kt<br/>used by every file"]

    MA -->|"shows"| SC
    SC -->|"reuse"| CC
    MA -->|"reads lists, sends actions"| REPO
    SC -->|"sign-in check"| REPO
    REPO -->|"saves and loads"| DBH
    REPO -.-> MOD
    DBH -.-> MOD
    SC -.-> MOD
```

## 4. File by file

Each diagram shows the file on the left and what it contains on the right.

### Entry point

#### `MainActivity.kt` · 259 lines

The only activity of the app. It decides which screen is on display.

```mermaid
flowchart LR
    F(["MainActivity.kt"])
    F --> A["AppTab<br/>the 4 tabs of the bottom bar"]
    F --> B["Session<br/>who is signed in, which tab is open"]
    F --> C["Login screen or the 4 tabs"]
    F --> D["Booking dialog"]
    F --> E["performLogout()"]
    F --> G["Admin badge<br/>pending bookings + pending users"]
```

Open this file to add a tab, change the tab order or change what happens after sign-in.

### Data layer (`data/`)

#### `Models.kt` · 68 lines

The vocabulary of the app: the kinds of objects every other file uses.

```mermaid
flowchart LR
    F(["Models.kt"])
    F --> E["3 lists of fixed values"]
    F --> D["5 data objects"]
    E --> E1["UserRole<br/>Teacher, Club, Admin"]
    E --> E2["RoomType<br/>Amphi, Room, Lab"]
    E --> E3["ReservationStatus<br/>Pending, Approved, Rejected"]
    D --> D1["Room"]
    D --> D2["Reservation"]
    D --> D3["ChatMessage"]
    D --> D4["UserAccount (+ isApproved)"]
    D --> D5["AuthResult"]
```

Open this file to add a field to a room, a booking, a message or an account.

#### `UniversityRepository.kt` · 639 lines

The centre of the app. It holds the current data, applies the rules, and syncs with Cloud Firestore.

```mermaid
flowchart LR
    F(["UniversityRepository.kt"])
    F --> S["Starting data"]
    F --> L["Live lists (StateFlow)"]
    F --> R["Rules & Sync"]
    S --> S1["7 demo accounts"]
    S --> S2["53 rooms"]
    S --> S3["3 bookings, 3 messages"]
    L --> L1["rooms"]
    L --> L2["reservations"]
    L --> L3["messages"]
    L --> L4["pendingUsers"]
    R --> R1["authenticate()<br/>registerAccount()"]
    R --> R2["approveUserAccount()<br/>rejectUserAccount()"]
    R --> R3["requestReservation()<br/>updateReservationStatus()"]
    R --> R4["sendMessage()"]
    R --> R5["isRoomBookedAt()<br/>getBookedSlotsForDate()"]
    R --> R6["setupFirestoreRealtimeSync()"]
```

Open this file to change a rule, a demo account, Firestore sync, or the list of rooms.

#### `CampusDatabaseHelper.kt` · 511 lines

Everything that touches SQLite: creating/migrating the tables and reading or writing rows.

```mermaid
flowchart LR
    F(["CampusDatabaseHelper.kt"])
    F --> C["Setup & Migration"]
    F --> R["Read"]
    F --> W["Write"]
    C --> C1["onCreate()<br/>creates the 4 tables"]
    C --> C2["seedDatabase()<br/>inserts the starting data"]
    C --> C3["onUpgrade() / onOpen()<br/>ensureColumnsExist(), syncSeededRooms()"]
    R --> R1["findUser() / getAllUsers()"]
    R --> R2["getAllRooms()"]
    R --> R3["getAllReservations()"]
    R --> R4["getAllMessages()"]
    W --> W1["insertUser()<br/>updateUserApproval()<br/>deleteUser()"]
    W --> W2["insertReservation()<br/>updateReservationStatus()"]
    W --> W3["insertMessage()"]
```

Open this file to add a column or a table. Raise `DATABASE_VERSION` (currently `6`) when the schema changes.

### Screens (`ui/`)

#### `LoginScreen.kt` · 714 lines

The first screen: choose a role, sign in, or request a new Teacher/Club account.

```mermaid
flowchart LR
    F(["LoginScreen.kt"])
    F --> A["LoginScreen<br/>role choice, sign-in & registration form"]
    F --> B["RoleSelectionChip<br/>one role button"]
    F --> C["DemoAccountRow<br/>one demo account, tap to fill"]
```

#### `SpectateurScreen.kt` · 1,056 lines

The **Spaces** tab: the list of rooms with search and filters. It is the largest file of the project.

```mermaid
flowchart LR
    F(["SpectateurScreen.kt"])
    F --> A["SpectateurScreen<br/>search, filters and room list"]
    F --> B["CustomDatePickerDialog<br/>choose a date"]
    F --> C["EnhancedRoomCard<br/>one room and its 4 time slots"]
    A --> A1["Filters: date, time slot,<br/>type, department, room"]
    A --> A2["Switch: available only"]
```

#### `ReservationDialog.kt` · 210 lines

The window that opens when a teacher or a club requests a room.

```mermaid
flowchart LR
    F(["ReservationDialog.kt"])
    F --> A["ReservationDialog"]
    A --> A1["Date"]
    A --> A2["Time slot"]
    A --> A3["Purpose"]
    A --> A4["Submit"]
```

#### `TeacherDashboardScreen.kt` · 289 lines

The **Bookings** tab of teachers and clubs: their own requests and the status of each.

```mermaid
flowchart LR
    F(["TeacherDashboardScreen.kt"])
    F --> A["TeacherDashboardScreen<br/>counters, status filter, list"]
    F --> B["UserReservationCard<br/>one request"]
```

#### `AdminDashboardScreen.kt` · 425 lines

The **Approvals** tab of the administrator: pending account registrations and every booking request, each with Approve and Reject buttons.

```mermaid
flowchart LR
    F(["AdminDashboardScreen.kt"])
    F --> A["AdminDashboardScreen<br/>counters, pending accounts, status filter, list"]
    F --> B["AdminReservationCard<br/>one request with Approve and Reject"]
    F --> C["AdminPendingUserCard<br/>one pending user with Approve and Reject"]
```

#### `ChatScreen.kt` · 198 lines

The **Messages** tab: one chat room shared by all roles.

```mermaid
flowchart LR
    F(["ChatScreen.kt"])
    F --> A["ChatScreen<br/>message list and text box"]
    F --> B["ChatBubble<br/>one message"]
```

#### `ProfileScreen.kt` · 385 lines

The **Profile** tab: account details, counters, permissions and the sign-out button.

```mermaid
flowchart LR
    F(["ProfileScreen.kt"])
    F --> A["ProfileScreen<br/>account, counters, sign out"]
    F --> B["ProfileInfoRow<br/>one line of account detail"]
    F --> C["PermissionItem<br/>one permission line"]
```

#### `CommonComponents.kt` · 202 lines

Small visual pieces reused by several screens.

```mermaid
flowchart LR
    F(["CommonComponents.kt"])
    F --> A["StatusBadge<br/>Pending, Approved, Rejected"]
    F --> B["AvailabilityBadge<br/>Available or Occupied"]
    F --> C["RoleBadge<br/>Teacher, Club, Admin"]
    F --> D["MetricCard<br/>a number with a title"]
    F --> E["UserAvatar<br/>initials in a circle"]
```

### Theme (`ui/theme/`)

Three short files that define the look of the app.

```mermaid
flowchart LR
    T(["ui/theme/"])
    T --> A["Color.kt · 23 lines<br/>the colour palette"]
    T --> B["Type.kt · 52 lines<br/>fonts and text sizes"]
    T --> C["Theme.kt · 89 lines<br/>MyApplicationTheme, light and dark"]
```

### Tests

```mermaid
flowchart LR
    T(["Tests"])
    T --> U["src/test/<br/>run on the computer"]
    T --> D["src/androidTest/<br/>run on a device"]
    U --> U1["UniversityRepositoryTest.kt · 80 lines<br/>rooms, sign-in, booking, chat"]
    U --> U2["ExampleUnitTest.kt · 16 lines<br/>template test"]
    D --> D1["CampusDatabaseHelperTest.kt · 92 lines<br/>starting data, booking, message"]
    D --> D2["ExampleInstrumentedTest.kt · 23 lines<br/>template test"]
```

## 5. Configuration files

| File | Role |
|---|---|
| `settings.gradle` | Lists the modules (only `app`) and the library repositories |
| `build.gradle` | Versions of the Android and Kotlin plugins |
| `app/build.gradle` | App identifier, Android versions and libraries |
| `gradle.properties` | Build options, such as memory |
| `gradle/wrapper/gradle-wrapper.properties` | The Gradle version the project downloads |
| `app/src/main/AndroidManifest.xml` | Declares the app and its single activity |
| `app/src/main/res/values/` | App name, colours and base theme |
| `app/proguard-rules.pro` | Code shrinking rules, not used yet |
| `.idea/` | Shared Android Studio settings |

## 6. Where do I change what?

| I want to | Open |
|---|---|
| Change what a screen looks like | The matching file in `ui/` |
| Add or remove a tab | `MainActivity.kt` |
| Change a booking rule | `data/UniversityRepository.kt` |
| Add a room or a demo account | `data/UniversityRepository.kt` |
| Add a column or a table | `data/CampusDatabaseHelper.kt` and `data/Models.kt` |
| Change a colour or a font | `ui/theme/` |
| Add a library | `app/build.gradle` |
