# ParkView

Version 0.2 adds a dark red-accented launch screen and bottom controls for Back, Home, Play/Pause, Search and Exit. Play/Pause targets the first video on the page. Use YouTube’s own controls if the site blocks playback.
[Download the signed test APK](https://github.com/yupthatpandadk/ParkView/raw/refs/heads/main/ParkView.apk)

ParkView opens YouTube's mobile website in Android System WebView. Use only while parked. The confirmation screen is manual. ParkView cannot detect motion. Exit before moving.

## Compatibility

* Android 8 or later with an up-to-date WebView and internet access. Open the APK on your device, permit installation from your download app if prompted, then launch ParkView. Android Auto developer settings are separate from phone installation permissions.
* **Do not expect phone projection to work.** This prototype declares CAR_LAUNCHER and identifies itself as video. [Google's Android Auto documentation](https://developer.android.com/training/cars/parked/auto) lists only games for parked apps. Android Auto may omit ParkView entirely, even with Unknown Sources enabled.
* [Android Automotive OS](https://developer.android.com/training/cars/parked/video) supports parked video on compatible built-in systems. Installation directly on the vehicle depends on manufacturer permissions and WebView availability.
* No device or vehicle playback tests yet. YouTube may restrict WebView playback, sign-in or specific videos. External navigation is restricted. YouTube receives web requests and may store cookies. Clear app data to remove local site data.

## Build

Use Linux with JDK 17, zip, Android SDK Platform 35 and Build Tools 35.0.0. Set ANDROID_HOME, KEYSTORE (absolute path to your single-key signing keystore) and STOREPASS (matching store and key password) and run `bash build.sh`. A different signing key requires uninstalling the previous build.
