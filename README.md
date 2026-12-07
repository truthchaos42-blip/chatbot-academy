# Chatbot Academy — Interactive 7-Module AI Designer Lab (Android / Jetpack Compose)

[![Chatbot Academy Android CI](https://github.com/truthchaos42-blip/chatbot-academy/actions/workflows/android-ci.yml/badge.svg)](https://github.com/truthchaos42-blip/chatbot-academy/actions/workflows/android-ci.yml)

**Chatbot Academy** is an interactive Jetpack Compose Android lab that teaches practical AI chatbot architecture across **7 hands-on modules** with structured JSON tutoring, live token-budget visualization, RAG file/URL ingestion, a live Bot Sandbox, and a 4-point automated evaluation suite.

## 7-Module Curriculum

1. **Architecture Foundations** — Rule-based deterministic logic vs. predictive LLM generation
2. **System Instructions & Persona Design** — 4-block system prompt architecture
3. **Tokens, Context & Memory Windows** — Token budgeting & sliding memory eviction
4. **Grounding & Knowledge Bases (RAG)** — TXT/PDF/DOCX/URL ingestion + context-only refusal
5. **Creativity (Temperature) & Sampling Controls** — Risk-aligned temperature tuning
6. **External Tools & Action Execution** — Calculator, clock & structured tool fallbacks
7. **Testing, Edge Cases & Evaluation** — 4-point stress test (Happy Path, Ambiguity, Adversarial, Empty-KB)

## Modes & Setup

- **Local Mode (Zero Firebase Setup Required):** Tap **Continue in Local Mode (Live Gemini AI)** on launch. Copy `.env.example` to `.env` and add `GEMINI_API_KEY` to enable live direct Gemini REST tutoring (`DirectGeminiClient`) with on-device progress persistence (`AcademyLocalStore`).
- **Optional Cloud Sync:** Place your own `app/google-services.json` for Firebase Auth + Firestore cloud sync.

```powershell
# Run unit tests
.\gradlew.bat :app:testDebugUnitTest

# Install debug build on a connected Android device
.\gradlew.bat :app:installDebug
```
