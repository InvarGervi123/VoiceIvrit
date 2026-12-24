# 🎙️ VoiceIvrit

<div align="center">

**Speak Hebrew. Type anywhere. Stay offline.**

An experimental, privacy-first Android voice keyboard powered by [ivrit.ai](https://www.ivrit.ai/) and [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx).

![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Version](https://img.shields.io/badge/version-0.1.0--alpha-8B5CF6)
![Recognition](https://img.shields.io/badge/speech-Hebrew-6941C6)
![Privacy](https://img.shields.io/badge/recognition-100%25%20offline-167D54)
![Architecture](https://img.shields.io/badge/CPU-ARM64-344054)

**[Features](#-features) · [Installation](#-install-on-android) · [Build](#-build-from-source) · [Architecture](#-how-it-works) · [Roadmap](#-roadmap)**

</div>

---

> [!IMPORTANT]
> **Early alpha / experimental build.** The code compiles and the recognition model passed a desktop streaming-silence smoke test, but **live Hebrew recognition, battery usage, editor compatibility and overall usability have not yet been verified on a physical Android device.** Expect bugs.

## 💜 Why VoiceIvrit?

Android's built-in voice typing can misrecognize Hebrew, end dictation when you pause, or require switching to another screen. VoiceIvrit explores a different experience: **press once to start, speak naturally, pause whenever you want, and press again to stop**—without leaving the current text field.

### ✨ Features

| Capability | v0.1.0 |
| --- | --- |
| 🔤 Hebrew streaming recognition | ✅ Zipformer2 66M, int8 |
| 🔒 Fully offline inference | ✅ No internet permission |
| 🎙️ Manual start / stop | ✅ Silence does not end the recording session |
| ⌨️ Type in any compatible Android input field | ✅ Native Input Method Editor (IME) |
| 🔁 Update provisional words while speaking | ✅ Android composing text |
| 🇮🇱 Basic manual Hebrew and English keys | ✅ |
| 🗂️ Optional local transcript history | ✅ Off by default |
| 🔑 Password-field microphone protection | ✅ |
| 🪄 Context-aware LLM correction | ❌ Not implemented |
| 🎯 Predictive typing, swipe gestures, emoji picker | ❌ Not implemented |
| 🫧 Floating subtitles over other apps | ❌ Not implemented |
| 📱 Tested on a real handset | ⏳ Pending |

The keyboard does not replace Samsung Keyboard's microphone button. It is a **separate Android keyboard** which you enable and select in Android settings.

## 📲 Install on Android

The current development APK was produced separately from the source ZIP. **No APK is currently published in this repository's Releases tab.** To build an APK yourself, use the instructions below.

1. Install a trusted build of VoiceIvrit for **ARM64** Android 8.0+.
2. Open **VoiceIvrit** and grant microphone permission.
3. Tap **Enable keyboard**, then enable VoiceIvrit in Android's keyboard settings.
4. Select VoiceIvrit as the current keyboard through the Android input-method picker.
5. Open a text field in WhatsApp, Notes, ChatGPT or another compatible app.
6. Tap **🎙 התחלה**, speak Hebrew, and tap **■ סיום** when *you* decide to stop.

> [!NOTE]
> Dictation continues to listen during pauses **while the keyboard remains open**. It stops if you dismiss/switch the keyboard, change editors, type manually, or tap Stop. This is intentional; it is **not** a persistent background recorder.

## 🧠 How it works

```mermaid
flowchart TD
    A["🎙 Android microphone"] --> B["16 kHz mono PCM / AudioRecord"]
    B --> C["sherpa-onnx streaming runtime"]
    D["ivrit.ai Zipformer2-66M · INT8"] --> C
    C --> E["Provisional transcript"]
    E --> F["InputConnection.setComposingText"]
    C --> G{"Speech segment endpoint?"}
    G -->|Yes| H["Commit segment, reset recognizer stream"]
    H --> I["InputConnection.commitText"]
    G -->|No| B
    J["Manual Stop"] --> K["Flush final audio"]
    K --> I
    I --> L["Current Android text field"]
    I -.-> M["Optional on-device history"]
```

The streaming recognizer can finalize speech *segments* after silence **without terminating the microphone session**. The keyboard displays and replaces provisional recognition text using Android's composing interface instead of repeatedly appending duplicated words.

**Technology:** Java 17 · Android `InputMethodService` · `AudioRecord` · sherpa-onnx 2.0.4 · Zipformer2 66M streaming Hebrew (int8 ONNX) · Gradle / Android SDK 35.

## 🛠️ Build from source

**Requirements:** JDK 17+, Android SDK platform 35 and build-tools 35.0.0, Gradle 8.9 installed locally (the wrapper JAR is not checked in), shell utilities (`curl`, `sha256sum`, `unzip`).

```bash
git clone https://github.com/InvarGervi123/VoiceIvrit.git
cd VoiceIvrit

# Download verified/pinned speech models and native dependencies
bash scripts/download-dependencies.sh

# Build with Gradle
gradle assembleDebug
```

The source repository **intentionally excludes** the large model weights and binary runtime libraries. The download script retrieves exact versions and validates checksums in [`dependencies.sha256`](dependencies.sha256).

An Android SDK-only alternative (used for the original development build):

```bash
ANDROID_HOME=/path/to/android-sdk JAVA_HOME=/path/to/jdk17 bash scripts/build-apk.sh
```

Output: `build/sdk/VoiceIvrit-0.1.0-arm64.apk`.

> [!WARNING]
> Local debug-signed APKs are for testing. If you rebuild with a different signing certificate, Android may require uninstalling the previously installed build before installing the new one. Do not distribute a development debug key as a production signing identity.

## 🛡️ Privacy & security

- **No cloud dependency:** recognition runs on the device; the APK declares **no INTERNET permission**.
- **No audio archive:** raw microphone audio is not saved by the app.
- **Opt-in transcripts:** local history is disabled by default, stored in app-private storage and can be cleared in settings.
- **Sensitive fields:** microphone dictation is disabled in recognized password fields; history also respects the editor's no-personalized-learning flag.
- **Lifecycle-aware:** recording stops when the input view closes, the editor changes or manual keyboard entry begins.
- **Limitations:** like any keyboard, VoiceIvrit receives access to active text fields. Only install keyboards from sources you trust. The destination app may itself sync or upload the text you enter.

## 🧪 Verification status

| Check | Status |
| --- | --- |
| Java compilation / DEX conversion / APK packaging | ✅ Completed for development build |
| APK signature verification | ✅ Completed |
| ARM64 native libraries | ✅ Packaged |
| Desktop sherpa-onnx streaming silence test | ✅ Completed |
| Real spoken Hebrew quality | ⚠️ Not tested on physical Android |
| Galaxy S25 UI / microphone / editor tests | ⚠️ Not tested |
| Performance, battery and latency benchmarks | ⚠️ Not measured |

For optional desktop model smoke testing:

```bash
python -m pip install sherpa-onnx==2.0.4 numpy
python tests/model_smoke.py
```

## 🗺️ Roadmap

- [ ] Test on Galaxy S25 and fix Android lifecycle / input-method edge cases.
- [ ] Improve punctuation, correction, and Hebrew word segmentation.
- [ ] Make keyboard layout and spacing more polished and accessible.
- [ ] Add instrumentation tests, reproducible CI builds, and signed GitHub Releases.
- [ ] Benchmark real-world latency, accuracy, and power usage.
- [ ] Explore optional on-device contextual correction without compromising privacy.
- [ ] Support richer input languages and custom vocabulary.

Contributions, reproducible bug reports, and UX feedback are welcome. **Please avoid posting confidential dictated text in public issues.**

## 🙌 Credits

VoiceIvrit is an **independent community prototype** and is not an official ivrit.ai or sherpa-onnx application.

- **Hebrew speech model:** Zipformer2-66M by [Yakov Kolani / thewh1teagle](https://huggingface.co/thewh1teagle/zipformer2-66m-streaming-he), mirrored by [ivrit.ai](https://huggingface.co/ivrit-ai/zipformer2-66m-streaming-he), licensed **CC BY 4.0**.
- **Runtime:** [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx), Apache-2.0.
- **ONNX Runtime:** Microsoft and contributors, MIT.
- **Kotlin standard library:** JetBrains and contributors, Apache-2.0.

Full notices are in [`app/src/main/assets/licenses/`](app/src/main/assets/licenses).

## 📜 License

The repository includes an [Apache-2.0 LICENSE](LICENSE) for the application source. **Third-party model weights and libraries remain subject to their own licenses** as described above; the model is **CC BY 4.0**, not Apache-2.0.

---

<div align="center">

**Made for a simpler way to type in Hebrew.** 🇮🇱 💜

*Voice-first, not cloud-first.*

</div>
