# Installation

This guide takes you from an empty machine to the app running on a phone or an emulator.

To install the app without building it, skip this guide: download the APK from the [Releases page](https://github.com/sarahtoad/campus-space/releases) on an Android phone, open it, and allow the installation when Android asks.

```mermaid
flowchart LR
    A["1. Install<br/>the tools"] --> B["2. Get<br/>the code"] --> C["3. Build"] --> D["4. Run"]
```

## 1. What you need

| Tool | Version | Why |
|---|---|---|
| **JDK** | 17 exactly | Gradle 8.0 does not run on JDK 21 or newer |
| **Android Studio** | Flamingo (2022.2.1) or newer | Editor, SDK manager and emulator |
| **Android SDK Platform** | 33 | The app is compiled against Android 13 |
| **A device** | Android 7.0 or newer | An emulator or a phone with USB debugging |

You do not install Gradle yourself. The project downloads the right version on the first build.

## 2. Option A: Android Studio (recommended)

1. Clone the repository.

   ```bash
   git clone https://github.com/sarahtoad/campus-space.git
   ```

2. In Android Studio, choose **File > Open** and select the `campus-space` folder.
3. Set the Gradle JDK to 17: **Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK**.
4. Wait for the Gradle sync to finish. The first sync downloads Gradle and the libraries, which takes a few minutes.
5. Choose a device in the toolbar and press **Run**.

## 3. Option B: command line

### Windows (PowerShell)

```powershell
# Tell the build where the JDK and the SDK are (adapt both paths)
$env:JAVA_HOME    = "C:\Path\To\jdk-17"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"

git clone https://github.com/sarahtoad/campus-space.git
cd campus-space

.\gradlew.bat assembleDebug     # build the app
.\gradlew.bat installDebug      # install it on the connected device
```

### macOS and Linux

```bash
# Tell the build where the JDK and the SDK are (adapt both paths)
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=$HOME/Android/Sdk      # macOS: $HOME/Library/Android/sdk

git clone https://github.com/sarahtoad/campus-space.git
cd campus-space

./gradlew assembleDebug     # build the app
./gradlew installDebug      # install it on the connected device
```

The built app is written to `app/build/outputs/apk/debug/app-debug.apk`.

## 4. Sign in

Open **CampusSpace** on the device. The accounts that work depend on how the app was built.

| Mode | When | Who can sign in |
|---|---|---|
| **Online** | The app is built with `app/google-services.json`, as the released APK is | The accounts registered in Firebase. Their passwords are not in the code: the project administrator hands them out. |
| **Local demo** | The app is built without that file | The three demo accounts below, listed on the login screen. Data stays on the phone. |

| Role | Username | Password (local demo only) |
|---|---|---|
| Admin | `admin` | `admin123` |
| Teacher | `prof.smith` | `teacher123` |
| Club | `Open Source` | `club123` |

The accounts reserved for testing, and the scenarios to run, are in [TESTING.md](TESTING.md).

## 5. Online mode

Sign-in, bookings and messages go through a Firebase project. The app finds that project in one file: `app/google-services.json`.

| Your copy | Result |
|---|---|
| The file is in `app/` | Online mode. Users sign in with their Firebase account. |
| The file is missing | Local demo mode. The app builds and runs with demo accounts and local data only. |

To turn the online mode on, copy the file into `app/` and build again. A teammate can send it, or you can download it from the Firebase console (**Project settings**, **Your apps**).

### Using a Firebase project of your own

1. In the Firebase console, add an Android app with the package name `com.example.myapplication` and download its `google-services.json` into `app/`.
2. Create a Firestore database.
3. Run `firebase deploy --only firestore:rules,auth` from the project folder. The command publishes the security rules and turns on email and password sign-in.
4. Create the accounts, as described below.

### Creating an account

The administrator, the clubs and the teachers known in advance each need two entries in the Firebase console.

| Where | What to create |
|---|---|
| **Authentication > Users > Add user** | Email: the identifier in lower case, spaces replaced by dots, followed by `@<project-id>.firebaseapp.com` (`Open Source` becomes `open.source@<project-id>.firebaseapp.com`). Password: your choice. |
| **Firestore > `users` collection** | A document whose ID is the user's UID, with the text fields `username`, `fullName`, `role` (`ADMIN`, `TEACHER` or `CLUB`), `department`, `email` and `title`. |

A new teacher does not need this: they request an account in the app and the administrator approves it.

To change a password, open **Authentication > Users**, then **Reset password** in the menu of the account.

## 6. Troubleshooting

| What you see | Cause | Fix |
|---|---|---|
| Gradle looks for a file under `C:/Users/hp/...` | Your copy is older than the wrapper fix | Pull the latest `main` |
| `Unsupported class file major version` | Gradle is running on JDK 21 or newer | Select JDK 17 (step 3 of Option A, or `JAVA_HOME`) |
| A message that a JDK, not a JRE, is required | Only a Java runtime is installed | Install JDK 17 and point `JAVA_HOME` to it |
| `SDK location not found` | The build cannot find the Android SDK | Set `ANDROID_HOME`, or open the project once in Android Studio |
| Licences have not been accepted | The SDK packages need their licence accepted | Install the packages from the Android Studio SDK Manager |
| `installDebug` finds no device | No emulator is running and no phone is connected | Start an emulator, or enable USB debugging on the phone |
| A booking made on one phone does not reach the others | `app/google-services.json` is missing, or a phone has no internet | Check step 5 and the connection, then build again |
| Sign-in answers `No connection` | The phone has no internet access; online accounts are checked by Firebase | Reconnect the phone and try again |
| A demo password is refused | The app is in online mode, where the demo accounts do not exist | Use an online account, or build without `app/google-services.json` |

## Verified setup

The build and the launch were last checked on 2026-12-20 with this setup.

| Component | Version |
|---|---|
| Operating system | Windows 11 |
| JDK | Temurin 17.0.21 |
| Gradle | 8.0 (through the wrapper) |
| Android SDK | Platform 33, Build-Tools 30.0.3 |
| Device | Emulator, Pixel 5, Android 13 (API 33) |

The first build took about three minutes, most of it downloads.
