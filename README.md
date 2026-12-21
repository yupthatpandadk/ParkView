# ParkView

ParkView is an experimental Android YouTube viewer with a phone dashboard. Use it while safely parked. Android Auto projection is unverified and may be unavailable.

[Download the signed test APK](https://github.com/yupthatpandadk/ParkView/raw/refs/heads/main/ParkView.apk)

## Version 0.8

**Car screen → When video locks** — Audio only leaves playback running where supported. Pause requests a pause when video hides. Both hide shared-screen video during motion or unreliable GPS and require parking confirmation to resume viewing. Neither overrides the driving lock.

**Passenger Watch** — While parked, paste a YouTube video in the dashboard and choose **Share video with passenger**. Review the link and choose a recipient in Android’s share sheet. The passenger opens the video on their own device. This shares a link only and does not change the pending player request.

For a dedicated passenger display, launch ParkView directly there. The Passenger Watch switch appears only after vehicle verification. It defaults off. Enable it and confirm passenger use each time you open video. Use Hide to return to the switch. No phone setting can enable moving video on a shared dashboard.

## Dashboard

1. On your phone, open ParkView and check **Your setup**. Android Auto connection status is queried on resume. Some phones limit access or open Android Auto’s app info instead of its settings.
2. Share a video from YouTube to ParkView, or paste a link or type a search. Tap **Send to car**. One pending request is stored locally until cleared, replaced or picked up by an eligible ParkView player on the same Android device and profile. This does not transfer data to a separate car computer or launch Android Auto.
3. While parked, use **Help → Try the player on this phone** or open ParkView on a supported display. Confirm parking after GPS is ready. Full screen hides Android system bars. Use YouTube’s own fullscreen button for video. Landscape controls scroll on the selected side.
4. Prime Video, web browsing and YouTube sign-in use external phone apps. They have separate sessions and are outside ParkView’s lock. No credentials are collected by ParkView. Update checks fetch version.txt from GitHub on demand. Review the short session log before sharing. It excludes searches, video links and GPS readings.

## Player controls

Step out of fullscreen and open **Tools → Settings** while viewing is allowed. Choose a 5, 10, 15 or 30 second skip interval, website text size and larger player buttons. Changes save locally. Tap Done or Back to return. Safety status is read-only. Clearing the library requires confirmation.

Use the adaptive control bar to skip by your chosen interval, hide the picture or open **Tools**. Tools includes speed selection, reload, saved videos and a session queue. Select a queued video to play and remove it. There is no automatic advancement. Each list holds up to 50 entries and drops the oldest entry when full. Saved titles and video IDs persist in private app storage. Clear both lists in Tools. Clear app data in Android settings to remove site data as well.

WebView blocks third-party cookies, insecure mixed content and website location access. Android screen capture protection may blank nonsecure displays. YouTube still receives normal site traffic. Controls depend on the YouTube web player and may be unavailable on some pages.


* **Parked phone viewing** — Allow precise location while using the app. Outdoors, wait for five seconds of reliable stationary GPS speed readings and confirm you are parked. GPS cannot distinguish a traffic stop from parking. Never watch from the driver’s seat in traffic. The app checks speed locally and does not store or upload GPS readings.
* **Audio only** — Motion, missing speed or stale GPS hides video and leaves Play/Pause and Exit. Audio continuation depends on WebView and YouTube. Leaving the app pauses playback. Returning to video requires confirmation.
* **Passenger video** — Launch directly on an Android Automotive OS 13+ passenger screen. This option requires a secondary main display assigned to a passenger zone and unrestricted car UX status. On native Automotive OS, driver displays and unverified screens stay locked even when stopped. There is no GPS fallback on this platform. Use only a screen outside the driver’s view. There is no manual passenger override on shared screens.

## Compatibility

* Android 8 or later with an up-to-date WebView and internet access. Open the APK on your device, permit installation from your download app if prompted, then launch ParkView. Android Auto developer settings are separate from phone installation permissions.
* **Do not expect phone projection to work.** This prototype declares CAR_LAUNCHER and identifies itself as video. [Google's Android Auto documentation](https://developer.android.com/training/cars/parked/auto) lists only games for parked apps. Android Auto may omit ParkView entirely, even with Unknown Sources enabled.
* [Android Automotive OS](https://developer.android.com/training/cars/parked/video) supports parked video on compatible built-in systems. Installation directly on the vehicle depends on manufacturer permissions and WebView availability.
* No device or vehicle playback tests yet. YouTube may restrict WebView playback, sign-in or specific videos. External navigation is restricted. YouTube receives web requests and may store cookies. Clear app data to remove local site data.

## Build

Use Linux with JDK 17, zip, Android SDK Platform 35 and Build Tools 35.0.0. Set ANDROID_HOME, KEYSTORE (absolute path to your single-key signing keystore) and STOREPASS (matching store and key password) and run `bash build.sh`. A different signing key requires uninstalling the previous build.

Run local checks with `javac -d out Motion*.java Library*.java`, then `java -ea -cp out dev.parkview.viewer.MotionTest` and `java -ea -cp out dev.parkview.viewer.LibraryTest`.
