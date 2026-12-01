# 🤖 TVA: Your Offline AI Smartphone Sidekick

Ever wished your phone could just *do the thing* when you ask it to—without sending your data to the cloud, draining your battery, or choking on a budget phone?

Meet **TVA** (Time Variance Authority? Maybe. Tiny Virtual Assistant? Definitely). It's an **offline-first Android AI assistant** that actually taps, scrolls, and navigates your phone using plain English, built to run smoothly even on humble **2 GB RAM** devices.

No cloud servers. No screenshots. No subscriptions. Just a tiny, surprisingly smart brain living right on your phone.

---

## 🧠 How Does It Work? (The Simple Version)

Most AI phone assistants take screenshots, upload them to a giant server, and guess where to tap. That's slow, heavy, and privacy-questionable.

TVA does things differently:
1. **It reads the phone's blueprint, not its pixels:** Using Android's `AccessibilityService`, TVA sees the actual buttons, text fields, and labels on your screen—zero screenshots or heavy computer vision required.
2. **A tiny brain with strict rules:** A quantized local micro-LLM (`llama.cpp`) translates your request into a structured action. We lock it down with a grammar file (`GBNF`) so it *literally cannot hallucinate* invalid commands.
3. **A bouncer for annoying popups:** Random "Rate our app!" or "Update now!" dialogs? `ScreenNormalizer` spots them and swats them away automatically.
4. **Patience before tapping:** `UIReadinessLatch` waits until a button actually exists, is visible, and stops moving before tapping it.
5. **Muscle memory:** Once TVA figures out how to do something (like searching in an app), it compiles that path into a reusable workflow in a local SQLite database so it's even faster next time.

---

## 🌈 The Glowing Screen Border (Your Phone's Mood Ring)

When TVA is working, it wraps your screen in a sleek, animated glowing border and gives you a draggable floating orb (tap it to expand controls, pause, or see what TVA is thinking):

| Color | What's Happening |
| :--- | :--- |
| 🔵 **Solid Blue** | **Cruising:** Actively tapping and navigating. |
| 🔵 **Pulsing Blue** | **Hold on...:** Waiting for the UI to finish loading or settle. |
| 🟡 **Amber** | **Swatting a fly:** Auto-dismissing an intrusive popup or banner. |
| 🟠 **Orange** | **Your turn!:** Paused at a sensitive gate (login, password, biometrics, or CAPTCHA) for you to handle. |
| 🟢 **Green** | **Nailed it:** Task completed successfully! |
| 🔴 **Red** | **Uh oh:** Something broke or you hit stop. |

---

## 🚀 Quick Start Guide

### 1. Grab the Brain (Model Download)
The local GGUF model is already cached in `assets/models/`, so you're probably good to go. If you ever need to re-download or verify it:
```bash
npm run download:model
```

### 2. Run the Tests
Make sure everything is healthy (all 7 test suites / 18 tests):
```bash
# Run the complete test suite
npm test

# Run TypeScript type checking
npm run typecheck
```

### 3. Build the Android App
Compile the debug APK using Gradle:
```bash
cd android
./gradlew assembleDebug
```

---

## 🔧 Under the Hood (For the Curious & Technical)

If you want to know *how* we crammed an AI agent into a 2 GB RAM phone without melting it, here's the architecture:

### 1. 100% Offline Inference (`llama.cpp` + GGUF)
- **Models:** Uses quantized micro-LLMs—**Qwen2.5-0.5B-Instruct-Q4_K_M** (469 MB, verified GGUF header in `assets/models/`) or **SmolLM2-360M-Instruct-Q4_K_M**.
- **Zero-Hallucination Output:** Constrained by **GBNF (Grammar-Based Context-Free Grammar)** (`intent_grammar.gbnf`) to guarantee valid JSON structured intents every single time.
- **Tight RAM Budget:** Runs comfortably within **350–395 MB RAM** using memory-mapped weights (`mmap`) and ephemeral KV cache eviction.

### 2. Screenshot-Free Accessibility Automation
- **Zero CV/OCR Overhead:** Powered by Android's `AccessibilityService` (`TVAAccessibilityService`).
- **`HierarchyFlattener`:** Traverses the view hierarchy, prunes invisible layout containers, and extracts clean interactive semantic nodes.
- **Screen Signatures:** Generates stable deterministic hashes for screens without any image comparisons.

### 3. Screen Normalizer & UI Readiness Engine
- **`ScreenNormalizer`:** Detects and auto-dismisses promotional banners, update dialogs, and permission prompts.
- **`UIReadinessLatch`:** Verifies node existence, visibility, enabled state, and hierarchy stabilization before any touch action (`ActionDispatcher`) fires.
- **Safety First:** Cleanly halts and hands control back to you on security-sensitive gates (logins, biometrics, CAPTCHAs).

### 4. Floating Assistant & Native Overlay
- Built natively via Android `WindowManager` (`TYPE_APPLICATION_OVERLAY`).
- **Collapsed Mode:** Draggable glowing circular orb (`FloatingOrbView`).
- **Expanded Mode:** Translucent control HUD with live progress, pause/resume/stop controls, and execution trace inspection.

### 5. Persistent App Knowledge & Workflow Compiler
- **Local Storage:** Room / SQLite database (`WorkflowDatabase`, `WorkflowDao`) stores reusable app walkthroughs.
- **`WorkflowCompiler`:** Takes discovered exploration paths, prunes cyclical backtracks, and parameterizes queries (e.g., `$query`) for fast, deterministic reuse.

### 6. `AgentTestLab` Mock Environment
- A dedicated companion Android app (`android/agent-test-lab`) built specifically to stress-test TVA against delayed UI loading, intrusive popups, and dynamic catalog items.

---

## 📂 Project Structure

```text
TVA/
├── assets/models/                        # Offline GGUF model & manifest
│   ├── qwen2.5-0.5b-instruct-q4_k_m.gguf # 469 MB quantized model
│   └── model_manifest.json
├── android/
│   ├── settings.gradle
│   ├── build.gradle
│   ├── assistant-core/                   # Kotlin Automation Engine & Native Services
│   │   └── src/main/kotlin/com/tva/assistant/core/
│   │       ├── accessibility/            # TVAAccessibilityService, HierarchyFlattener, ActionDispatcher
│   │       ├── overlay/                  # WindowManagerService, GlowingBordersOverlay, FloatingOrbView
│   │       ├── service/                  # AssistantForegroundService
│   │       ├── db/                       # Room SQLite Database & DAOs
│   │       ├── llama/                    # LlamaBridge native loader
│   │       └── bridge/                   # React Native Module & Package
│   ├── llama-bridge/                     # C++ / JNI llama.cpp wrapper + GBNF grammar
│   │   ├── CMakeLists.txt
│   │   └── src/main/cpp/                 # llama_bridge.cpp, intent_grammar.gbnf
│   └── agent-test-lab/                   # Mock Test App for flaky states & popups
│       └── src/main/kotlin/com/tva/testlab/MainActivity.kt
├── src/                                  # React Native Frontend (ChatGPT-style UI)
│   ├── components/
│   │   ├── ChatInterface.tsx             # Conversational UI + execution traces
│   │   ├── FloatingAssistantOverlay.tsx  # React Native preview of orb & HUD
│   │   └── WorkflowManager.tsx           # Reusable workflow inspector
│   ├── services/
│   │   ├── HierarchyFlattener.ts         # Hierarchy pruning & screen hashing
│   │   ├── ScreenNormalizer.ts           # Anomaly & banner auto-dismissal
│   │   ├── UIReadinessLatch.ts           # Stability & readiness verification
│   │   ├── WorkflowCompiler.ts           # Trace pruner and parameterizer
│   │   ├── WorkflowEngine.ts             # Deterministic state machine & driver
│   │   └── LocalIntentEngine.ts          # Grammar-constrained intent extractor
│   ├── types/assistant.ts                # TypeScript type definitions
│   └── App.tsx                           # Main Application Entry Point
├── tests/
│   ├── unit/                             # HierarchyFlattener, ScreenNormalizer, UIReadinessLatch, WorkflowCompiler
│   ├── integration/                      # AmazonAddToCart, AgentTestLabSimulation
│   └── model/                            # LocalModelVerification
└── package.json
```
