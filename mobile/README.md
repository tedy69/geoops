# GeoOps Android

One native Kotlin app module with Compose Material 3. The foundation uses JDK 17, Gradle 8.13, AGP 8.13.2, Kotlin 2.2.21 and Android SDK 36. The app supports Android API 26 and later. [AGP compatibility](https://developer.android.com/build/releases/agp-8-13-0-release-notes).

Set `JAVA_HOME` to JDK 17 and `ANDROID_HOME` to a local Android SDK with platform 36 and accepted SDK licenses. Android Studio can set the SDK path using the ignored `local.properties` file. From `mobile/` run:

```sh
./gradlew :app:assembleDebug :app:lintDebug
```

For a connected emulator or device:

```sh
./gradlew :app:installDebug
adb shell am start -n com.geoops.app/.MainActivity
```

The built APK is `app/build/outputs/apk/debug/app-debug.apk`. Gradle stages the shared font and icon as Android resources and the demo, map style, geometry and licensing metadata in `assets/geoops/`. The shell reads metadata from bundled assets with Kotlin serialization. Room, permissions, analytical screens and feature tests begin in later phases.
