# FirebaseAgent (NexusAI Studio)

A modern, multimodal Android AI assistant built with **Jetpack Compose**, **Firebase AI Logic (Gemini)**, and **Clean Architecture (MVI)**. FirebaseAgent brings real-time chat, voice-to-text search, vision analysis, image generation/editing, audio understanding, and an INR-focused AI Travel Advisor into a single polished mobile app.

---

## Features

* **Conversational AI Chat:** Multi-turn chat powered by Gemini (`gemini-2.5-flash-lite`) via Firebase AI Logic, with automatic retry handling, live loading indicators, and smart keyboard dismissal.
* **Multimodal Vision Analysis:** Attach images directly inside regular Chat mode or switch to dedicated Vision Analysis mode to inspect, describe, and ask questions about photos.
* **Image Modification & Generation:** Generate new images or transform attached bitmaps using natural language prompts.
* **Audio Understanding & Voice Search:** Record or attach audio clips for transcription, acoustic summary, and Q&A—plus a floating mic button for quick voice-to-text queries.
* **Holiday Travel Advisor:** Structured JSON itinerary planner generating realistic, day-by-day travel plans and budget breakdowns **strictly in INR (₹)**.
* **Cloud History & Auth:** Firebase Authentication paired with Cloud Firestore (`users/{userId}/ai_history`) deployed in `asia-south1` (Mumbai) for low-latency persistence.
* **App Check Security:** Integrated Firebase App Check (debug token support for local development) to protect backend resources.

---

## Tech Stack

* **UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
* **Architecture:** MVI (Model-View-Intent), Clean Architecture, Repository Pattern
* **DI & Async:** Hilt, Kotlin Coroutines & Flow
* **Backend & AI:**
    * Firebase AI Logic (Gemini Developer API)
    * Firebase Authentication
    * Cloud Firestore (`asia-south1`)
    * Firebase App Check
* **Serialization:** Kotlinx Serialization (for structured Travel Advisor itineraries)

---

## Project Structure

```text
com.vinodsakala.firebaseagent/
├── di/                         # Hilt modules (FirebaseModule, etc.)
├── core/
│   └── theme/                  # NexusAITheme (colors, typography)
├── data/
│   └── repository/             # FirebaseAIRepositoryImpl (Gemini & Firestore)
├── domain/                     
│   └── model/                  # Models (ChatMessage, HolidayItinerary, AiFeatureMode)
└── presentation/
    ├── auth/                   # Login, Register, Splash screens & AuthViewModel
    ├── dashboard/              # Main multimodal chat UI & DashboardViewModel
    ├── travel/                 # TravelAdvisorScreen & TravelAdvisorViewModel
    └── splash/                 # Splash Screen
```

---

## Getting Started

### Prerequisites
* Android Studio (Ladybug or newer)
* JDK 17+
* A Firebase project with Billing or Free Tier configured

### Setup Instructions

1. **Clone the repository:**
   ```bash
   git clone https://github.com/sssvrock/FirebaseAgent.git
   cd FirebaseAgent
   ```

2. **Connect Firebase:**
    * Create a project in the [Firebase Console](https://console.firebase.google.com/).
    * Register your Android app using package name: `com.vinodsakala.firebaseagent`.
    * Download `google-services.json` and place it inside the `app/` directory.

3. **Enable Required Firebase Services:**
    * **Authentication:** Enable Email/Password (or your preferred sign-in provider).
    * **Cloud Firestore:** Create a database (recommended region: `asia-south1` Mumbai) and publish the security rules:
      ```javascript
      rules_version = '2';
      service cloud.firestore {
        match /databases/{database}/documents {
          match /users/{userId}/ai_history/{messageId} {
            allow read, write: if request.auth != null && request.auth.uid == userId;
          }
        }
      }
      ```
    * **Firebase AI Logic:** Enable the Gemini Developer API in **Build -> AI Logic**.
    * **App Check:** Register your debug token from Logcat under **Build -> App Check** when running debug builds.

4. **Build & Run:**
    * Sync Gradle and run the app on a physical device or emulator with internet access.

---

## Notes on API Quotas & Features

* **Google Search Grounding:** Live web lookups (e.g., real-time weather or gold rates) via `Tool.googleSearch()` typically require a **Pay-as-you-go / Blaze billing** plan in Google AI Studio / Google Cloud. Standard free-tier projects work with chat, vision, audio, and itinerary generation without search grounding attached.
* **Streaming Stability:** For maximum reliability on mobile connections, chat responses use non-streaming `chatSession.sendMessage()` with exponential backoff on transient `ServerException` (503) responses to prevent mid-sentence cutoffs.

---

## Screenshots

|      Gemini Chat      | Vision Analysis | Travel Advisor (INR) |
|:---------------------:| :---: | :---: |
| *![img.png](img.png)* | *![img_1.png](img_1.png)* | *![img_2.png](img_2.png)* |

---

## License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.