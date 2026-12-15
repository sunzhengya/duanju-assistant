# Repository Guidelines

## Project Structure

The single Android module is `app/`. Java sources live in `app/src/main/java/cn/duanju/assistant/`. Keep prompt classification in `Prompt` and timing and duplicate suppression in `SwipeGate`. Both classes run without Android. `SwipeService` reads accessibility events and dispatches gestures. `MainActivity` manages settings and status.

Find layouts, drawables, and strings in `app/src/main/res/`. Review `xml/swipe_service.xml` there alongside `app/src/main/AndroidManifest.xml` when changing service behavior.

## Build and Run

Use JDK 17, Android SDK Platform 35, and Build Tools 35.0.0. Set `ANDROID_HOME` and run the Gradle wrapper from the repository root.

- `./gradlew testDebugUnitTest` runs local JUnit tests.
- `./gradlew assembleDebug` builds `app/build/outputs/apk/debug/app-debug.apk`.
- `./gradlew installDebug` installs the debug APK on a connected device. Open 短剧助手 and follow the README setup steps.
- `./gradlew lintDebug` runs Android Lint.

## Coding Style

Use four spaces in Java and XML. Keep Java source compatible with Java 8. Use `UpperCamelCase` for classes, `lowerCamelCase` for methods and fields, `UPPER_SNAKE_CASE` for constants, and lowercase resource filenames such as `swipe_service.xml`. Keep user-facing text in Chinese.

## Testing and Accessibility

Place JUnit 4 tests in `app/src/test/java/cn/duanju/assistant/`. Name classes `*Test` and describe behavior in method names such as `countdownAlwaysWins`. Use explicit timestamps to test timing without sleeps. No coverage threshold is configured.

For gesture changes, follow the README device checklist on Android 8.0 or later. Verify that countdowns never trigger swipes, a persistent ready prompt triggers only once, and locking the screen or leaving `com.phoenix.read` cancels pending gestures. Never log screen text.

## Commits and Pull Requests

Follow the short, action-oriented Chinese subjects in Git history, such as `修复倒计时结束时的重复上滑`. Describe the behavior change, link relevant issues, and list tests run. For UI changes, include a redacted screenshot. For device tests, report the phone model and Android and Hongguo versions.

## Release Safety

Keep signing keys and passwords out of Git. Pushing a new `vX.Y.Z` tag triggers publication. Use **Run workflow** in Android Release for a rehearsal with a temporary key.
