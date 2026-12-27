# Saathi v1.9.3

Saathi is a lightweight Hindi and English voice assistant for Android 8 and newer, including the first-generation Echo Show 5 running LineageOS.

## Install

Open the [Saathi v1.9.3 release page](https://github.com/AyushSGithub24/Saathi/releases/tag/v1.9.3) and download **Saathi-1.9.3.apk** under **Assets**. Open the APK on Android, or install from PowerShell with ADB.

    adb devices
    adb -s SERIAL install -r .\Saathi-1.9.3.apk

In **Setup → Voice input**, select an installed Android speech recognizer, grant microphone permission, and try **Tap to speak**. Select English or Hindi and enable **Alexa** in Setup for hands-free use. Wake detection runs on the device. The selected recognizer may process voice input online after activation. Spoken replies use the system text-to-speech engine by default. Speech engines and SimpMusic are installed separately.

## Commands

| Try saying | What Saathi does |
| --- | --- |
| “Pause music”, “next song”, or “play a song by name” | Controls or searches SimpMusic |
| “Increase volume to 100%” or “आवाज़ ५० प्रतिशत कर दो” | Adjusts media volume |
| “Turn Bluetooth on” or “ब्लूटूथ बंद कर दो” | Switches Bluetooth on Android 11. Saathi directs users on Android 12 and newer to system settings |
| “Set an alarm for tomorrow at 10 am” | Schedules a dated alarm in Saathi |
| “Set a timer for five minutes” | Starts a timer |
| “AQI in Noida” or “दिल्ली का मौसम बताओ” | Looks up air quality or weather |
| “How are you?” or “नमस्ते” | Replies locally |
| “Ask why the sky is blue” or “एक चुटकुला सुनाओ” | Uses an optional answer provider |

When the wake service is running, Saathi can handle timers, alarms, weather, and AQI from the background. Set a default city to ask for AQI or weather without naming one. Grant exact alarm and notification permissions if requested. Enable **Use Fossify Clock** to send supported timers and alarms to Fossify while Saathi is open. Background and explicit tomorrow alerts use Saathi’s scheduler. Dismiss Fossify alerts in Fossify.

Saathi pauses compatible media sessions while listening or speaking and resumes playback it paused when appropriate. Wake detection over loud music depends on the device and room.

## Gemini and Groq

Open **Setup → Optional services** to add your own keys. Leave a key field blank to keep the saved key or enter a single minus sign to remove it.

- **Gemini** answers questions and generates jokes in English or Hindi. The default caps are 20 requests per day and 300 per month. Both are editable and reset in UTC. These limits apply to this installation. Google manages project-wide quotas separately.
- **Groq** uses openai/gpt-oss-20b with a local cap of 30 questions per day. Enable the Groq Ask checkbox and **Use Groq for questions when Gemini reaches a limit** to allow fallback after a Gemini cap or HTTP 429 response. Groq can also answer when no Gemini key is saved. Jokes use Gemini if configured, and English has a public joke service fallback.
- **ElevenLabs** is optional for spoken replies and has a local cap of 9,000 characters per month.

Saathi stores API credentials using Android Keystore-backed encryption. Optional providers receive the text needed to answer or speak. Basic controls and greetings work without an API key.

## Build from source

Use a JDK and Android SDK Platform 35 with Build Tools 35.0.0. Set ANDROID_HOME and SAATHI_PASS in your local environment, then run the PowerShell build script.

    .\build.ps1 -KeyStore 'C:\path\to\your-signing-key.p12'

The build writes Saathi.apk. Keep signing keys and API credentials out of the repository. Updates to the distributed APK require the same signing key.

## Third-party notices

The included openWakeWord models are licensed under CC BY-NC-SA 4.0. TensorFlow Lite is licensed under Apache 2.0. See [the bundled notices](assets/NOTICE.txt) for attribution and details.
