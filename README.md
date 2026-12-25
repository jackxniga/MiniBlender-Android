# MiniBlender-Android

A touch-first, lightweight 3D editor for Android. This project is an independent Android application inspired by common 3D-editor workflows; it is **not** a repackaged copy of Blender and does not currently embed Blender's native engine.

## Compatibility target

- Android 10 and newer (minimum SDK 23)
- Java-only app layer; no native `.so` libraries are currently required
- Intended to install on 32-bit ARM (`armeabi-v7a`) and 64-bit ARM Android devices
- Small-memory devices are a priority; performance depends on the phone and scene complexity

Because the current app has no native ABI-specific libraries, Android can run its DEX bytecode on supported 32-bit and 64-bit Android runtimes. The generated APK still needs to be installed and tested on a real 32-bit Android device before claiming device-level compatibility.

## Current features

- Touch viewport with orbit, move, rotate and scale modes
- Pinch-to-zoom and optional grid
- Add cubes and spheres, duplicate and delete objects
- Solid, material-style and wireframe viewport previews
- Undo and redo
- Save the current scene locally
- Export a basic OBJ mesh file
- Store and preview simple rotation keyframes

## Build with GitHub Actions

1. Open the **Actions** tab in this repository.
2. Select **Build MiniBlender APK**.
3. Choose **Run workflow** (or push a commit to `main`).
4. Download the `MiniBlender-APK` artifact from the completed run.

The workflow runs `gradle assembleDebug` and uploads the debug APK from `app/build/outputs/apk/debug/`.

## Roadmap

1. Validate install and touch performance on Android 10 / ARMv7 hardware.
2. Improve scene selection, transforms, mesh editing and project file handling.
3. Expand animation controls and add a more capable lightweight renderer.
4. Investigate a separately built native Blender-based engine only if its Android, ABI, graphics-driver and memory requirements can be met.

A full Blender port is a much larger native C/C++ cross-compilation project. It cannot be made 32-bit-compatible merely by renaming or repackaging an existing 64-bit Blender APK.

## License

The app's source and third-party dependencies must retain their respective licenses. Blender is a separate upstream project; this repository does not claim to be an official Blender release or be affiliated with the Blender Foundation.
