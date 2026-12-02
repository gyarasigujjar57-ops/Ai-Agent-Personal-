# Third-party open-source notices

## Open Jarvis Android project
- Repository: https://github.com/tokenarc/open-jarvis
- License: MIT
- Use in BHARAT JARVIS: accessibility-service design reference. The screen-text bridge in this app is a limited, user-initiated adaptation; it does not import the upstream agent executor, socket bridge, notification listener, or auto-proceed confirmation logic.
- Copyright notice: Copyright (c) 2024 TokenArc
- The upstream MIT license is available in the repository LICENSE file.

## sherpa-onnx
- Repository: https://github.com/k2-fsa/sherpa-onnx
- License: Apache-2.0
- Evaluated for offline speech recognition. Not yet linked into the APK: the upstream Android AAR instructions require building the JNI library from its Android release archive, and a Hindi acoustic model must also be packaged/downloaded. Do not describe offline STT as implemented until both are integrated and tested.


## Android voice assistant components (adapted)
- Repository: https://github.com/judejulius/jarvis
- License: MIT
- Copyright: Copyright (c) 2026 Mohammad Joud Julius
- Files adapted into BHARAT JARVIS: `VoiceInput.kt`, `MicGain.kt`, and `ModelDownloader.kt`.
- Purpose: on-device sherpa-onnx wake-word detection, microphone recovery/gain handling, and downloading/unpacking the upstream wake-word model. Adapted package names and lifecycle wiring are maintained in BHARAT JARVIS.
- The upstream project is not copied wholesale. Its phone agent, UI, and account workflows are not represented as integrated by this notice.
