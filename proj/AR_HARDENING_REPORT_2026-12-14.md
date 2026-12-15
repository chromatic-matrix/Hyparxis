# AR hardening report: Galaxy S24, ARCore 1.58, SceneView 2.3.0 (2026-12-14)

Read-only audit. Tags: **[D]** documented (link given), **[L]** seen in the device's fault report or log, **[C]** seen in our code or in the SceneView 2.3.0 sources (/tmp/sv/src), **[I]** my inference.
`ArCircle.kt` was being edited while I worked. Line numbers refer to the 674-line version saved 2026-12-14 20:03 UTC (md5 4007c046…). That version already has: FIXED focus requested, Instant Placement, a torch button, the compass at SENSOR_DELAY_UI, anchor smoothing, 30 Hz drawing at thermal status 3 or above, and automatic restart after a fault.
SceneView paths are relative to `/tmp/sv/src/io/github/sceneview/`.

## (a) Most likely cause

**The fault, about 65% sure.** ARCore's visual-inertial odometry (VIO) stopped getting usable frame-to-frame matches. Meanwhile its IMU-driven speed estimate climbed to 0.8–0.9 m/s. The fault detector flagged this, and ARCore then relocalized against its own map. That relocalization reset its VIO-to-map transform with translation changes of 0.15 and 0.67 m, and the map id changed twice in half a second (…900, then …902). Session.update then threw FatalException **[L]**.
The inputs most likely to have caused this:
1. **Very dim light.** The ambient sensor read about 5 lx, with one warm lamp **[L]**. The camera then uses long exposures and high gain, which means blur, noise and few trackable features. ARCore documents that blur reduces tracking **[D]** [runtime](https://developers.google.com/ar/develop/runtime) **[I]**.
2. **Autofocus is still on.** Our config asks for FIXED (ArCircle.kt:525), but SceneView 2.3.0 sets `Config.FocusMode.AUTO` again on every resume, including the first one (`ar/ARSceneView.kt:451-455`) **[C]**. SceneView later fixed this kind of override (#2573, in the 4.79.0 sources) **[C]**. ARCore says to keep the default focus mode (FIXED) for best tracking and to use AUTO only while capturing photos or video **[D]** [FocusMode](https://developers.google.com/ar/reference/java/com/google/ar/core/Config.FocusMode). In dim light autofocus hunts, and moving the lens disturbs the image geometry ARCore measures from **[I]**.
3. **Load on a warm phone.** Thermal status was 2 (MODERATE) **[L]**. We draw at 60 Hz against a 30 fps camera, upload 3072-px textures on the main thread, and SceneView rebuilds the indirect light on every camera frame (see (b) #3) **[C]**. All of this competes with ARCore's own threads **[I]**.
4. **Possible device fault: camera–IMU clock desync.** The identical line "VIO is moving fast … but RANSAC failed …" appears in [#1809](https://github.com/google-ar/arcore-android-sdk/issues/1809), next to "Camera to IMU clock offset … exceeds threshold (5ms)". In [#1779](https://github.com/google-ar/arcore-android-sdk/issues/1779), a Galaxy S24 (SM-S921B) commenter reports a 19.5 ms offset and multi-metre jumps **[D]**. Our excerpt covers only the last half second, so this is neither confirmed nor ruled out. About 25% **[I]**.

**Why it ended in FatalException is unknown.** ARCore defines FatalException only as a "non-recoverable internal error" **[D]** ([exceptions](https://developers.google.com/ar/reference/java/com/google/ar/core/exceptions/package-summary)). In the public reports with this log signature, ARCore reset tracking rather than throwing ([#1809](https://github.com/google-ar/arcore-android-sdk/issues/1809), [#1806](https://github.com/google-ar/arcore-android-sdk/issues/1806)) **[D]**. The MLOC, adf_T_vio and SBR lines are not publicly documented, so my reading of them is inference **[I]**. The `qdgralloc getInterlacedFlag` warning appears on every frame. It is Qualcomm display-HAL metadata noise and almost certainly harmless ([HAL change](https://android.googlesource.com/platform/hardware/qcom/sm8150/display/+/4629b4ea%5E%21/)) **[I]**.

**The glitching, about 70% sure:**
1. **The world itself jumped.** When ARCore resets the VIO-to-map transform, every anchor is moved with it. The log shows changes of tens of centimetres **[L]**. SceneView applies each new anchor pose directly (`ar/node/AnchorNode.kt` update) **[C]**. With our current smoothing (ArCircle.kt:483, speed 4) a 0.67 m jump plays as a half-second slide, which reads as overlays "moving" **[I]**.
2. **Content sits far from its single anchor.** The whole Tree reaches 10 m from its anchor at "Hall" scale and 20 m at "Field" scale (ArCircle.kt:595; ArSpace.kt:102) **[C]**. ARCore advises keeping objects within 8 m of their anchor, because beyond that world updates show up as unexpected rotation **[D]** ([anchors](https://developers.google.com/ar/develop/anchors)).
3. **Translucent floor layers flicker.** The floor pictures lie 2–6 mm apart: circle 0.004 m (`flat` default, :356), triangle 0.005 (:382), Tree 0.006 (:419-420), table items 0.002 (:505). All use SceneView's "Transparent Textured" material, and none has a fixed draw order **[C]**. Filament orders blended objects by distance, so overlapping layers swap order as you move **[I]**.

**Surfaces not found.** Plane detection needs visible detail, which 5 lx does not give **[D]** [runtime](https://developers.google.com/ar/develop/runtime) **[I]**. Anchor creation can also fail with no message: ArCircle.kt:509 and :513 return without setting a status when `createAnchor` throws (for example NotTrackingException) **[C]**.

## (b) Ranked fixes

| # | Change (exact API, place in our code) | Expected effect | Risk | Effort |
|---|---|---|---|---|
| 1 | **Make FIXED focus stick.** In the `SafeARSceneView` super call (ArCircle.kt:272), pass for the `onSessionResumed` argument (the 2nd `null` after `sessionConfiguration`) `{ s -> s.configure(s.config.apply { focusMode = Config.FocusMode.FIXED }) }`. It runs after SceneView's AUTO **[C]**. In the report (:205), print `session.config.focusMode` instead of the hard-coded "focus fixed". | Steadier tracking in dim light **[D]**+**[I]** | Low. Some devices cannot change focus mode (see FocusMode doc) | S |
| 2 | **Light.** Turn the torch on (`Config.FlashMode.TORCH`, :461) automatically, or prompt for it, when `LightEstimate.getPixelIntensity()` stays below about 0.2 for 2 s. First check `CameraCharacteristics.FLASH_INFO_AVAILABLE` for `session.cameraConfig.cameraId` **[D]** ([flash](https://developers.google.com/ar/develop/camera/flash/java)). Tell the owner that a second lamp works better. | Shorter exposures and more features **[I]** | Heat and battery; glare on glossy floors **[I]** | S |
| 3 | **Turn off SceneView's light estimator.** In the `SafeARSceneView` init: `lightEstimator?.destroy(); lightEstimator = null`. Pass `null` instead of `rememberMainLightNode` (:286). Keep AMBIENT_INTENSITY so :546 can still read the light level. | Ends a Filament `IndirectLight` built and never freed on every camera frame. Ends a main-light intensity that is multiplied by the estimate each frame (`ar/ARSceneView.kt:355-385`) **[C]**. Our pictures are almost certainly unlit (filamat inspection) **[I]**. | Low | S |
| 4 | **Pause before close; wait for the real close.** In the `onFrame` catch (:276), call `runCatching { session?.pause() }` before `onFault`. In `destroy()` (:277), after `super.destroy()`, poll the public `session` getter until it is null (10 s at most) on a background thread, and set a flag such as `ArDiag.closing`. Recovery (:234) and FaultPanel (:249) wait on that flag rather than a fixed 3 s / 2.5 s. ARCore docs: call pause() on the main thread, then close() on a background thread; close takes several seconds **[D]** ([Session](https://developers.google.com/ar/reference/java/com/google/ar/core/Session)). SceneView closes without pausing first (`ar/ARSceneView.kt:579-597`) **[C]**. | Restarts that work the first time; camera released cleanly | Low | M |
| 5 | **Snap big jumps, ease small ones.** Per AnchorNode, set `updateAnchorPose = false`. In `onUpdated` (exists in 2.3.0 **[C]**): if the anchor is TRACKING and moved less than 5 cm, call `worldTransform(anchor.pose.transform, smooth = true)`. Otherwise hide the node for about 300 ms, snap, and log the jump. | No slow "sliding" after a relocalization | Low–Medium | M |
| 6 | **Fixed draw order for floor layers.** On each floor `ImageNode`, call `setPriority(n)`, or `setGlobalBlendOrderEnabled(true)` plus `setBlendOrder(n)`. Both exist in 2.3.0 `components/RenderableComponent.kt` **[C]**. Spread the lifts to 1 cm or more. | Stops the layer flicker **[I]** | Low | S |
| 7 | **Draw at the camera rate.** Set `ArDiag.minFrameNanos = 32_000_000L` at thermal status 2 or above (:473), or always. Call `holder.surface.setFrameRate(30f, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT)` once **[D]** ([frame rate](https://developer.android.com/media/optimize/performance/frame-rate)). Create the View through `rememberView(engine) { SceneView.createView(engine).apply { antiAliasing = View.AntiAliasing.NONE; dithering = View.Dithering.NONE } }` (:285). | About half the GPU work; less heat **[I]** | Low | S |
| 8 | **Use real Instant Placement anchors.** At :499 and :513, use `hit.createAnchor()` on the `InstantPlacementPoint` from `Frame.hitTestInstantPlacement` instead of `Session.createAnchor` at a guessed point. It then refines to `FULL_TRACKING` **[D]** ([Instant Placement](https://developers.google.com/ar/develop/java/instant-placement/developer-guide)). Set `InstantPlacementMode.DISABLED` once placed, to save CPU **[D]**. Keep the "phone height" floor fallback. Show a status message when anchor creation fails (:509, :513). | Fewer floating or failed placements | Low | M |
| 9 | **Keep content within 8 m of an anchor.** For the whole Tree at Hall or Field scale, give each Sephirah's group its own anchor (`Session.createAnchor` at its planned world pose), or warn the user **[D]** ([anchors](https://developers.google.com/ar/develop/anchors)). | Less swing far from the operator | Low | M |
| 10 | **Fix the camera config.** Pass `sessionCameraConfig` (the `null` before `sessionConfiguration` at :272): `{ s -> s.getSupportedCameraConfigs(CameraConfigFilter(s).setTargetFps(EnumSet.of(CameraConfig.TargetFps.TARGET_FPS_30)).setDepthSensorUsage(EnumSet.of(CameraConfig.DepthSensorUsage.DO_NOT_USE)).setStereoCameraUsage(EnumSet.of(CameraConfig.StereoCameraUsage.DO_NOT_USE)))[0] }`. The list is guaranteed non-empty for 30 fps with DO_NOT_USE **[D]** ([camera configs](https://developers.google.com/ar/develop/java/camera-configs)). SceneView sets it before the first resume **[C]**. | Same config every run; easier to diagnose | Low | S |
| 11 | **Smaller textures.** Use 2048 px instead of 3072 for the circle and Tree floor (:374-376, :411). Lower the bitmap cache to about 60 MB (:317); bitmap pixels live in native heap on API 26+ **[I]**. | 56% fewer texels; shorter main-thread stalls **[I]** | Low (slightly softer art) | S |
| 12 | **Coach while tracking is lost.** When the camera is PAUSED, including with reason NONE (SceneView then reports `null`, `ar/ARSceneView.kt:518-520` **[C]**), show "hold still, point at detail". AnchorNode already hides itself when not TRACKING **[C]**. | Clearer for the user | None | S |
| 13 | **SceneView upgrade (decide later).** See (e). 2.3.4 swallows update() exceptions, so our fault catch would never fire. If adopted, add a "no new frame for 2 s" watchdog **[C]**. | — | Medium | M–L |

## (c) Settings for this S24

- **Camera: 30 fps.** ARCore's device list gives the Galaxy S24 only "Supports Depth API". It has no 60 fps or multi-resolution note **[D]** ([devices](https://developers.google.com/ar/devices)). An ARCore engineer reported that 60 fps runs hotter and does worse in low light **[D]** ([#604](https://github.com/google-ar/arcore-android-sdk/issues/604)).
- **Focus FIXED** (fix #1). **Depth DISABLED**: supported, but we have no use for it. **Plane finding HORIZONTAL** is right for floors and tables.
- **Light estimation:** AMBIENT_INTENSITY for our own light gauge only, with SceneView's estimator removed (fix #3). Torch when dim (fix #2).
- **Drawing:** 30 Hz in AR. Display hint `Surface.setFrameRate(30f, …DEFAULT)`. FXAA and dithering off.
  - Leave post-processing ON unless a side-by-side check looks right. Filament warns that turning it off "forgoes color correctness" **[D]** ([View.java](https://github.com/google/filament/blob/v1.56.0/android/filament-android/src/main/java/com/google/android/filament/View.java)).
  - MSAA, dynamic resolution, ambient occlusion and shadows are already off in SceneView's `createView` (`SceneView.kt` ~999-1030) **[C]**.
- **Sensors.**
  - The compass at SENSOR_DELAY_UI (current :307) is fine. Android merges listeners and treats each requested rate as a hint **[D]** ([sensors](https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview)); nothing documented says one rotation-vector listener lowers ARCore's IMU rate **[I]**.
  - The 200 Hz cap for registerListener under targetSdk 31+ is documented **[D]**. The #1779 reporter says ARCore already asks for 200 Hz and that adding `HIGH_SAMPLING_RATE_SENSORS` changed nothing **[D]**. Do not add the permission.
- **Phone:** Turn Samsung Power saving off during AR. A Samsung A56 report saw IMU delivery problems, and power saving affected its tracking stats ([#1799](https://github.com/google-ar/arcore-android-sdk/issues/1799)) **[D]**; that it applies to the S24 is **[I]**.

## (d) What to measure next, and how to extend the fault report

The current report is missing key evidence **[C]**:
- It has no stack trace (:209).
- `tracking` and `problem` keep only the last value.
- `frames` counts drawing callbacks (7077 in 119 s ≈ 60/s **[L]**), not camera frames.
- It keeps only the last 70 matching log lines.
- It runs `logcat` on the main thread before the session is paused (:276 → :193).

Add:
1. **The exception itself:** `e.stackTrace.take(15)` and `e.cause`, so the report shows whether it came from `Session.update`, `configure` or `createAnchor`. In [#1717](https://github.com/google-ar/arcore-android-sdk/issues/1717), FatalException came from createAnchor **[D]**.
2. **A 10-second per-camera-frame ring buffer, written at fault time.** Count a frame when `frame.timestamp` changes. Record:
   - camera-frame interval;
   - tracking state and failure reason;
   - our measured camera speed;
   - `frame.imageMetadata`: `getLong(ImageMetadata.SENSOR_EXPOSURE_TIME)`, `getInt(SENSOR_SENSITIVITY)`, `getFloat(LENS_FOCUS_DISTANCE)`, `getByte(CONTROL_AF_STATE)` (all exist in 1.58 **[C]**). These prove or disprove blur and lens movement;
   - pixel intensity;
   - number of TRACKING planes;
   - anchor jumps over 5 cm;
   - `PowerManager.currentThermalStatus` and `getThermalHeadroom(10)`.
3. **The session's real settings:** `session.config` (focus, flash, instant placement, light) and `session.cameraConfig` (fpsRange, imageSize, textureSize, cameraId, depth and stereo usage).
4. **A full-buffer log scan:** search the whole buffer, not the last 70 lines, and give counts plus first and last time for:
   - `Camera to IMU clock offset`, `FEATURE_DSP_CAM_IMU_DESYNC`;
   - `Failed to register sensor`, `desired_report_delay`;
   - `VioFaultDetector`, `Reset the map`, `LatestPoseTracker`, `kNotTracking`, `MLOC`, `adf_T_vio`.

   Run it on `Dispatchers.IO` after the pause.
5. **Main-thread stalls:** count gaps over 50 ms between `onFrame` calls.

**Experiments on the phone** (5 minutes each, same room): A current build; B with FIXED focus that actually holds; C = B + torch; D = B + a second lamp.
- Also do a still test: phone flat on a table for 30 s. A VIO speed above 0.2 m/s while it is still, or any clock-offset line, points to the device desync rather than our code **[I]**.
- Record a failing run with `Session.startRecording(RecordingConfig)` (exists in 1.58 **[C]**). Replay it with `setPlaybackDatasetUri` to test fixes without the room.

## (e) Open questions

- **Exact throw site.** Was the FatalException really thrown by `Session.update`? Without a stack trace it could also have come from the `onSessionUpdated` body or a node callback inside the same guard (:276).
- **Clock-offset lines.** Does this S24 on Android 17 log the camera-to-IMU offset lines seen on another S24 in [#1779](https://github.com/google-ar/arcore-android-sdk/issues/1779)? If it does, the cause is outside our app: report it upstream with the ring-buffer data.
- **Torch.** Does it help tracking on this phone? The flash guide promises only "visibility" **[D]**.
- **Play Services regression.** Could Play Services for AR 1.58.263130293 have a regression like [#1762](https://github.com/google-ar/arcore-android-sdk/issues/1762) (FatalException after an auto-update on a Samsung tablet)? Not known.
- **SceneView releases** (Maven Central: newest 4.79.0, 2026-12-02; 2.x line ends at 2.3.4) **[D]** ([metadata](https://repo1.maven.org/maven2/io/github/sceneview/arsceneview/maven-metadata.xml), [changelog](https://sceneview.github.io/docs/changelog/)):
  - **2.3.4.** Drop-in; ARCore 1.52, Filament 1.68.2. It catches update() exceptions and keeps running, and defers engine destruction. It does **not** fix the focus override or the light-estimator leak (diffed **[C]**).
  - **4.79.0.** Fixes the IBL leak (#1756), the focus reapply (#2573) and session-teardown ordering (#4771), and adds Fatal → recreate session **[C]**. It is a Compose-native rewrite with breaking changes, pins ARCore 1.57 (Gradle would resolve our 1.58, **[I]**), and the changelog says nothing about Android 17.
  - Recommendation: stay on 2.3.0 with fixes 1–12, then try 4.79 in a branch.
- **MLOC/adf lines.** Is my reading right, and do the "Changes of translation" values mean a world-frame jump? Only Google can say: the lines are undocumented.
