# MARAN AI — Complete Personal AI Agent

**Developed by MARAN TECH**

MARAN AI is a native Android personal AI agent written in **Java** with **XML layouts**, **Material Design 3**, **dark glassmorphism UI**, and the **Gemini Interactions API** — built with automated **GitHub Actions** APK builds so no laptop or local Android Studio is required.

---

## Core Features

### 1. AI Brain & Autonomous Engine
- **Gemini Interactions API** (`https://generativelanguage.googleapis.com/v1beta/interactions`) with selectable models (`gemini-helium`, `gemini-4-neon`, `gemini-4-carbon`, `gemini-3.5-flash-lite`)
- **Multi-step autonomous tool execution** via Gemini function calling (`ToolRegistry`)
- **6 Specialist Personas**: General AI, Researcher, Planner, India Life, Device, Dev / Git
- **Web Research & Summarization** with Google Search grounding and source citations
- **Voice Assistant (`VoiceActivity`)** using Android `SpeechRecognizer` and `TextToSpeech` with an animated neural orb (`OrbVisualizerView`)
- **Emergency Stop** button available in the top header and Voice screen to halt agent loops and cancel scheduled reminders immediately

### 2. Connect Hub (25 Modular Services)
- **Social**: Instagram, WhatsApp Business, Telegram, Discord
- **Google**: Gmail, Calendar, Drive, Maps, Photos, YouTube
- **Productivity**: Notion, Slack, GitHub, Google Tasks
- **Entertainment**: Spotify, YouTube Music
- **India Services**: Zomato, Swiggy, Blinkit, BigBasket, Zepto, Uber, Rapido, MakeMyTrip, BookMyShow

> **No fake connections**: Services with official token APIs (GitHub, Telegram, Notion, Slack, Discord) verify credentials live via HTTP before marking `CONNECTED`. Services requiring full OAuth or without open personal APIs honestly provide official API docs, Android app launch, or safe share-sheet workflows.

### 3. Automation, Personal Memory & Android Control
- **AI Task Manager** with multi-step plans & progress bars
- **Daily Schedule** & **Goal Tracking**
- **Custom Commands** (one-tap trigger prompts)
- **Background Reminders** via Android `WorkManager`
- **Persistent Personal Memory** stored locally in SQLite and injected into AI prompts
- **Execution Logs** with bounded history (last 300 entries)
- **Permitted Android Controls**: Launch installed apps, open URLs, Android Share sheets, device Settings shortcuts, optional `NotificationListenerService`, and safe file selection via Storage Access Framework (SAF)

### 4. Security & Privacy
- **Encrypted API Key & Token Vault** via AndroidX `EncryptedSharedPreferences` (`AES-256-GCM`)
- **Zero hardcoded secrets** — API keys are entered in **Settings** on the device
- **Confirmation Gate**: Always asks explicit user approval before sending external message drafts, sharing content, deleting data, or opening order/booking apps (plus optional strict mode for Settings shortcuts)
- `android:allowBackup="false"` and `android:usesCleartextTraffic="false"`

---

## Project Structure

```
MARAN-AI/
├── .github/workflows/android.yml      # Automatic APK build & unit tests
├── app/src/main/java/com/marantech/maranai/
│   ├── MaranApplication.java          # App singletons & emergency stop
│   ├── ai/                            # GeminiClient, AgentEngine, VoiceController, SpecialistRouter
│   ├── androidcontrol/                # DeviceControlManager (permitted intents & settings)
│   ├── automation/                    # ToolRegistry, TaskPlanner, BackgroundScheduler, ReminderWorker, NotificationListener
│   ├── data/                          # Models, MaranDatabase (SQLite)
│   ├── integrations/                  # IntegrationCatalog (25 apps), IntegrationManager (live verify)
│   ├── security/                      # SecureKeyStore, PermissionManager, ConfirmationGate
│   └── ui/                            # MainActivity, Dashboard, Chat, Voice, ConnectHub, Automation, Memory, Settings, OrbVisualizerView
├── app/src/main/res/                  # Dark glassmorphism XML layouts, drawables, theme
└── app/src/test/                      # JUnit unit tests
```

---

## Automatic APK Build (GitHub Actions)

Every push to `main` automatically:
1. Checks out the repository
2. Installs JDK 17 (Temurin) & Android SDK 35
3. Configures Gradle 8.8
4. Runs `./gradlew testDebugUnitTest`
5. Builds `./gradlew assembleDebug`
6. Uploads **`MARAN-AI-debug-apk`** artifact (retained for 30 days)

Download your APK from **GitHub → Actions → latest successful workflow run → Artifacts → `MARAN-AI-debug-apk`**.

---

## Getting Started (On Your Phone)
1. Download & install `app-debug.apk` from GitHub Actions artifacts.
2. Open **MARAN AI** → tap the **Settings** gear icon (top right).
3. Paste your **Gemini API key** (stored locally in encrypted Android Keystore).
4. Tap **Save & Test** to confirm live connectivity.
5. Grant **Microphone** / **Notifications** permissions as desired.

---

*Built by **MARAN TECH**.*
