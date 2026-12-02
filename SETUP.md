# Setting up Presly

From a fresh clone to an app on your phone. About 15 minutes the first time (Gradle downloads a lot).

## 1. What you need

| Thing | Notes |
| --- | --- |
| **Android Studio** | A recent stable release. If it says the Android Gradle Plugin (8.13) is too new, update Android Studio. |
| **JDK 17** | Android Studio's bundled JDK is fine. |
| **Android SDK Platform 36** | Android Studio → *Settings → Languages & Frameworks → Android SDK*. |
| **An Android phone** | Android 8.0 (API 26) or newer, with USB debugging on. 3 GB of RAM or more is recommended. |
| **A Discord account** | Use an **alternate account** (see the warning in the README). |

Versions used: Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 1.9.23, Compose 1.7.6, compile/target SDK 36, minimum SDK 26.

## 2. Get the code

```bash
git clone https://github.com/Sandipeyy/presly.git
cd presly
```

Open the folder in Android Studio and let Gradle sync (the first sync takes a while).

If you rename or move the repository, update the links in one go:

```bash
grep -rIl "Sandipeyy/presly" . --exclude-dir=.git | xargs sed -i 's|Sandipeyy/presly|NEW-OWNER/NEW-REPO|g'
# macOS needs:  sed -i '' ...
```

The update check, About screen and privacy link all use that address.

## 3. Build

```bash
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```

The APK is in `app/build/outputs/apk/debug/`. In Android Studio you can instead press **Run ▶** on the `app` configuration. Install over USB:

```bash
adb install -r app/build/outputs/apk/debug/<the-apk>.apk
```

## 4. First run

1. Open **Presly** and go through the welcome screens.
2. **Sign in** with your Discord account when asked.
3. Pick **Custom**, **Apps**, **Media** or **Console**, fill it in and start it. A notification shows while it runs.
4. Grant what each feature needs (Android sends you to the right settings page): usage access for app detection, notification access for media,
   and "display over other apps" if the app asks.
5. Turn off battery optimisation for Presly (*Settings → Apps → Presly → Battery → Unrestricted*) so Android keeps it running.

## 5. Release builds and signing

Without a key, `release` builds are signed with the **debug** key so the project still builds. That is not suitable for sharing. Make your own key once:

```bash
keytool -genkeypair -v -keystore presly-release.jks -alias presly -keyalg RSA -keysize 4096 -validity 10000
```

Keep the `.jks` file and its passwords **out of git** (`.gitignore` blocks `*.jks`, `*.keystore` and `keystore.properties`) and back them up: if you lose the
key, people can never update the app. `app/build.gradle.kts` signs release builds with your key whenever these variables are set:

```bash
export CM_KEYSTORE_PATH=/full/path/to/presly-release.jks
export CM_KEYSTORE_PASSWORD='...'
export CM_KEY_ALIAS=presly
export CM_KEY_PASSWORD='...'
./gradlew assembleRelease
```

If you change the signing key later, people must uninstall before updating.

## Building with Codemagic

`codemagic.yaml` in the repository root defines two workflows.

1. Sign in at <https://codemagic.io> with GitHub, **Add application**, pick `Sandipeyy/presly` and choose the **codemagic.yaml** configuration.
2. **`presly-debug`** runs on every push and pull request and gives you a debug APK under **Artifacts**.
3. For **`presly-release`**, first upload your key: *Teams → your account → Code signing identities → Android keystores → Add keystore*. Upload
   `presly-release.jks`, enter its passwords and alias, and name the reference **`presly_keystore`**. Then *Start new build* and choose `presly-release`.
4. Download the APK from the build's **Artifacts** and install it.

Both workflows run on a **Mac mini M2** (`instance_type: mac_mini_m2`), which is what Codemagic's free personal plan provides. Android builds work on it. If your plan includes Linux machines you can change it to `linux_x2` in `codemagic.yaml`.

## 6. Releases and the update check

Presly asks GitHub for this repository's latest release and compares its tag with the app's version (`version-name` in `gradle/libs.versions.toml`).
The comparison reads the first two numbers, so tag releases like **`1.1`** or **`2.0`**, **without a leading `v`**. For each release:

1. Raise `version-name` and `version-code` in `gradle/libs.versions.toml`.
2. Build the signed APK.
3. Create a GitHub release whose tag matches the new `version-name`, and attach the APK.

## Troubleshooting

| Problem | Try this |
| --- | --- |
| Play Protect: "App blocked to protect your device" | Play Protect blocks apps with sensitive permissions (like notification access) installed from a browser or file manager. Install with `adb install -r <apk>` from a computer, or temporarily turn off *Scan apps* in Play Store → Play Protect. A release-signed build is less likely to be flagged. |
| `SDK location not found` | Create `local.properties` with `sdk.dir=/path/to/Android/Sdk` (Android Studio does this for you). |
| Out of memory during the build | In `gradle.properties` lower or raise `org.gradle.jvmargs=-Xmx4096m` to suit your machine. |
| `Unsupported class file major version` | Gradle is using the wrong JDK. Set *Gradle JDK* to 17 in *Settings → Build Tools → Gradle*. |
| Gradle sync fails on the plugin version | Update Android Studio. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | An APK signed with a different key is installed. Uninstall it first. |
| Profile screen says "No transformation found ... 404" | The profile was requested with an empty user ID, which means sign-in did not finish. Sign in again from the profile screen. The ID is now recovered from your token and the profile is read from Discord if the Kizzy service has no answer. |
| Presence does not appear | Check you are signed in, the presence is started, Presly is not battery-restricted, and Discord's *Activity Privacy → share my activity* is on. Look at the in-app **Logs** screen. |
| App detection shows nothing | Usage access is not granted. |
| Media presence shows nothing | Notification access is not granted, or nothing is actually playing. |
| App detection shows the app in front but no presence appears | Check the Status card on the Apps RPC screen: if Discord says Connected, the presence is sent. The image service may be down: the presence is then sent without the icon (see Logs). |
| Images do not show | The image service may be down. Try another image, or switch to Imgur with your own client ID in the settings. |

## Tests

```bash
./gradlew test
```

Some tests in `data` call live services (the Kizzy image service and GitHub), so they can fail offline.

## Where to look in the code

- Discord gateway and the presence payload: `gateway/`
- The foreground services, media listener and Quick Settings tile: `feature_rpc_base/`
- Image service address and other endpoints: `gradle.properties` (`BASE_URL`, `DISCORD_API_URL`, `GITHUB_API_URL`, `IMGUR_API_URL`)
- Launcher icon, splash screen and brand colour: `app/src/main/res` (`ic_launcher_*`, `presly_splash_*`, `presly_navy`)
