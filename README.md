# ParkView

ParkView includes a dark red-accented launch screen and bottom controls for Back, Home, Play/Pause, Search and Exit. Play/Pause targets the first video on the page. Use YouTube’s own controls if the site blocks playback.
[Download the signed test APK](https://github.com/yupthatpandadk/ParkView/raw/refs/heads/main/ParkView.apk)

## Version 0.3

* **Parked viewing** — Allow precise location while using the app. Outdoors, wait for five seconds of reliable stationary GPS speed readings and confirm you are parked. GPS cannot distinguish a traffic stop from parking. Never watch from the driver’s seat in traffic. The app checks speed locally and does not store or upload GPS readings.
* **Audio only** — Motion, missing speed or stale GPS hides video and leaves Play/Pause and Exit. Audio continuation depends on WebView and YouTube. Leaving the app pauses playback. Returning to video requires confirmation.
* **Passenger video** — Launch directly on an Android Automotive OS 13+ passenger screen. This option requires a secondary main display assigned to a passenger zone and unrestricted car UX status. If the vehicle withholds those APIs the app falls back to GPS. Use only a screen outside the driver’s view. There is no manual passenger override on shared screens.

## Compatibility

* Android 8 or later with an up-to-date WebView and internet access. Open the APK on your device, permit installation from your download app if prompted, then launch ParkView. Android Auto developer settings are separate from phone installation permissions.
* **Do not expect phone projection to work.** This prototype declares CAR_LAUNCHER and identifies itself as video. [Google's Android Auto documentation](https://developer.android.com/training/cars/parked/auto) lists only games for parked apps. Android Auto may omit ParkView entirely, even with Unknown Sources enabled.
* [Android Automotive OS](https://developer.android.com/training/cars/parked/video) supports parked video on compatible built-in systems. Installation directly on the vehicle depends on manufacturer permissions and WebView availability.
* No device or vehicle playback tests yet. YouTube may restrict WebView playback, sign-in or specific videos. External navigation is restricted. YouTube receives web requests and may store cookies. Clear app data to remove local site data.

## Build

Use Linux with JDK 17, zip, Android SDK Platform 35 and Build Tools 35.0.0. Set ANDROID_HOME, KEYSTORE (absolute path to your single-key signing keystore) and STOREPASS (matching store and key password) and run `bash build.sh`. A different signing key requires uninstalling the previous build.
