# StudyMate AI

StudyMate AI is an Android app for organizing study tasks and using AI-assisted study tools. It is built with Kotlin and Jetpack Compose.

## Features

- **Study dashboard** — daily focus goal, study streak, quick actions, and tasks due today.
- **AI study chat** — ask study questions and request explanations or summaries.
- **Quizzes and flashcards** — generate study materials from a topic or notes.
- **Study planner** — organize tasks and subjects, with a focus timer.
- **Notes** — create and manage notes, with an option to request an AI summary.
- **Personal settings** — choose a theme, accent colour, text size, study preferences, and reminders.
- **Local storage** — notes, tasks, subjects, and preferences are stored on the device.

AI features use the Groq API and need an internet connection and an API key. Other app features can be explored without configuring a key.

## Requirements

- Android Studio
- JDK 17
- Android SDK Platform 36
- An Android device or emulator running Android 8.0 (API 26) or newer

The project uses Android Gradle Plugin 8.11.1 and the included Gradle 8.14.6 wrapper.

## Open and run

1. Clone or download this repository.
2. In Android Studio, open the repository folder containing `settings.gradle.kts`.
3. Allow Gradle sync to finish and install any requested Android SDK components.
4. Select an emulator or connected Android device and press **Run**.

## Configure AI features

1. Create your own API key in the [Groq Console](https://console.groq.com/keys).
2. In the project root, create or edit `local.properties`. Keep any existing `sdk.dir` entry and add:

   ```properties
   AI_API_KEY=your_groq_api_key
   ```

3. Sync or rebuild the project before running it.

Never commit `local.properties` or share an API key. The app currently sends requests directly to Groq, and the key is included in the built app. A key inside an APK can be extracted, so do not distribute an APK built with a personal key. For a public production app, put AI requests behind a server that keeps the key private.

## Build and test

From the project root, run these commands in PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

The debug APK is written to `app\build\outputs\apk\debug\app-debug.apk`. Builds made with an API key include it in the APK; do not share those builds publicly.

## Project layout

```text
app/
  src/main/       Android app source, resources, and manifest
  src/test/       Local unit tests
gradle/wrapper/   Gradle wrapper files
```

The app uses Jetpack Compose for its interface, Room for structured local data, and DataStore for preferences.

## License

No license file is included. The project’s reuse terms have not been specified.
