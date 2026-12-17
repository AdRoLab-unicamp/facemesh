# FaceMesh

This repository contains an Android application for face mesh processing using MediaPipe and OpenCV, along with the associated project assets and source code.

## Reconstruct the MediaPipe JNI library

The Android app needs `app/src/main/jniLibs/libmediapipe_jni.so`. GitHub limits individual files in a normal Git repository to 100 MB, so this 379 MB library is stored here as five binary parts under `mediapipe-jni-parts/`.

After cloning the repository, reconstruct the library **before syncing the project with Gradle in Android Studio**:

- macOS or Linux: run `./rebuild-mediapipe.sh` from the repository root.
- Windows: run `rebuild-mediapipe.bat` from the repository root.

Each script joins the parts into `app/src/main/jniLibs/libmediapipe_jni.so` and verifies its SHA-256 checksum. The scripts stop with an error if verification fails. Then open the project in Android Studio and sync Gradle.
