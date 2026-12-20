# Testing

This guide is for the person who tests CampusSpace and prepares the hotfixes. It says which accounts to use, what to check, and how to report or fix a defect.

```mermaid
flowchart LR
    A["1. Get<br/>the app"] --> B["2. Get<br/>the accounts"] --> C["3. Run<br/>the scenarios"] --> D["4. Report<br/>or fix"] --> E["5. Check<br/>again"]
```

## 1. What is under test

| Item | Value |
|---|---|
| **Version** | 1.0.0 |
| **App to install** | `CampusSpace-v1.0.0.apk`, from the [Releases page](https://github.com/sarahtoad/campus-space/releases) |
| **Source code** | Branch `raouf` |
| **Environment** | Online mode, Firebase project `campusspace-f8991` |
| **Devices** | Android 7.0 or newer. The real-time scenarios need two devices, for example a phone and an emulator. |

## 2. Test accounts

### Online mode

The released app runs in online mode. These five accounts are reserved for the tests.

| Account type | Identifier | Name shown in the app | Use it to test |
|---|---|---|---|
| **Admin** | `admin` | System Administrator | Approving and rejecting bookings and account requests |
| **Teacher** | `prof.smith` | Dr. Alan Smith | Booking requests. Owns a sample approved booking. |
| **Teacher** | `prof.johnson` | Dr. Sarah Johnson | Competing requests. Owns the sample pending booking. |
| **Teacher** | `prof.dupont` | Prof. Jean Dupont | A teacher who has no booking yet |
| **Club** | `Open Source` | Open Source Club | Booking requests as a club. Owns a sample approved booking. |

**The passwords are not in this repository, because the repository is public.** They are in the test access sheet, `CampusSpace-Test-Access-Sheet.pdf`, which the project owner sends privately.

| Rule | Reason |
|---|---|
| Keep the access sheet and the passwords out of the repository, the issues, the pull requests and the screenshots | Anyone can read them there |
| On the login screen, choose the account type that matches the account | A correct password with the wrong account type is refused |
| Type the password exactly as written | Passwords are case-sensitive. Identifiers are not. |
| Tell the project owner when the test campaign is over | The passwords are renewed after each campaign |

### A new teacher account

The account request scenarios need an identifier that has never been used. Choose one that starts with `test.`, for example `test.teacher1`, with any email address and a password of at least 6 characters. Use a new identifier for each run.

### Local demo mode

To work without internet or without the access sheet, build the app without `app/google-services.json` (move the file out of `app/`, then build). The login screen then lists demo accounts.

| Account type | Identifier | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Teacher | `prof.smith`, `prof.johnson`, `prof.dupont` | `teacher123` |
| Club | `Open Source`, `Quanta`, `HBC` | `club123` |

In this mode the data stays on the device. The real-time, account request and security scenarios cannot be run.

## 3. Automated tests

| Command | What it runs | Needs a device | Last result (2026-12-20) |
|---|---|:-:|---|
| `gradlew testDebugUnitTest` | 16 tests on sign-in, booking rules, room status and account requests | No | 16 passed |
| `gradlew connectedDebugAndroidTest` | 4 tests, 3 of them on the SQLite database | Yes | Not run |

Run the unit tests before and after every hotfix.

## 4. Manual scenarios

Each scenario has an identifier to quote in a defect report. Unless stated otherwise, use the online mode.

### Sign-in

| ID | Steps | Expected result |
|---|---|---|
| **S1** | Choose **Admin**, sign in as `admin` | The **Approvals** tab opens, titled "Admin Control Center" |
| **S2** | Choose **Teacher**, sign in as `prof.smith` with a wrong password | Refused: "Authentication failed: Invalid TEACHER ID or Password." |
| **S3** | Choose **Club**, sign in as `prof.smith` with the correct password | Refused, with the same kind of message as a wrong password |
| **S4** | Turn the internet off, then sign in | Refused: "No connection: signing in needs internet access." |
| **S5** | Open **Profile**, tap **Sign Out** | Back to the login screen |

### Rooms

| ID | Steps | Expected result |
|---|---|---|
| **R1** | Sign in as a teacher, open **Spaces** | Today's date is selected and 53 spaces are listed |
| **R2** | Use the search field and the time slot, type and department filters | The list narrows to the matching rooms |
| **R3** | Look at today's schedule of a room | A slot whose end time has passed is marked "Ended". After 17:00 the button reads "No slot left". |
| **R4** | Tap the date and choose **Tomorrow** | The schedule of each room is shown for that date |

### Bookings

Write a purpose that starts with `TEST` in every booking made for a test.

| ID | Steps | Expected result |
|---|---|---|
| **B1** | As `prof.dupont`, tap **Book Space** on a room, choose tomorrow and a slot, tap **Submit Request** | The request appears in **Bookings** as Pending |
| **B2** | As `Open Source`, request the same room, date and slot | A note says "1 request is already waiting for this slot. The administrator approves only one." The request is accepted as Pending. |
| **B3** | As `prof.dupont`, send the request of B1 again | Refused: "You already have a pending request for this room and time slot." |
| **B4** | As `admin`, open **Approvals** | Both requests carry the note "1 other request is waiting for this slot. Only one can be approved." |
| **B5** | Approve the request of `prof.dupont` | The other request now reads "This slot is already approved for Prof. Jean Dupont. This request can only be rejected." Its **Approve** button is off. |
| **B6** | As any teacher, open the same room for the same date | The approved slot is marked "Booked" and cannot be chosen. The other slots stay free. |
| **B7** | In the booking form, type a date in the past | The form refuses the date |
| **B8** | Between 08:00 and 17:00, approve a booking for the slot that is running | The room reads "Occupied now" until the slot ends, then "Available now" again |

### Teacher accounts

| ID | Steps | Expected result |
|---|---|---|
| **A1** | On the login screen choose **Teacher**, tap **New teacher? Request an account**, fill in the form, tap **Send Request** | "Request sent. You can sign in as soon as the administrator approves your account." |
| **A2** | Sign in with the new account straight away | Refused: "Your account request is still waiting for the administrator's approval." |
| **A3** | As `admin`, open **Accounts** | The request is listed as Pending, and the tab shows a counter |
| **A4** | Approve the request, then sign in with the new account | The app opens, and the teacher can request a booking |
| **A5** | Send a second request with another identifier, reject it as `admin`, then sign in with it | Refused: "Your account request was refused by the administrator." |
| **A6** | Send a request with the identifier `prof.smith` | Refused: "This identifier is already used. Choose another one." |
| **A7** | On the login screen choose **Club**, then **Admin** | The request link is not shown |

### Real time and messages

These scenarios need two devices, A and B.

| ID | Steps | Expected result |
|---|---|---|
| **T1** | A: a teacher sends a booking request. B: `admin` is on **Approvals**. | The request appears on B within a few seconds, without any action |
| **T2** | B: `admin` approves the request | On A, the request turns to Approved in **Bookings** |
| **T3** | A: send a message in **Messages** | The message appears on B with the sender's name and role |
| **T4** | A: once signed in, turn the internet off, send a message, turn the internet on | The message reaches B after the connection returns |

### Security

| ID | Check | Expected result |
|---|---|---|
| **X1** | Look at the login screen | No list of demo accounts is shown |
| **X2** | Sign in as `admin` with the demo password `admin123` | Refused |
| **X3** | Sign in as a teacher, then as a club | No **Approvals** tab and no **Accounts** tab |
| **X4** | Sign in with a teacher account that is still pending (scenario A2) | Refused |

What the server allows for each role is described in [ARCHITECTURE.md](ARCHITECTURE.md#8-security).

## 5. Test data

| Topic | Rule |
|---|---|
| **Naming** | Start test purposes and messages with `TEST`, and test identifiers with `test.` |
| **Clean-up** | Nothing can be deleted from the app. At the end of the campaign, the project owner removes the test data in the Firebase console. |
| **Sample data** | The three bookings dated 2023 and the three first messages are starting data, not defects |

## 6. Reporting a defect

Open an issue on GitHub with these fields.

| Field | What to write |
|---|---|
| **Title** | The scenario identifier and the problem in one line, for example "B5: Approve stays active" |
| **Version and device** | App version, phone model, Android version |
| **Account** | The identifier used. Never the password. |
| **Steps** | What you did, one action per line |
| **Expected** | What should have happened |
| **Actual** | What happened, with a screenshot that shows no password |
| **Severity** | See the table below |

| Severity | Meaning |
|---|---|
| **Blocking** | A main feature cannot be used, data is lost, or a role can do something it should not |
| **Major** | A feature gives a wrong result, but a workaround exists |
| **Minor** | Display or wording problem |

Before reporting, read the [known limitations](ARCHITECTURE.md#10-known-limitations): they are documented choices, not defects.

## 7. Hotfix workflow

```mermaid
flowchart LR
    A["Branch<br/>from raouf"] --> B["Fix and<br/>add a test"] --> C["Run the<br/>unit tests"] --> D["Pull request<br/>to raouf"] --> E["Run the scenario<br/>again"]
```

```bash
git fetch origin
git checkout -b hotfix/short-name origin/raouf

# after the fix
./gradlew testDebugUnitTest
git push -u origin hotfix/short-name
```

Checklist before opening the pull request:

| Check | Done when |
|---|---|
| **Unit tests** | `gradlew testDebugUnitTest` passes |
| **Scenario** | The failing scenario now gives the expected result on a device |
| **Secrets** | The commit contains no password and no access sheet |
| **Documentation** | Updated when the behaviour or a message changed |
