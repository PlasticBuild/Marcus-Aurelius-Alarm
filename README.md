# Stoic Dawn

Stoic Dawn is an Android 8.0+ alarm that reads from Marcus Aurelius's
*Meditations*. On first launch, choose between 40 verbatim excerpts from
[George Long's public-domain English translation](https://classics.mit.edu/Antoninus/meditations.html)
and 12 plain-English adaptations. The George Long translation is selected by
default. Tap the current reading style on the main screen to change it anytime.

The alarm starts with a chime, then reads the passage and repeats until
dismissed or five minutes have passed. You can set one alarm, either one-time
or daily. The bundled recordings work offline.
The Meditations collection advances only on scheduled alarms and cycles through
all 40 passages before restarting. The 10-second test plays a sample.

To try playback, open the app, allow notifications, tap **Test alarm in 10 seconds**,
and lock the screen. Use **Dismiss** on the alarm notification or open the app
and use **Dismiss ringing alarm**. On Android 12 or 12L, enable **Alarms & reminders**
if prompted.

## Build from source

Install JDK 17 or newer, Android SDK Platform 35, Build Tools 35.0.0, and ZIP.
Set `ANDROID_HOME` to the SDK and `STOIC_KEYSTORE` to the absolute path to your
own signing keystore. Run `./build.sh`. The APK is written to `build/Stoic-Dawn.apk`.
Android requires the original signing key for in-place updates. The supplied APK's
private signing key is excluded from this archive.

The Ogg recordings and display text are already in `res/raw`. The bundled
voice is Kokoro 82M v1.0's British English `bm_george` voice, rendered at a
slower pace with a slight pitch reduction. The app ships only the recordings.

To regenerate them, install `kokoro-onnx==0.6.1` and FFmpeg with libvorbis.
Download `kokoro-v1.0.int8.onnx` and `voices-v1.0.bin` from the
[Kokoro ONNX v1.0 model files](https://github.com/thewh1teagle/kokoro-onnx/releases/tag/model-files-v1.0).
Run `python3 render_audio.py /path/to/kokoro-v1.0.int8.onnx /path/to/voices-v1.0.bin`.
The original [Kokoro model](https://huggingface.co/hexgrad/Kokoro-82M) is released under Apache 2.0.

## License

The [PlasticBuild Source-Available License 1.0](LICENSE) permits free personal and internal business use. You may share original or modified versions for free with corresponding source, attribution and the same license. Selling either version, including in a paid bundle, requires separate written permission. Third-party materials retain their own terms.
