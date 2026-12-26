# Saathi 1.7 • Android 8 or newer

## Android voice input

Install Saathi-1.7.apk over your current version. Open Setup → Voice input. Select Android system default on the Realme, or select an installed voice service by name on the Echo. Selection applies immediately and affects Saathi only. Select EN or हिन्दी, grant microphone permission and test Tap to speak before enabling Alexa. Say “set a timer for five minutes” or “पाँच मिनट का टाइमर लगाओ”.

Saathi 1.7 does not use Groq for voice recognition. There is no daily speech limit in Saathi. The selected Android recognizer handles audio and may require internet or language downloads. The system default uses the device setting. With a blank default and just one installed recognizer, Saathi tries that service directly. If a chosen provider disappears, select another one.

### Google on Echo Show 5

[Speech Recognition & Synthesis from Google](https://play.google.com/store/apps/details?id=com.google.android.tts) offers both speech input and output. Google software is not bundled. Check the actual Android version and supported architectures before installing. Use a compatible official distribution where available. Third-party screenshots do not verify the package or signature. An ARM64-only APK will not work on a 32-bit Android installation.

With just the Echo connected, run the following from platform-tools in PowerShell.

```powershell
.\adb.exe shell getprop ro.build.version.release
.\adb.exe shell getprop ro.product.cpu.abilist
.\adb.exe shell cmd package query-services --brief -a android.speech.RecognitionService
.\adb.exe shell cmd package query-services --brief -a android.intent.action.TTS_SERVICE
```

After installation select the Google service in Saathi's Voice input list if available. Test it with speech. Successful installation alone does not guarantee that the service can run on a particular LineageOS build. If only Dicio is listed, Google input is unavailable to Saathi. For spoken replies select Google under Android Settings → Text-to-speech output and test a sample. Keep Dicio and eSpeak until both tests work. If you have a saved ElevenLabs key, remove it by entering a single minus sign in Setup → Optional → ElevenLabs and saving.

An alternative on Android 9+ ARM devices is [Whisper by woheller69](https://f-droid.org/packages/org.woheller69.whisper/). Its [developer](https://github.com/woheller69/whisperIME) documents an initial download of about 435 MB, then offline operation. The multilingual model may be slow or run out of memory on 1 GB. It has not been tested on this Echo.

### Listening while music plays

Say Alexa, wait for the music to pause and the listening cue, then speak. Detection itself still has to work over the playing song. Saathi checks for active music and uses Android media keys to pause before listening and restore playback after a normal command, timeout or cancellation. Next and previous allow resume. Play, pause, stop music or a new search control playback directly. A failed search may leave music paused. The active player must respond to media keys. Other media apps or a change of player during the command may affect this. Saathi never requests notification access.

### Optional services

No keys are required for Android speech, timers or music control. Existing keys are preserved. In Setup → Optional, a Groq key plus the Ask checkbox sends explicit text questions only, up to 30 per day. Try “Ask why the sky is blue”. No live web data. ElevenLabs is optional for spoken replies, limited locally to 9,000 characters per calendar month. Provider quotas and pricing may differ. Enter a minus sign in a key field to remove that key. Leave the fields empty to keep current settings.

## Realme first, then Echo Show 5

1. Install SimpMusic and confirm it can play on its own. This build was tested with the [SimpMusic 2.9.0 FOSS release](https://github.com/maxrave-dev/SimpMusic/releases/tag/v2.9.0), package `com.maxrave.simpmusic`. Any installed system text-to-speech engine can read replies. eSpeak is optional.
2. Copy Saathi-1.7.apk to the phone and open it, or put it next to adb.exe and run the following in PowerShell. Use the serial from the first command to select the intended device.

   ```powershell
   .\adb.exe devices
   .\adb.exe -s SERIAL install -r .\Saathi-1.7.apk
   ```

3. Open Setup, enter your city, and save. Tap EN or हिन्दी to switch speech input and replies. Tap to speak and allow microphone access while using the app. Tap Cancel to stop. Optional hands-free mode is described below.
4. If tapping shows a recognizer error, check your internet connection, microphone access and installed voice input provider. The direct path uses Android RecognitionService. The fallback uses RECOGNIZE_SPEECH. eSpeak only reads replies. Check installed handlers with the command below. A keyboard with dictation can also fill the command field. If speech input is unavailable, use the controls or type.
   
   ```powershell
   .\adb.exe -s SERIAL shell cmd package query-activities -a android.speech.action.RECOGNIZE_SPEECH
   ```

5. Try a 15-second timer. Allow notifications and Alarms & reminders if prompted, then repeat the command after each permission. Check alarm volume and the default alarm tone. Test an alarm a few minutes ahead with the screen off before relying on it. Verify both devices separately. Realme battery settings or LineageOS restrictions may affect alerts.

## Wake word • Alexa

1. Open Setup, tick Wake word • Alexa, then Save. Allow microphone access while using the app and allow notifications. Wake mode starts only after you enable it. It uses the selected Android speech service.
2. Wait about two seconds for startup. Say **Alexa**, pause for the beep, then say **set time for five minutes**. Select हिन्दी for Hindi commands and try **Alexa**, then **पाँच मिनट का टाइमर लगाओ**. Keep media volume audible. If the recognizer also plays a start tone, wait for it to finish.
3. Press Home to leave it running. Expand Saathi’s microphone notification and tap Stop listening, or uncheck the wake word in Setup and save. Re-enable after restarting the device, swiping away the task, or if Android stops the service. Stop wake mode before using a different speech app if the microphone is busy.

The wake model checks short, overlapping audio frames locally. No microphone recording is written to storage by Saathi. After activation the selected recognizer may send speech online. False triggers are possible, including from a TV. People nearby can issue commands without unlocking the device. This feature has no speaker authentication. Leave it off in private settings. Continuous listening uses battery and a partial wake lock. In a single Android 11 emulator sample the app used about 37 MiB PSS with listening on. That excludes the external speech service and player.

On LineageOS, eSpeak alone cannot recognize speech. Wake mode requires a working Android RecognitionService. Try manual direct voice input first. Some Android builds or battery managers restrict locked-screen or background recognition. Actions requiring a picker, new permission, replacing an existing timer or opening a saved link need the app on screen. Background music queries use SimpMusic search directly. This is local wake detection for Saathi. No Amazon account or Alexa cloud integration is involved.

## Try these commands

| English | हिन्दी |
|---|---|
| Play white noise | बारिश की आवाज़ बजाओ |
| Pause / Resume | रोको / चलाओ |
| Next song / Previous song | अगला गाना / पिछला गाना |
| Set a timer for five minutes | पाँच मिनट का टाइमर लगाओ |
| Stop timer | टाइमर बंद करो |
| Set alarm for 7:30 am | सुबह ७:३० बजे अलार्म लगाओ |
| Cancel alarm | अलार्म बंद करो |
| Weather in Delhi | दिल्ली का मौसम बताओ |
| Air quality in Jaipur | जयपुर की हवा की गुणवत्ता |

Use a numeric time with AM/PM or a 24-hour time. Set multiple one-time alarms, one per distinct time, and a single countdown up to 24 hours. The app asks before replacing a timer. Tap Alarms to see scheduled dates and times, add one with the time picker, or select an entry to cancel. Try Show alarms, Cancel my 7 AM alarm, अलार्म दिखाओ or सुबह सात बजे का अलार्म बंद करो. With several alarms, Cancel alarm opens the list. When one rings, Stop alarm dismisses it without clearing future alarms. For alarms the time shown is the next local occurrence. Say set time for 5 min or पाँच मिनट का टाइमर लगाओ for a countdown. Requests like alarm in 5 minutes create a timer. Use Stop timer to cancel it. Saathi controls its own alerts only. Stop dismisses ringing alerts, otherwise it pauses the active media player. Ringing stops automatically after five minutes. Recheck alerts after a reboot, clock change, force stop or permission change. Timers use elapsed time, including device sleep. After a reboot they recover from the saved wall-clock deadline.

Music keys target the current Android player. Start SimpMusic first if another player responds. Search uses SimpMusic's MediaBrowser service. A match depends on its search results and network. For a favorite, enter a name and YouTube link in Setup, then say “play” followed by that name. Save only the name to remove the shortcut. Favorites open a link in SimpMusic, which may switch screens.

## Privacy and cost

No embedded AI key, ads, analytics SDK, location permission, accessibility access or notification-reading access. Command matching is local and rule-based. The selected Android recognizer receives your speech and may send audio online depending on its settings. Saathi allows network recognition and does not save audio. The selected TTS engine receives reply text. City queries and city coordinates go to [Open-Meteo](https://open-meteo.com/) over HTTPS. The first matching city is used, so check the displayed name and country. The timestamp is local to the selected city. For Indian cities the app estimates Indian AQI using [CPCB breakpoints](https://cpcb.nic.in/displaypdf.php?id=bmF0aW9uYWwtYWlyLXF1YWxpdHktaW5kZXgvQWJvdXRfQVFJLnBkZg%3D%3D) and hourly [Open-Meteo / CAMS model data](https://open-meteo.com/en/docs/air-quality-api). This estimate may differ from official station measurements. It uses the highest sub-index from 24-hour PM2.5, PM10, NO2, SO2 and 8-hour CO and ozone averages. Ammonia and lead are excluded. Values above 400 are reported as severe without extrapolating. Other countries retain the US scale. Music queries go to SimpMusic. Streaming, player caches and external voice models use additional resources.

## Emulator checks

Version 1.7 passed 149 Java checks and installed over 1.6. On Android 11 the emulator used SimpMusic 2.9.0 and a test recognition service with simulated transcripts. Playback paused during recognition, resumed after a timer request, stayed paused after a pause request and stayed paused during a subsequent weather request. A tap with wake mode enabled exercised the same listening handoff used by Alexa. This did not test physical microphone accuracy, the Google APK, or Echo firmware.

Version 1.6 installed over 1.5. All 139 Java checks passed. A separate emulator build used synthetic audio, mock API responses and dummy credentials. It exercised English and Hindi command handling, response audio playback and caching, key encryption, local caps and question isolation. The emulator audio driver restarted once in early testing. Repeat handoffs passed after an additional release delay. No live API credentials were used. Recognition and voice quality, account eligibility and real hardware performance remain unverified.

Version 1.5 installed over 1.4. In the Android 11 emulator the release started the microphone service, paused capture during a manual command, resumed capture and stopped via the notification. A separate model test recognized synthetic Alexa speech and stayed below threshold for silence and a synthetic Hello there. A separate test build fed the synthetic wake sample to the detector in the background and used a simulated Hindi speech service to set a timer. Test audio and the mock service are excluded from the APK. Real microphone distance, voice accents, speaker playback, acoustic echo, and screen-off behavior on your devices are unverified. All 127 previous Java checks passed.

Version 1.4 passed 95 command checks, 23 AQI checks and 9 countdown display checks. The emulator verified three simultaneous alarms, targeted cancellation, ringing and dismissal with the other alarms and timer intact, and Noida AQI. Version 1.3 verified the scheduled five-minute interval and a five-second timer through ringing and stopping. Physical voice input and reboot recovery were not tested in this update.

Version 1.2 installed over 1.1 in the emulator. Noida returned the same Indian estimate in English and Hindi. 23 AQI checks and 74 command checks passed. Voice capture was unchanged and was not retested in 1.2.

Version 1.1 installed over 1.0. Microphone denial showed alternatives. After granting permission, a test RecognitionService supplied English and Hindi transcripts which set an alarm and timer. This test used no TTS engine and did not capture live audio. The other checks below were run during 1.0 development. Android 11 x86_64 reported 998,112 kB total RAM. Tested at 960 × 480 and checked portrait at 480 × 960. The app measured about 23–36 MiB PSS across samples, excluding SimpMusic, the speech recognizer and TTS. Cold launch of 1.1 took 516 ms in one emulator run. These samples are not device limits.

- Verified SimpMusic search and playback of white noise, pause/resume state, and next/previous metadata changes.
- Verified a short timer and a scheduled alarm activated Android alarm audio and could be stopped. Verified weather and US AQI requests and saving the default city.
- Simulated Hindi and English recognizer transcripts through the speech button. eSpeak NG 1.52.0 logged successful synthesis for both. The emulator ran without speaker output. Physical microphone recognition and audible quality were not tested.
- 74 parser checks passed. APK signature schemes v2 and v3 verified. No independent security audit.
- Not verified on physical hardware, Android 12+ permission screens, extended idle, reboot, notification action, or favorite-link playback. The app does not guarantee alarm delivery. Keep an independent alarm for important events.

## Wake model and runtime

The Alexa file was supplied by you. It is byte-identical to the [openWakeWord v0.5.1 release](https://github.com/dscripka/openWakeWord/releases/tag/v0.5.1). The supplied file and embedding model are unchanged. The separate mel model has its default input length set to 1760 for Android. Model credits and licenses are bundled under assets. The pretrained models are [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/) for noncommercial use. TensorFlow Lite and TensorFlow Lite API 2.16.1 are bundled under vendor with Apache 2.0 notices. Supported CPU architectures are arm64-v8a, armeabi-v7a and x86_64.

## Build from source

The source ZIP includes plain Java and a Windows PowerShell build script. Use a JDK with javac, jar and keytool on PATH (tested with JDK 23), Android SDK Platform 35 and Build Tools 35.0.0. Set ANDROID_HOME to your SDK folder. In a fresh PowerShell session in the extracted folder, run the following.

```powershell
javac -encoding UTF-8 -d checks src/Command.java src/IndiaAqi.java src/DurationText.java src/ResumeRule.java src/SpokenText.java test/SpeechChecks.java test/Checks.java test/AqiChecks.java test/TimerChecks.java
java -cp checks in.saathi.voice.Checks
java -cp checks in.saathi.voice.AqiChecks
java -cp checks in.saathi.voice.TimerChecks
java -cp checks in.saathi.voice.SpeechChecks
$env:SAATHI_PASS = [System.Net.NetworkCredential]::new('', (Read-Host -AsSecureString 'Signing password')).Password
.\build.ps1
Remove-Item Env:SAATHI_PASS
```

Keep the generated saathi.p12 and password private and backed up for your own builds. The distributed APK is signed locally. The source archive excludes signing secrets. A differently signed build needs the old installation removed first, which erases settings and alerts. The test directory includes an emulator-only simulated recognizer and its manifest. They are excluded from the app build.

APK SHA-256 is 37c2c470d635b76b6b5317003744c8ad5a8d2017f6930809965bfb8ba5f01dfa.
