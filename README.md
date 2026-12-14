# Captur Demo for Android

A Jetpack Compose app showing how to use CapturSDK to check e-bike parking from photos.

## Requirements

- Android Studio 2025.3 or newer (its bundled JDK works; otherwise JDK 17 or later)
- A GitLab username and token from Captur to install the SDK, plus the SDK's Maven repository URL
- A Captur API key
- An Android phone with a camera running Android 7.0 (API 24) or later

## Getting started

1. Add the Maven repository URL and the GitLab credentials provided by Captur to `~/.gradle/gradle.properties` (create the file if needed), before opening the project:

   ```properties
   capturGitlabMavenUrl=<maven repository URL>
   capturGitlabUsername=<http_basic.username>
   capturGitlabToken=<http_basic.password>
   ```

2. Open this folder in Android Studio and let the Gradle sync resolve the SDK. The project is configured to use CapturSDK 2.0.0.
3. Add your Captur API key to `local.properties` in the project root as `CAPTUR_API_KEY=<your Captur API key>`. If your workspace is hosted in the US, also add `CAPTUR_BASE_URL=https://sdk-api-gateway.production-us.captur.ai`.
4. Select your phone and run the `app` configuration.

For CI, the included GitHub Actions workflow reads the `GITLAB_MAVEN_URL` and `GITLAB_USERNAME` repository variables and the `GITLAB_TOKEN` secret and passes them to Gradle.

See the [Captur Android implementation guide](https://docs.captur.ai/android/implementation/) for further SDK documentation. Guides for earlier SDK versions are in its version menu.

## Demo flow

1. **Prepare a session**: tap **Prepare Session** and wait for it to load. This gets Captur ready for the e-bike parking check.
2. **Open the camera**: tap **Open Camera** and allow camera access when prompted. Captur provides live guidance as you frame the image.
3. **Capture a photo**: use the live feedback to frame the image, then tap the shutter or let the app capture one automatically. Captur assesses the captured image.
4. **Review the result**: view the image and decision. Tap **Retake** to try again or **New Session** to start over.

The SDK integration is in `app/src/main/kotlin/ai/captur/demoapp/CapturApplication.kt` (initialisation) and `CapturCameraViewModel.kt` (session and camera lifecycle).

## Licences

The bundled fonts (Lato, Lexend Deca, JetBrains Mono) are licensed under the SIL Open Font License 1.1; see `licenses/`.
