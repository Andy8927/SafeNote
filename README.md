# SafeNote

SafeNote is a Kotlin Multiplatform project targeting **Android** and **Web**, built with Kotlin and Compose Multiplatform.

The project currently uses a shared codebase so that common application logic and UI can be maintained in one place.

## Project Structure

```text
SafeNote/
├── androidApp/          # Android application
├── shared/              # Shared Kotlin and Compose code
│   └── src/
│       ├── commonMain/  # Code shared across platforms
│       ├── androidMain/ # Android-specific code
│       ├── jsMain/      # JavaScript Web-specific code
│       └── wasmJsMain/  # WebAssembly-specific code
├── webApp/              # Web application
├── gradle/              # Gradle wrapper configuration
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
```

## Requirements

- Android Studio with Kotlin Multiplatform support.
- A compatible JDK (Android Studio's bundled JDK is recommended).
- Git.

You do not need to install Gradle separately. The project includes the Gradle Wrapper.

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/Andy8927/SafeNote.git
cd SafeNote
```

### 2. Open the project

1. Open Android Studio.
2. Select **Open**.
3. Select the cloned `SafeNote` project folder (the folder containing `settings.gradle.kts`).
4. Wait for Gradle synchronization to finish.

## Running the Applications

### Web Application

You can run the Web version directly from Android Studio without starting an Android emulator.

**Recommended: JavaScript target**

In Android Studio, select the `webApp [js]` run configuration and click Run.

Alternatively, on Windows:

```powershell
.\gradlew.bat :webApp:jsBrowserDevelopmentRun
```

**Optional: WebAssembly target**

```powershell
.\gradlew.bat :webApp:wasmJsBrowserDevelopmentRun
```

The WebAssembly target is intended for modern browsers. Use the JavaScript target if you encounter compatibility or build issues.

### Android Application

To build the Android debug APK:

```powershell
.\gradlew.bat :androidApp:assembleDebug
```

The generated APK can be found under:

```text
androidApp/build/outputs/apk/debug/
```

You can transfer the APK to an Android device and install it for testing.

**Note:** Building the APK does not require running the Android emulator.

## Running Tests

You can run tests from Android Studio or through Gradle.

```powershell
.\gradlew.bat :shared:testAndroidHostTest
.\gradlew.bat :shared:jsTest
```

For WebAssembly tests:

```powershell
.\gradlew.bat :shared:wasmJsTest
```

## Development Workflow

To keep the main branch stable, contributors should work on separate feature branches.

### 1. Create a branch

```bash
git checkout -b feature/your-feature-name
```

### 2. Commit your changes

```bash
git add .
git commit -m "Describe your changes"
```

### 3. Push your branch

```bash
git push -u origin feature/your-feature-name
```

### 4. Create a Pull Request

Open a Pull Request on GitHub to merge your changes into `main`. Have the changes reviewed before merging.

## Important Notes

- Do not commit `local.properties`, API keys, passwords, signing keys, or other private credentials.
- Do not commit generated build folders.
- Keep your feature branches up to date with `main`.
- Use Pull Requests instead of committing directly to `main`.

## Useful Resources

- [Kotlin Multiplatform Documentation](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)
- [Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/)
- [Kotlin/Wasm](https://kotl.in/wasm/)
