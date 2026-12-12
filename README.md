# Stonic AI Remote — All-in-One Background Voice Assistant

An Android (Kotlin + Jetpack Compose) holographic voice AI assistant inspired by the **Stonic AI Remote** HUD design, capable of running in the background and executing everyday phone and PC actions using **English**, **বাংলা (Bengali)**, and **Banglish** voice or text commands.

## Features

- **Futuristic Stonic HUD Dashboard**
  - **AI Agents & Workflows**: Customizable quick-action AI cards.
  - **PC Online Status Widget**: Connects to your PC over LAN via the optional [stonic_pc_bridge.py](pc-companion/stonic_pc_bridge.py) bridge.
  - **Circuit HUD Tabs**: `CHARACTER` (persona, voice speed/pitch, language, call label), `SETTINGS` (Gemini API key, background mode, PC URL), `SESSIONS` (voice/text command history + live command input).
  - **Animated Holographic Companion + `CALL BABE` Live Voice Mode**.
  - **To-Do List & Notes**: Persistent local storage, controllable both via UI and voice commands.
- **Background Voice Automation (`VoiceAssistantService` + Quick Settings Tile)**
  - Runs as a persistent Android Foreground Service (`microphone`) with notification controls (`Speak Now` / `End Call` / `Stop`) and a Quick Settings tile (`Stonic AI`).
  - Optional continuous hands-free loop and auto-start on boot.
- **All-in-One Device Actions (Offline NLU + Optional Gemini AI)**
  - **Phone Calls**: `"Call Mom"`, `"মা কে কল দাও"`, `"Rahim ke call dao"`
  - **SMS & WhatsApp**: `"Send WhatsApp to Rahim saying hello"`, `"রহিমকে মেসেজ দাও আমি আসছি"`
  - **Play Music / Songs**: `"Play Arijit Singh"`, `"গান চালাও"`, `"gaan chalao"`
  - **To-Do & Notes**: `"Add todo buy milk"`, `"টুডু যোগ করো বাজার"`, `"Take a note ..."`
  - **Open Apps, Alarms, Timers, Flashlight & Web Search**: `"Open YouTube"`, `"Set alarm 6:30 am"`, `"Flashlight on"`, `"Search ..."`
  - **PC Remote Commands**: `"PC lock"`, `"PC status"`

## Build & Test

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.
