# MotionLock 3D
## Build
1. Install a current Android Studio. Open this folder and let Gradle sync (internet needed). JDK 17+.
2. Run on a phone with Android 10+ (enable Developer options > USB debugging).
3. APK: Build > Build APK(s). Output: app/build/outputs/apk/debug/app-debug.apk
   The Gradle wrapper scripts are not included. For command line builds run `gradle wrapper` once, then `./gradlew assembleDebug`.
4. Release: Build > Generate Signed App Bundle / APK. Raise targetSdk to what Google Play currently requires.

## Install the APK
Copy it to the phone, open it, and allow installs from that source. Or `adb install app-debug.apk`.

## Use
Pick a scene, adjust it, tap "Set as live wallpaper", then confirm in the system screen.
The choice is saved when you tap the button, so an already running MotionLock wallpaper changes even if you cancel.

## Limits
- No permissions are requested.
- Apps cannot replace the secure lock screen. Lock-screen live wallpaper support varies by device;
  if the system only offers Home screen, the app cannot override that.
- Animation stops when the wallpaper is hidden; battery saver lowers it to 20 fps.
