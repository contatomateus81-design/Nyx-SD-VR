# NYX Spatial Desktop Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build an independent Kotlin Android application that presents interactive, independently managed WebView windows anchored in the user's real environment through AR.

**Architecture:** The app uses ARCore as the owner of the camera and spatial tracking session, MediaPipe Hand Landmarker for local hand tracking, and a validated 3D rendering path for spatial windows. A window manager owns window state and layouts; WebView content is hosted independently per window with explicit input mapping and lifecycle management.

**Tech Stack:** Kotlin, Android SDK, Gradle, ARCore, MediaPipe Tasks Vision Hand Landmarker, Filament (subject to the rendering spike), Android WebView, Android Sensor API, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-22-nyx-spatial-desktop-ar-design.md`

## Global Constraints

- The first version is exclusively AR; no VR, Cardboard, PC, spacedesk, or external screen dependency.
- Kotlin native is the application base.
- ARCore compatibility must be checked dynamically at runtime.
- ARCore owns the camera during an AR session; do not open a competing CameraX session for the same camera.
- Camera frames and hand landmarks are processed locally and are not uploaded.
- Each window has independent WebView state and must not be destroyed when another window is created.
- Layout switching must preserve open window content.
- Pinch moves a window; index pointing selects/interacts; open palm creates one window per gesture activation.
- Hand inference and rendering must not block the Android main thread.
- ARM64 is the initial APK distribution target.
- GitHub Actions is the standard build path; release signing secrets must not be committed.
- Filament is provisional until the ARCore camera composition and interactive WebView surface spike passes.
- Numeric FPS, latency, memory, temperature, and window-count targets are established from device measurements, not invented in advance.

## Review Focus

1. **ARCore unavailable or service outdated:** onboarding must explain the specific compatibility state and provide a safe exit; Task 2 tests every supported availability state.
2. **Tracking temporarily limited or lost:** anchors and logical window state must not be silently reset or jump; Task 4 tests tracking-state transitions.
3. **Hand absent, occluded, or intermittently detected:** gesture state must cancel safely and must not generate repeated actions; Task 5 tests loss and reacquisition.
4. **Web content navigates, requests permissions, opens popups, or is untrusted:** native bridges and permissions must remain restricted; Task 7 tests navigation and permission policy.
5. **Resource pressure from multiple WebViews and hand inference:** the app must suspend hidden content and degrade quality before becoming unstable; Task 8 tests lifecycle and resource policy.

---

## Repository and file map

The repository currently contains only a minimal README. The Android application and its supporting files will be introduced in the following structure; Gradle module boundaries remain logical until the project proves that physical modules are useful.

- `settings.gradle.kts`, root `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/*`: reproducible Gradle build and pinned dependencies.
- `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`: Android app configuration, permissions, ABI and SDK settings.
- `app/src/main/java/com/nyx/spatial/`: Kotlin production code.
- `app/src/test/java/com/nyx/spatial/`: JVM unit tests for state machines, policies and geometry.
- `app/src/androidTest/java/com/nyx/spatial/`: device/instrumentation tests for Android-owned APIs.
- `app/src/main/assets/`: app-owned local assets only.
- `.github/workflows/android-ci.yml`: CI build and test workflow.
- `docs/technical/adr/`: short architecture decision records for validated implementation choices.

## Task 1: Establish Android project and reproducible CI

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle/libs.versions.toml`
- Create: `gradle/wrapper/gradle-wrapper.properties` and wrapper scripts/jar
- Create: `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/nyx/spatial/MainActivity.kt`
- Create: `.github/workflows/android-ci.yml`
- Modify: `README.md`

**Interfaces:**
- Produces: installable Android application id `com.nyx.spatial`, `MainActivity`, debug APK artifact named `nyx-spatial-debug.apk`.
- SDK, AGP, Kotlin and Gradle versions: choose mutually compatible stable versions during this task, pin all of them, and document the selected versions in the README.

- [ ] **Step 1: Add the minimal Android project**
  Create one `app` module with a minimal Activity and a launchable application. Set ARM64 as the initial packaged native ABI while keeping JVM-only unit tests runnable on CI.
- [ ] **Step 2: Add a project configuration check**
  Add a Gradle verification task or test that asserts the application id is `com.nyx.spatial` and that the manifest declares no camera permission until the AR onboarding task adds it.
- [ ] **Step 3: Run the configuration check**
  Run: `./gradlew testDebugUnitTest`
  Expected: PASS.
- [ ] **Step 4: Add GitHub Actions build**
  Workflow triggers on pull requests and pushes to `main`; use a pinned JDK compatible with the selected Android Gradle Plugin; run unit tests and `assembleDebug`; upload `app/build/outputs/apk/debug/app-debug.apk` as `nyx-spatial-debug.apk`.
- [ ] **Step 5: Verify CI**
  Expected: GitHub Actions completes test and debug build jobs and publishes the APK artifact.
- [ ] **Step 6: Commit**
  `git add settings.gradle.kts build.gradle.kts gradle app .github/workflows/android-ci.yml README.md && git commit -m "build: bootstrap native Android app and CI"`

## Task 2: Compatibility and AR session lifecycle

**Files:**
- Create: `app/src/main/java/com/nyx/spatial/ar/ArAvailabilityChecker.kt`
- Create: `app/src/main/java/com/nyx/spatial/ar/ArSessionController.kt`
- Create: `app/src/main/java/com/nyx/spatial/ar/ArSessionState.kt`
- Create: `app/src/main/java/com/nyx/spatial/ui/CompatibilityScreen.kt`
- Create: `app/src/test/java/com/nyx/spatial/ar/ArSessionStateTest.kt`
- Create: `app/src/test/java/com/nyx/spatial/ar/ArAvailabilityMapperTest.kt`
- Modify: `app/src/main/AndroidManifest.xml`, `app/build.gradle.kts`

**Interfaces:**
- `ArSessionState`: sealed states `Checking`, `Unsupported(reason)`, `NeedsInstallOrUpdate`, `PermissionRequired`, `Ready`, `Paused`, `TrackingLimited(reason)`, `Error(reason)`.
- `ArAvailabilityChecker.check(): ArAvailabilityResult`.
- `ArSessionController.start(): ArSessionState`, `pause()`, `resume()`, `close()`.
- Produces: compatibility gate and lifecycle-safe ARCore session owner.

- [ ] **Step 1: Write availability mapping tests**
  Test mapping of supported, unsupported, unknown-checking, install-required and update-required ARCore results to explicit user-facing states.
- [ ] **Step 2: Run tests**
  Run: `./gradlew testDebugUnitTest --tests '*ArAvailabilityMapperTest'`
  Expected: FAIL until mapper exists.
- [ ] **Step 3: Implement availability checker and mapper**
  Use official ARCore availability/install APIs. Do not infer compatibility from model name or Android version.
- [ ] **Step 4: Write session state tests**
  Assert that pause/resume preserves the logical session lifecycle, close is terminal, and tracking-limited state is not reported as fully ready.
- [ ] **Step 5: Implement session controller and permission flow**
  Request camera permission only when the user starts AR. Add required manifest declarations and handle denial without crashing or repeatedly prompting.
- [ ] **Step 6: Run tests and build**
  Run: `./gradlew testDebugUnitTest assembleDebug`
  Expected: PASS.
- [ ] **Step 7: Commit**
  `git add app && git commit -m "feat: add ARCore compatibility and session lifecycle"`

## Task 3: Validate camera-frame handoff and 3D rendering path

**Files:**
- Create: `app/src/main/java/com/nyx/spatial/ar/ArFrameSource.kt`
- Create: `app/src/main/java/com/nyx/spatial/perception/HandFrameInput.kt`
- Create: `app/src/main/java/com/nyx/spatial/spatial/SpatialRenderer.kt`
- Create: `app/src/androidTest/java/com/nyx/spatial/ar/ArFrameHandoffTest.kt`
- Create: `docs/technical/adr/0001-spatial-rendering-and-camera-frames.md`

**Interfaces:**
- `ArFrameSource`: emits timestamped ARCore frames and camera image metadata through a bounded, latest-frame pipeline.
- `HandFrameInput`: timestamp, image buffer/reference, image dimensions and rotation metadata.
- `SpatialRenderer`: `onSurfaceCreated()`, `onFrame(frame)`, `render(scene)`, `onSurfaceDestroyed()`.
- Produces: validated rendering and frame-delivery decisions used by later tasks.

- [ ] **Step 1: Create a technical spike branch**
  Keep this spike isolated from product behavior; its result is a documented technology decision, not a polished feature.
- [ ] **Step 2: Verify ARCore frame acquisition**
  On an ARCore-compatible physical device, acquire camera frames with timestamps, rotation and dimensions. Verify correct resource release and no second camera owner.
- [ ] **Step 3: Verify renderer integration**
  Render the AR camera background and one spatially anchored test primitive. Test Filament first; if its integration does not meet lifecycle/composition requirements, evaluate the Android-supported OpenGL ES path and record the decision.
- [ ] **Step 4: Verify hand-frame handoff**
  Deliver camera frames to a test consumer using a bounded latest-frame policy. Verify image orientation and that stale frames are dropped instead of building an unbounded queue.
- [ ] **Step 5: Record the decision**
  Document selected renderer, camera image access path, frame ownership, cleanup rules and known limitations in `0001-spatial-rendering-and-camera-frames.md`.
- [ ] **Step 6: Verify on device**
  Expected: camera background and anchored primitive render; app can pause/resume and release resources without a stuck camera.
- [ ] **Step 7: Commit**
  `git add app docs/technical/adr/0001-spatial-rendering-and-camera-frames.md && git commit -m "spike: validate AR rendering and camera frame pipeline"`

## Task 4: Spatial anchors and coordinate model

**Files:**
- Create: `app/src/main/java/com/nyx/spatial/spatial/SpatialPose.kt`
- Create: `app/src/main/java/com/nyx/spatial/spatial/WindowAnchor.kt`
- Create: `app/src/main/java/com/nyx/spatial/spatial/AnchorRepository.kt`
- Create: `app/src/main/java/com/nyx/spatial/spatial/TrackingStatus.kt`
- Create: `app/src/test/java/com/nyx/spatial/spatial/SpatialPoseTest.kt`
- Create: `app/src/test/java/com/nyx/spatial/spatial/TrackingStatusTest.kt`

**Interfaces:**
- `SpatialPose`: immutable position, rotation and scale in AR world coordinates.
- `WindowAnchor`: stable window id plus ARCore anchor handle and logical pose.
- `AnchorRepository.create(windowId, pose)`, `update(windowId, pose)`, `remove(windowId)`, `get(windowId)`.
- Produces: anchor lifecycle and tracking status consumed by Window Manager.

- [ ] **Step 1: Test coordinate conversion**
  Assert identity, translation, rotation normalization and conversion round trips within a documented floating-point tolerance.
- [ ] **Step 2: Test tracking transitions**
  Assert normal → limited → normal does not delete anchors or mutate saved logical poses.
- [ ] **Step 3: Implement pose and anchor repository**
  Create/release ARCore anchors with explicit ownership; avoid retaining stale native handles after session closure.
- [ ] **Step 4: Implement tracking status propagation**
  Expose tracking quality and loss reason to the UI and interaction systems.
- [ ] **Step 5: Run tests**
  Run: `./gradlew testDebugUnitTest`
  Expected: PASS.
- [ ] **Step 6: Commit**
  `git add app && git commit -m "feat: manage spatial poses and AR anchors"`

## Task 5: Hand tracking and gesture state machine

**Files:**
- Create: `app/src/main/java/com/nyx/spatial/perception/HandLandmarkDetector.kt`
- Create: `app/src/main/java/com/nyx/spatial/gestures/Gesture.kt`
- Create: `app/src/main/java/com/nyx/spatial/gestures/GestureRecognizer.kt`
- Create: `app/src/main/java/com/nyx/spatial/gestures/GestureStateMachine.kt`
- Create: `app/src/test/java/com/nyx/spatial/gestures/GestureStateMachineTest.kt`
- Create: `app/src/test/java/com/nyx/spatial/gestures/GestureRecognizerTest.kt`

**Interfaces:**
- `HandLandmarkDetector.detect(input: HandFrameInput): HandDetectionResult`.
- `Gesture`: `PinchStart`, `PinchMove`, `PinchEnd`, `PointSelect`, `OpenPalmStart`, `HandLost`.
- `GestureRecognizer.update(detection, timestamp): List<Gesture>`.
- Produces: timestamped gesture events, independent of rendering and window operations.

- [ ] **Step 1: Write recognizer tests using synthetic landmarks**
  Test pinch threshold entry/exit with hysteresis, point gesture stability, open-palm activation once, and reset after hand loss.
- [ ] **Step 2: Run tests**
  Run: `./gradlew testDebugUnitTest --tests '*Gesture*Test'`
  Expected: FAIL until recognizer and state machine are implemented.
- [ ] **Step 3: Implement MediaPipe detector**
  Use the selected MediaPipe Tasks Vision Hand Landmarker API; configure live-stream processing and timestamp handling. Keep image buffers bounded and release them after inference.
- [ ] **Step 4: Implement gesture state machine**
  Pinch emits start/move/end; open palm emits one start event until the gesture exits; point emits selection only when stable and aimed at a valid target; hand loss cancels active manipulation safely.
- [ ] **Step 5: Verify CPU and frame behavior**
  On a physical device, measure inference latency and dropped frames. Confirm inference never blocks UI/render threads.
- [ ] **Step 6: Run tests**
  Run: `./gradlew testDebugUnitTest`
  Expected: PASS.
- [ ] **Step 7: Commit**
  `git add app && git commit -m "feat: add local hand tracking and gesture state machine"`

## Task 6: Window model, lifecycle and layouts

**Files:**
- Create: `app/src/main/java/com/nyx/spatial/windows/SpatialWindow.kt`
- Create: `app/src/main/java/com/nyx/spatial/windows/WindowState.kt`
- Create: `app/src/main/java/com/nyx/spatial/windows/WindowManager.kt`
- Create: `app/src/main/java/com/nyx/spatial/layouts/LayoutMode.kt`
- Create: `app/src/main/java/com/nyx/spatial/layouts/LayoutManager.kt`
- Create: `app/src/test/java/com/nyx/spatial/windows/WindowManagerTest.kt`
- Create: `app/src/test/java/com/nyx/spatial/layouts/LayoutManagerTest.kt`

**Interfaces:**
- `SpatialWindow`: id, title, url, pose, dimensions, focus state, visibility and lifecycle state.
- `WindowManager.create(url): SpatialWindow`, `move(id, pose)`, `resize(id, dimensions)`, `focus(id)`, `minimize(id)`, `restore(id)`, `close(id)`.
- `LayoutMode`: `FREE`, `ARRANGED`.
- `LayoutManager.apply(mode, windows): List<SpatialWindow>`.
- Produces: deterministic window state and layout transitions, independent of Android View/WebView objects.

- [ ] **Step 1: Test window lifecycle**
  Assert creating a second window preserves the first, IDs are unique, closed windows are removed, minimized windows retain content identity, and focus belongs to one window.
- [ ] **Step 2: Test layout transitions**
  Assert FREE ↔ ARRANGED changes poses only and preserves window ids, URLs, focus and content state.
- [ ] **Step 3: Implement pure Kotlin models and managers**
  Keep the model free of Activity, View and ARCore object references.
- [ ] **Step 4: Run tests**
  Run: `./gradlew testDebugUnitTest`
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git add app && git commit -m "feat: add independent spatial windows and layouts"`

## Task 7: WebView hosting, spatial composition and input mapping

**Files:**
- Create: `app/src/main/java/com/nyx/spatial/webcontent/WindowWebViewHost.kt`
- Create: `app/src/main/java/com/nyx/spatial/webcontent/WebViewPolicy.kt`
- Create: `app/src/main/java/com/nyx/spatial/webcontent/SpatialWebSurface.kt`
- Create: `app/src/test/java/com/nyx/spatial/webcontent/WebViewPolicyTest.kt`
- Create: `app/src/androidTest/java/com/nyx/spatial/webcontent/SpatialWebInputTest.kt`

**Interfaces:**
- `WindowWebViewHost.create(windowId, initialUrl)`, `setVisible(windowId, visible)`, `dispatchInput(windowId, normalizedX, normalizedY, action)`, `destroy(windowId)`.
- `WebViewPolicy`: validates navigation, permission requests, file access, JavaScript bridge exposure, downloads and popup behavior.
- `SpatialWebSurface`: binds a WebView's rendered content to the renderer surface selected in Task 3 and maps a spatial hit-test to normalized WebView coordinates.
- Produces: independently navigable, interactive WebView windows.

- [ ] **Step 1: Write WebView policy tests**
  Assert untrusted origins cannot access privileged native bridges, sensitive Web permissions are denied unless explicitly approved, file access follows restrictive defaults, and external schemes are not silently loaded in-app.
- [ ] **Step 2: Implement per-window WebView host**
  Maintain a one-to-one mapping from window id to WebView; configure safe defaults and explicit lifecycle cleanup.
- [ ] **Step 3: Implement surface composition**
  Use the validated Task 3 renderer path. Do not substitute periodic screenshots without measuring latency and verifying dynamic content remains usable.
- [ ] **Step 4: Implement spatial input mapping**
  Map renderer hit-test UV coordinates to WebView coordinates; dispatch click, scroll and text focus events to the correct window.
- [ ] **Step 5: Test WebView lifecycle and input**
  Verify two WebViews navigate independently and a tap on one spatial surface affects only its corresponding page.
- [ ] **Step 6: Run tests**
  Run: `./gradlew testDebugUnitTest connectedDebugAndroidTest`
  Expected: PASS on a connected supported Android test device.
- [ ] **Step 7: Commit**
  `git add app && git commit -m "feat: host secure interactive WebViews in spatial windows"`

## Task 8: Connect gestures to window manipulation and resource policy

**Files:**
- Create: `app/src/main/java/com/nyx/spatial/gestures/SpatialInteractionController.kt`
- Create: `app/src/main/java/com/nyx/spatial/windows/WindowResourcePolicy.kt`
- Create: `app/src/test/java/com/nyx/spatial/gestures/SpatialInteractionControllerTest.kt`
- Create: `app/src/test/java/com/nyx/spatial/windows/WindowResourcePolicyTest.kt`

**Interfaces:**
- `SpatialInteractionController.onGesture(event)`: routes gesture events to WindowManager, AnchorRepository and SpatialWebSurface.
- `WindowResourcePolicy.onWindowVisibilityChanged(windowId, visible)`: determines active, throttled or suspended content state.
- Produces: end-to-end gesture interactions and controlled resource usage.

- [ ] **Step 1: Test pinch drag**
  Assert PinchStart captures the hit-tested window, PinchMove updates its pose relative to the AR ray/drag plane, and PinchEnd releases capture while preserving final pose.
- [ ] **Step 2: Test open-palm creation debounce**
  Assert a continuous open-palm event creates one window; only a new activation after returning to neutral creates another.
- [ ] **Step 3: Test pointing selection**
  Assert PointSelect focuses the hit-tested window and dispatches the correct interaction target.
- [ ] **Step 4: Implement interaction controller**
  Use ARCore hit testing/rays and renderer coordinates; cancel capture on hand loss or tracking loss without deleting the window.
- [ ] **Step 5: Implement resource policy**
  Keep focused/visible WebViews active; throttle or suspend hidden/minimized WebViews; preserve URL and window model state.
- [ ] **Step 6: Run tests**
  Run: `./gradlew testDebugUnitTest`
  Expected: PASS.
- [ ] **Step 7: Commit**
  `git add app && git commit -m "feat: connect hand gestures to spatial window controls"`

## Task 9: Persistence, settings, and diagnostics

**Files:**
- Create: `app/src/main/java/com/nyx/spatial/settings/AppSettings.kt`
- Create: `app/src/main/java/com/nyx/spatial/settings/SettingsRepository.kt`
- Create: `app/src/main/java/com/nyx/spatial/settings/DiagnosticsSnapshot.kt`
- Create: `app/src/test/java/com/nyx/spatial/settings/SettingsRepositoryTest.kt`

**Interfaces:**
- `AppSettings`: gesture sensitivity, selected layout, maximum window preference and rendering quality preference.
- `SettingsRepository.load(): AppSettings`, `save(settings)`.
- `DiagnosticsSnapshot`: AR availability, tracking state, renderer frame timing, inference timing, dropped frames and active WebView count.
- Produces: local preferences and privacy-safe diagnostic display.

- [ ] **Step 1: Test settings defaults and persistence**
  Assert defaults load on first launch and saved preferences survive repository recreation.
- [ ] **Step 2: Implement local settings storage**
  Persist only settings and layout metadata; do not persist camera frames or hand landmarks.
- [ ] **Step 3: Implement diagnostics aggregation**
  Collect performance counters without page contents, URLs, images, tokens or personal data.
- [ ] **Step 4: Run tests**
  Run: `./gradlew testDebugUnitTest`
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git add app && git commit -m "feat: add local settings and privacy-safe diagnostics"`

## Task 10: Product UI, accessibility and recovery states

**Files:**
- Create: `app/src/main/java/com/nyx/spatial/ui/HomeScreen.kt`
- Create: `app/src/main/java/com/nyx/spatial/ui/ArSessionScreen.kt`
- Create: `app/src/main/java/com/nyx/spatial/ui/WindowToolbar.kt`
- Create: `app/src/main/java/com/nyx/spatial/ui/PermissionRationale.kt`
- Create: `app/src/androidTest/java/com/nyx/spatial/ui/ArRecoveryFlowTest.kt`

**Interfaces:**
- UI observes `ArSessionState`, `WindowManager`, `LayoutManager` and `DiagnosticsSnapshot`.
- Produces: onboarding, AR session controls, window toolbar, compatibility diagnostics and touch alternatives.

- [ ] **Step 1: Define UI states**
  Include first launch, permission rationale, unsupported device, install/update required, ready, tracking limited, tracking lost and recoverable error.
- [ ] **Step 2: Implement home and AR session screens**
  Add clear start/end AR session controls and layout selection.
- [ ] **Step 3: Implement touch fallback**
  Provide on-screen controls for create, focus, move, resize, minimize, restore and close so essential actions do not depend exclusively on hand tracking.
- [ ] **Step 4: Add accessibility labels and focus order**
  Ensure controls are operable with Android accessibility services and touch.
- [ ] **Step 5: Test recovery flows**
  Verify permission denial, ARCore unavailable and tracking loss present actionable states and allow safe return to the home screen.
- [ ] **Step 6: Run tests**
  Run: `./gradlew testDebugUnitTest connectedDebugAndroidTest`
  Expected: PASS.
- [ ] **Step 7: Commit**
  `git add app && git commit -m "feat: add AR desktop interface and recovery flows"`

## Task 11: Device validation, performance tuning and release workflow

**Files:**
- Create: `docs/technical/device-test-matrix.md`
- Create: `.github/workflows/android-release.yml`
- Modify: `README.md`, `app/build.gradle.kts`

**Interfaces:**
- Produces: repeatable physical-device validation checklist and versioned APK release artifact.
- Release workflow consumes protected signing secrets only when configured; otherwise produces a clearly labeled unsigned/test artifact.

- [ ] **Step 1: Define device test matrix**
  Record device model, Android version, ARCore certification/availability, tracking state, renderer, ABI, memory, thermal observations, frame timing, hand inference timing and WebView count.
- [ ] **Step 2: Run functional device tests**
  Test AR start/pause/resume, tracking loss/recovery, anchors, each gesture, multiple independent WebViews, layouts, touch fallback and app background/foreground.
- [ ] **Step 3: Establish measured performance targets**
  Use observed data to select safe defaults for window cap, hand inference resolution/frequency and rendering quality. Document the values and test environment.
- [ ] **Step 4: Tune resource behavior**
  Verify hidden WebViews are throttled/suspended and memory pressure does not crash the session; ensure restoration preserves window model state.
- [ ] **Step 5: Add release workflow**
  Trigger on version tags; build tests and release APK; use GitHub Actions secrets for signing only if configured; never print secrets.
- [ ] **Step 6: Final CI verification**
  Run: `./gradlew testDebugUnitTest assembleDebug`
  Expected: PASS; GitHub Actions uploads the APK artifact.
- [ ] **Step 7: Update README**
  Document supported-device requirements, current limitations, permissions, build workflow, artifact location and test status.
- [ ] **Step 8: Commit**
  `git add app docs README.md .github/workflows && git commit -m "release: add device validation and APK release workflow"`

---

## Completion definition

The first release candidate is complete when all eleven tasks are merged, CI builds a reproducible ARM64 APK, and a physical ARCore-compatible Android device passes the functional device matrix. The Redmi 13 may be used for UI, build-installation and unsupported-device handling tests, but is not assumed to support the complete AR spatial session.

## Implementation order and dependency notes

Tasks 1–2 establish the build and AR lifecycle. Task 3 is an early technical gate: do not proceed to full spatial-window implementation until camera ownership, camera-background composition, hand-frame access and renderer integration have been demonstrated. Tasks 4–6 build the spatial and window models. Task 7 is the second major technical gate because interactive WebView composition is a central product requirement. Tasks 8–10 connect interactions and complete the product experience. Task 11 validates real-device behavior and release packaging.

If Task 3 or Task 7 fails, stop and revise the relevant architecture decision record and implementation plan before expanding dependent features.
