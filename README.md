# Charge Monitor Pro — Cloud-build-ready Android project

**Version:** 1.0.0  
**Package:** `com.pramod.chargemonitor`  
**Minimum Android:** 8.0 (API 26)  
**Compile / target SDK:** 35  
**Monitoring:** Foreground only  
**Appearance:** Dark AMOLED-style

## Build an APK without installing Android Studio

This project includes a GitHub Actions workflow. GitHub's hosted runner performs the Android build; your PC does not need Android Studio, Gradle, or the Android SDK.

### One-time setup

1. Sign in to GitHub or create a free account at https://github.com.
2. Create a new repository, for example `charge-monitor-pro`. For a personal project, a private repository is fine.
3. Upload the **contents** of this project folder to the repository's `main` branch. Make sure the `.github/workflows/android-apk.yml` file is included. The repository root must contain `settings.gradle`, `build.gradle`, `app/`, and `.github/`.
4. Open the repository on GitHub and select the **Actions** tab.
5. If GitHub asks, enable Actions for the repository.
6. The workflow named **Build Charge Monitor Pro APK** should start after the upload. If it does not, open that workflow and select **Run workflow**.
7. Wait for the run to finish successfully. Open the completed run and find **Artifacts** at the bottom.
8. Download `Charge-Monitor-Pro-debug-APK.zip`, extract it, and install `app-debug.apk` on your Android phone. If Android asks, allow installation from that browser or file manager.

### What the app does

While the app is open, the dashboard refreshes Android battery readings once per second:

- Battery percentage and charging state
- Battery voltage
- Battery current, when exposed by the phone
- Calculated electrical power, when voltage and current are available
- Battery temperature and technology
- Device-reported battery condition
- Estimated time to full based on observed charge-level increases
- Percentage gained during the currently observed charging session

The app does not request internet access or upload battery data.

## Accuracy and Android limitations

- Current may be unavailable on some devices because manufacturers do not expose the sensor through Android.
- Power is calculated from reported battery voltage × current. It is not a wall-charger meter and does not include conversion losses.
- Android's standard battery health field is qualitative (for example, “Good” or “Overheating”), not a battery-capacity percentage.
- A reliable battery health percentage/design capacity is not available through the standard Android battery API on every phone. The app does not fabricate one.
- Time-to-full is an estimate. It requires measurable battery-level increases and changes with temperature, charger, usage, and charging controls.
- Foreground-only mode means polling stops when the app is paused.

## Project structure

```text
ChargeMonitorPro/
├── .github/workflows/android-apk.yml
├── app/
├── build.gradle
├── gradle.properties
└── settings.gradle
```

## Build status

This ZIP is prepared for cloud compilation. The APK is not included yet: GitHub Actions must run the workflow and produce the APK artifact. The source has not been compiled or device-tested in this environment.
