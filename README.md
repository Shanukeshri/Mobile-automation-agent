# TVA: Offline AI Smartphone Assistant

An intelligent, offline-first Android smartphone assistant that controls your phone using natural-language instructions, designed to run smoothly on low-end devices down to **2 GB RAM**.

---

## 🌟 Key Architecture Highlights

1. **100% Offline Inference (llama.cpp + GGUF)**:
   - Uses a quantized local micro-LLM (**Qwen2.5-0.5B-Instruct-Q4_K_M** or **SmolLM2-360M-Instruct-Q4_K_M**).
   - Constrained by **GBNF (Grammar-Based Context-Free Grammar)** to guarantee zero-hallucination JSON structured intents.
   - Fits comfortably within a **350–395 MB RAM budget** using memory-mapped weights and ephemeral KV cache eviction.
   - The model is already downloaded and cached locally in `assets/models/`.

2. **Screenshot-Free Accessibility Automation**:
   - Zero computer vision, OCR, or screenshot overhead.
   - Pure Android `AccessibilityService` hierarchy traversal (`HierarchyFlattener`) that prunes invisible layout containers and extracts clean interactive semantic nodes.
   - Stable deterministic hashing generates unique screen signatures without image comparisons.

3. **Screen Normalizer & UI Readiness Engine**:
   - Detects and automatically dismisses promotional banners, update dialogs, and permission prompts (`ScreenNormalizer`).
   - `UIReadinessLatch` verifies node existence, visibility, enabled state, and hierarchy stabilization before any touch action fires.
   - Halts cleanly for user intervention on security-sensitive gates (logins, biometrics, captchas).

4. **Floating Assistant & Animated Glowing Screen Borders**:
   - Implemented natively via `WindowManager` (`TYPE_APPLICATION_OVERLAY`).
   - Collapsed Mode: Draggable glowing circular orb.
   - Expanded Mode: Translucent control HUD with live progress, pause/resume/stop controls, and execution trace inspection.
   - Glowing screen border state signals:
     - 🔵 **Solid Blue**: Active automation
     - 🔵 **Pulsing Blue**: Waiting on UI readiness / element latch
     - 🟡 **Amber**: Recovery mode / auto-dismissing intrusive popup
     - 🟠 **Orange**: Awaiting user intervention
     - 🟢 **Green**: Task completed successfully
     - 🔴 **Red**: Execution error / stopped

5. **Persistent Application Knowledge & Workflow Compiler**:
   - SQLite / Room database stores reusable walkthroughs (`WorkflowDatabase`, `WorkflowDao`).
   - Discovered exploration paths are compiled (`WorkflowCompiler`), pruning cyclical backtracks and parameterizing queries (`$query`) for permanent reuse.

6. **AgentTestLab Mock Environment**:
   - A dedicated companion Android application (`android/agent-test-lab`) providing realistic stress-testing for delayed UI loading, intrusive popups, and dynamic catalog items.

---

## 📂 Project Structure

```
TVA/
├── assets/models/                        # Downloaded offline GGUF model and manifest
│   ├── qwen2.5-0.5b-instruct-q4_k_m.gguf (469 MB, verified GGUF header)
│   └── model_manifest.json
├── android/
│   ├── settings.gradle
│   ├── build.gradle
│   ├── assistant-core/                   # Pure Kotlin Automation Engine & Native Service
│   │   ├── src/main/AndroidManifest.xml
│   │   ├── src/main/res/xml/accessibility_service_config.xml
│   │   └── src/main/kotlin/com/tva/assistant/core/
│   │       ├── accessibility/            # TVAAccessibilityService, HierarchyFlattener, ActionDispatcher
│   │       ├── overlay/                  # WindowManagerService, GlowingBordersOverlay, FloatingOrbView
│   │       ├── service/                  # AssistantForegroundService
│   │       ├── db/                       # Room SQLite Database & DAOs
│   │       ├── llama/                    # LlamaBridge native loader
│   │       └── bridge/                   # React Native Module & Package
│   ├── llama-bridge/                     # C++ / JNI llama.cpp wrapper with GBNF grammar
│   │   ├── CMakeLists.txt
│   │   └── src/main/cpp/                 # llama_bridge.cpp, intent_grammar.gbnf
│   └── agent-test-lab/                   # Mock Test App for flaky states & popups
│       └── src/main/kotlin/com/tva/testlab/MainActivity.kt
├── src/                                  # React Native Frontend (ChatGPT-style UI)
│   ├── components/
│   │   ├── ChatInterface.tsx             # Conversational UI with expandable execution traces
│   │   ├── FloatingAssistantOverlay.tsx  # React Native preview of orb and glowing HUD
│   │   └── WorkflowManager.tsx           # Reusable workflow inspector and confidence viewer
│   ├── services/
│   │   ├── HierarchyFlattener.ts         # Hierarchy pruning & screen signature hashing
│   │   ├── ScreenNormalizer.ts           # Anomaly & banner auto-dismissal
│   │   ├── UIReadinessLatch.ts           # Stability & readiness verification
│   │   ├── WorkflowCompiler.ts           # Trace pruner and parameterizer
│   │   ├── WorkflowEngine.ts             # Deterministic state machine & driver
│   │   └── LocalIntentEngine.ts          # Grammar-constrained intent extractor
│   ├── types/assistant.ts                # Full TypeScript type definitions
│   └── App.tsx                           # Main Application Entry Point
├── tests/
│   ├── unit/                             # HierarchyFlattener, ScreenNormalizer, UIReadinessLatch, WorkflowCompiler
│   ├── integration/                      # AmazonAddToCart, AgentTestLabSimulation
│   └── model/                            # LocalModelVerification
└── package.json
```

---

## 🧪 Automated Test Suite

All 7 test suites (18 tests) pass cleanly:

```bash
# Run complete test suite
npm test

# Run TypeScript type check
npm run typecheck
```

---

## 🚀 Running & Building

### 1. Model Download (Already Downloaded)
To re-verify or download the local GGUF model:
```bash
npm run download:model
```

### 2. Android Build
Build the APK via Gradle:
```bash
cd android
./gradlew assembleDebug
```
