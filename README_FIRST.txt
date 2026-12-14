LECTURE MODE CONTROLLER — ANDROID PROJECT
Version 1.1.0

WHAT THIS PROJECT DOES
- Android phone app (not a web app).
- Lecture Mode OFF: normal volume keys work normally.
- Lecture Mode ON: Volume Up is remapped to seek forward 5 seconds; Volume Down seeks backward 5 seconds.
- Volume Up/Down key events are consumed while Lecture Mode is ON, when Android delivers them to the Accessibility Service.
- Settings are stored locally on the phone.
- A diagnostics area shows the last received key and the media session status.

IMPORTANT TECHNICAL LIMITS — READ BEFORE RELYING ON IT
1. This project has NOT been compiled in this environment and has NOT been tested on your physical phone.
2. Android apps cannot force every third-party player to expose a seek-capable media session. YouTube, Telegram, Chrome/browser and other media apps may behave differently. If an app does not expose SEEK_TO, this app cannot guarantee seeking in it.
3. The app requires two manual Android permissions:
   - Accessibility Service: needed to receive/filter volume-key events.
   - Notification Access: Android requires an enabled notification listener to enumerate active media sessions. This listener does not inspect or store notification content.
4. Some Android/Realme builds may block volume-key filtering in particular states, especially with the screen off. A normal non-root app cannot bypass an OS/OEM restriction.
5. Some Bluetooth neckbands use Bluetooth absolute-volume controls rather than standard Android volume key events. If no key event arrives, remapping cannot work.
6. Lecture Mode intentionally consumes volume key events even if no compatible media session is found. This fulfils the "disable volume adjustment in Lecture Mode" requirement but means you cannot change media volume with those keys until Lecture Mode is OFF.

HOW TO BUILD THE APK WITHOUT EDITING CODE
1. Download and extract this ZIP on a computer if possible.
2. Create a NEW private GitHub repository.
3. Upload the CONTENTS of the LectureModeController folder to the repository root (not the outer folder).
4. Open the repository's Actions tab.
5. Select "Build Lecture Mode Controller APK".
6. Press "Run workflow" (or wait for the automatic build after upload).
7. When the run completes with a green check, open that run and download the artifact named "Lecture-Mode-Controller-APK".
8. Extract the downloaded artifact ZIP. Install app-debug.apk on your Android phone. Allow installation from that source if Android asks.

No Android Studio, local Gradle installation, or manual code merging is required for the GitHub Actions route.

PHONE SETUP AFTER INSTALL
1. Open Lecture Mode Controller.
2. Tap "Enable Accessibility Service". Find Lecture Mode Controller in the list and turn it ON.
3. Return to the app.
4. Tap "Enable Notification Access" and allow it.
5. Return and tap "Refresh permissions and media status".
6. Start a video in the app you want to test.
7. Turn Lecture Mode ON.
8. Press neckband Volume Up/Down and check the diagnostics. Turn Lecture Mode OFF to restore normal volume controls.

REALME BATTERY SETTINGS
If the service stops in the background, open Android Settings > Battery / App battery management and allow background activity for this app if your Realme UI version offers that option. Menu names vary by Realme UI version.

This is a debug APK workflow for personal testing, not a Play Store release. A successful cloud build proves compilation, not device/app compatibility.


VERSION 1.2.0 UPDATE
- Keeps standard AccessibilityService volume-key interception for wired/compatible remotes.
- Adds experimental Bluetooth media-volume observation while a Bluetooth audio output is active.
- When a media-volume change is observed in Lecture Mode, the app attempts to restore the previous music volume and seek by the selected interval.
- Adds a persistent custom seek interval from 1 to 60 seconds.
- Removes the noisy “App resumed” diagnostic overwrite.
IMPORTANT LIMITATIONS
- Android/OEM versions do not guarantee that AudioManager volume changes notify Settings.System.VOLUME_MUSIC observers. Bluetooth support must be tested on the exact phone and neckband.
- Bluetooth monitoring can also interpret other media-volume changes as seek input while a Bluetooth audio output is active.
- At minimum/maximum volume, a button press may not change the stream volume and therefore may not be detectable by this experimental method.
- A media app must expose a seek-capable Android media session.
