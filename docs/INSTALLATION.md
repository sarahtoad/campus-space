# Installation

This guide takes you from an empty machine to the app running on a phone or an emulator.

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

Open **My Application** on the device (the launcher name has not been changed yet). You can sign in with a demo account, or tap **Don't have an account? Request Access** (for Teacher or Club) to register a new account that an Admin approves from the **Approvals** tab.

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Teacher | `prof.smith` | `teacher123` |
| Club | `Open Source` | `club123` |

### Optional: enable online Cloud Firestore sync

The repository includes `firebase-firestore-ktx` sync code in `UniversityRepository.kt`, wrapped in `runCatching` so the app falls back to local SQLite automatically. To enable multi-device real-time sync:

1. Create a Firebase project with **Cloud Firestore** enabled (`users`, `reservations`, and `messages` collections).
2. Download `google-services.json` into `app/`.
3. Add and apply the `com.google.gms.google-services` plugin in `build.gradle` and `app/build.gradle`.

## 5. Troubleshooting

| What you see | Cause | Fix |
|---|---|---|
| Gradle looks for a file under `C:/Users/hp/...` | `gradle/wrapper/gradle-wrapper.properties` currently points to a local machine path | Replace `distributionUrl` with `https\://services.gradle.org/distributions/gradle-8.0-bin.zip` |
| `Unsupported class file major version` | Gradle is running on JDK 21 or newer | Select JDK 17 (step 3 of Option A, or `JAVA_HOME`) |
| A message that a JDK, not a JRE, is required | Only a Java runtime is installed | Install JDK 17 and point `JAVA_HOME` to it |
| `SDK location not found` | The build cannot find the Android SDK | Set `ANDROID_HOME`, or open the project once in Android Studio |
| Licences have not been accepted | The SDK packages need their licence accepted | Install the packages from the Android Studio SDK Manager |
| `installDebug` finds no device | No emulator is running and no phone is connected | Start an emulator, or enable USB debugging on the phone |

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
