# Spoiler Shield

Android app that covers anything on screen containing your spoiler words. Works in any app that exposes its text to accessibility services. Needs Android 8 or later. It has no internet permission.

## Get the APK

Push this folder to a GitHub repository. The "Build APK" action runs and puts `SpoilerShield.apk` under Releases.
Or open the folder in Android Studio and press Run.

## Turn it on

1. Install the APK and open Spoiler Shield.
2. Open accessibility settings, then turn on Spoiler Shield.
3. If Android says the setting is restricted: phone Settings > Apps > Spoiler Shield > three-dot menu > Allow restricted settings. Then repeat step 2.
4. Go back to the app. The test line should be covered.

Optional: add the Spoiler Shield tile to Quick Settings to pause it quickly.

## Limits

- Words inside images, video frames and audio are not detected.
- A post can show for a moment before its cover appears, mostly while scrolling fast.
