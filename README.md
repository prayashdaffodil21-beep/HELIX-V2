# HELIX V2

Android gesture-control prototype for a phone with a front camera.

## Included
- MediaPipe Hand Landmarker (model downloaded during CI build from Google's official model URL).
- CameraX front-camera analysis, 480x640, latest-frame backpressure, throttled to about 10 FPS.
- Open palm followed by closed fist: request the Android lock-screen accessibility action.
- Quick thumb/middle-finger pinch-release: flashlight toggle (prototype approximation, not acoustic snap recognition).
- Accessibility service reads no screen content.

## Build
GitHub Actions builds a debug APK on pushes to main or by manual workflow dispatch. Download the `HELIX-V2-debug-apk` artifact from the Actions run.

## Device setup
1. Install the debug APK.
2. Open HELIX V2 and grant camera and notification permissions.
3. Enable HELIX V2 in Android Accessibility settings.
4. Return to the app and activate gesture recognition.

## Important Android limitation
Android restricts camera use from background services and while the device is locked. The app starts its camera foreground service while its activity is visible, but this does not guarantee the camera will keep delivering frames on every device's lock screen. Therefore lock-screen-only gesture recognition is not guaranteed and is not advertised as a working feature. The open-hand-to-fist action can lock the phone while gesture recognition is active and permitted by Android.

The current detector is a prototype: finger extension is based on landmark vertical position and works best with the hand facing the camera upright. The pinch-release signal is only an approximation of a finger snap.
