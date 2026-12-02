# BHARAT JARVIS — Master Product Blueprint
Version: 1.0  
Date: 2026-12-02  
Repository: `gyarasigujjar57-ops/Ai-Agent-Personal-`  
Android package: `com.bharat.jarvis`

## 0. Product truth and non-negotiable rules
- Product name: BHARAT JARVIS (Personal AI Agent).
- Deliver one integrated Android APK from this existing repository; do not split the product into separate apps.
- This is a voice-first personal assistant, not merely a chat app. Chat/history is one interface and one capability.
- User speaks naturally in Hindi, Hinglish, or English; assistant understands, responds naturally, and performs supported tasks.
- Offline-first: local actions and local AI should work without internet where technically possible.
- Online features are used only when required and configured by the user. No hidden paid API, paid fallback, or surprise billing.
- Do not claim a feature works until it is implemented, built, and tested at the appropriate level.
- Keep three statuses separate: coded, CI-built, and tested on a real Android phone.
- Integrate useful existing open-source projects into the existing app/backend; do not merely list repositories or add unused submodules and call them integrated.
- Preserve existing working code. Avoid unnecessary rewrites and duplicate implementations.
- All phone/account actions must be visible, permission-based, and under the user's control. No covert surveillance or bypassing Android protections.
- Confirm before consequential actions such as sending, publishing, deleting, paying, submitting forms, or changing account/security settings.
- BOSS supervises the worker agents and checks results; workers are general-purpose, not permanently restricted to one narrow task.
- The user tests APK on their own phone; provide an installable artifact when CI confirms it exists.

## 1. Core assistant and conversation
1. Single integrated BHARAT JARVIS Android application.
2. Voice-first home experience; chat remains available as a secondary input/output method.
3. Natural Hindi understanding and response.
4. Natural Hinglish understanding and response.
5. Natural English understanding and response.
6. Respond in the language/script the user is using unless asked otherwise.
7. Friendly, relaxed, human-sounding conversational style without robotic filler.
8. Understand follow-up references and conversation context.
9. Ask only for missing information needed to complete a task.
10. State clearly when a request cannot be completed or a tool is unavailable.
11. Do not pretend an external action succeeded when it only opened another app or screen.
12. Show task progress and final outcome.
13. Allow text input when speech is unavailable.
14. Allow speech output to be disabled or adjusted.
15. Support interruption: user speech should stop assistant playback and take over listening (barge-in).
16. Avoid long unnecessary pauses; start a useful response quickly.
17. Support streaming responses where the selected model/server supports streaming.
18. Maintain one consistent assistant personality across offline and online modes.
19. Provide clear indication of whether the answer/action used local or online processing.
20. Keep chat history searchable and organized by conversation/task.

## 2. Wake word, microphone, and background operation
21. Optional “Hey Jarvis” / “Jarvis” wake-word activation.
22. Wake-word detection must use a supported, tested on-device model/runtime.
23. User explicitly enables microphone background mode.
24. Explain Android microphone permission and persistent notification before enabling.
25. Use a foreground microphone service with a visible notification while listening.
26. Provide an immediate stop-listening control in the notification and app.
27. Do not secretly record or upload ambient audio.
28. Process wake-word audio locally where supported; do not stream ambient audio to a server.
29. After wake word, capture the user's command and route it to the assistant.
30. After command completion, return to the configured listening state.
31. Handle microphone denial, revocation, and Android restrictions gracefully.
32. Explain battery impact and provide listening/schedule controls.
33. Start after device reboot only if the user opted in and Android permits it.
34. Recover safely after service/process termination.
35. Show clear microphone/listening/speaking states.
36. Support push-to-talk as a reliable fallback.
37. Support offline Hindi speech recognition with a verified downloadable model.
38. Support offline English recognition where model availability permits.
39. Provide speech playback using Android TTS initially; optional distinct JARVIS/MAYA voices are a later voice-engine task.
40. Stop speech playback immediately when the user interrupts.

## 3. Offline and online intelligence
41. Local LLM inference using a compatible GGUF model through the existing Llamatik/llama.cpp path.
42. Do not bundle a large model in the APK by default; provide verified model download/import and storage checks.
43. Explain model size, device RAM needs, speed limits, and compatibility before download.
44. Offline assistant must answer general questions to the extent the installed local model supports.
45. Offline intent router handles supported Android actions without network.
46. Commands such as “Jarvis Instagram kholo” should work offline when the app is installed.
47. Offline memory and local task history remain available without internet.
48. Online endpoint is optional and configurable by the user.
49. No default paid endpoint or automatic paid-provider fallback.
50. Online mode can handle current information and complex tasks when configured.
51. Clearly report when internet is unavailable and fall back to local capability.
52. Route tasks by complexity and connectivity, not by arbitrary keyword alone.
53. Make model/provider selection transparent.
54. Protect API keys using secure Android storage and never commit secrets to Git.
55. Add request timeout, cancellation, retry limits, and understandable error messages.
56. Add response streaming only after verifying the model API supports it.
57. Never fabricate live search, upload, or execution results.
58. Keep private local data local unless the user explicitly initiates a feature that needs sharing.
59. Provide a data usage and online/offline mode indicator.
60. Do not require a server for basic local app commands.

## 4. Phone control and Android integration
61. Open installed apps by voice where Android permits (YouTube, Instagram, WhatsApp, Gmail, Calendar, Camera, Settings, etc.).
62. Open Android settings pages such as Wi-Fi and Bluetooth settings; do not bypass system confirmation.
63. Read aloud notifications only after explicit user opt-in and Android permission.
64. Provide user-visible notification summaries; do not secretly inspect private chats.
65. Use Android share intents to receive text, links, and supported files from other apps.
66. Share text or links to a chosen app through the Android share sheet.
67. Compose an email in the user's email app; user reviews and sends.
68. Compose an SMS in the native messaging app; user reviews and sends.
69. Open the dialer with a selected number; user confirms the call.
70. Calendar event creation must show details and ask before saving if consequential.
71. Accessibility service, if used, must be explicitly enabled by the user and explain exactly what it can see/do.
72. Accessibility must not bypass passwords, OTP, CAPTCHA, biometrics, payment confirmation, or security prompts.
73. Any supported click/type action must be visible, scoped to the user's active screen, and stoppable.
74. Never claim arbitrary full control of every Android app; Android and app security boundaries apply.
75. Add a permission dashboard showing granted, denied, and purpose for each permission.
76. Add per-feature enable/disable switches.
77. Provide an action log showing what JARVIS attempted and whether it succeeded.
78. Avoid duplicate commands and accidental repeated actions.
79. Ask for confirmation before sending, deleting, purchasing, publishing, or submitting.
80. Provide a clear emergency stop for ongoing automation.

## 5. BOSS and multi-agent team
81. BOSS is the lead orchestrator and supervisor.
82. ARYA, VEER, TARA, and LEKH are the four worker agents.
83. All four workers can accept general-purpose tasks; names are not rigid skill silos.
84. BOSS breaks complex work into independent subtasks.
85. Run independent subtasks concurrently where resources and task safety allow.
86. BOSS assigns work and tracks each worker's status.
87. Each worker returns its result, evidence, limitations, and errors.
88. BOSS checks consistency and catches contradictions before presenting a final answer.
89. BOSS retries recoverable failures with a bounded retry policy.
90. BOSS never reports a worker's proposed action as completed until the tool confirms success.
91. Show which agent is working on each task.
92. Show task queue, running, completed, failed, and waiting-for-user states.
93. Support pause, resume, and cancel for long-running tasks.
94. Persist task state so app restarts do not silently lose work.
95. Distinguish genuinely independent agent/model processes from multiple prompts sent to one model.
96. Current implementation must be labelled accurately if all agents share one configured model.
97. Add per-agent logs and final BOSS audit summary.
98. Prevent agents from taking conflicting actions on the same account/resource.
99. Require user confirmation for high-impact actions regardless of agent.
100. Keep a history of plans, subtasks, results, and approvals.

## 6. Memory and personalization
101. Local persistent conversation history.
102. Search past conversations and tasks.
103. Store user-approved preferences and project facts.
104. Let user inspect and correct stored profile facts.
105. Show the source of important remembered facts where possible.
106. Do not store passwords, OTPs, secret keys, or sensitive credentials in assistant memory.
107. Provide controls to clear local history and user profile data.
108. Separate short-term conversation context from long-term approved memory.
109. Retrieve relevant context for follow-up tasks without dumping unrelated history.
110. Export user data in a readable format.
111. Sync memory only if user explicitly enables a secure account/sync feature.
112. Handle database migrations and backups without data loss.

## 7. YouTube, Instagram, and creator workflow
113. Provide a YouTube/Instagram task workspace inside the same APK.
114. Accept a spoken request to plan, create, edit, or prepare a video.
115. Research current trends only when online access is enabled and available.
116. Display trend source, date/time, and uncertainty; do not invent trends.
117. Generate a video plan/script from the user's instructions.
118. Support user-provided footage, images, and audio.
119. Connect to a configured video-generation backend such as ComfyUI only after its server, workflow, models, and compute are verified.
120. Do not claim on-device video generation if generation actually runs on an external server.
121. Support editing pipeline planning: cuts, captions, voiceover, music, thumbnail, aspect ratio, and export.
122. Keep face/identity preservation and media transformations under user control.
123. Provide preview before export or upload.
124. Save/export the final video to a user-selected location.
125. Connect YouTube/Instagram only through legitimate supported OAuth/API authorization.
126. Show connected account and granted scopes.
127. Upload only after user approval.
128. Default new YouTube uploads to private/unlisted unless user explicitly chooses otherwise.
129. Confirm caption, title, audience, privacy, platform, and timing before publishing.
130. Show upload progress and verify platform response before saying uploaded.
131. Provide a publishing history and error recovery.
132. Never scrape private accounts, steal sessions, bypass platform limits, or publish without consent.

## 8. Email, calendar, files, and productivity
133. Gmail/Email connection only through user-authorized supported account access.
134. Show sender, subject, and relevant content before drafting a reply.
135. Draft replies; user reviews and sends.
136. Search and summarize emails only within authorized account scope.
137. Calendar read/create/update actions must respect granted scopes and confirmation rules.
138. Read supported local documents and PDFs selected/shared by the user.
139. Support multi-page PDF extraction and page-aware summaries.
140. OCR images and documents with language/model limitations clearly shown.
141. Allow user to correct OCR results before using them.
142. Manage user-selected files with explicit file permissions.
143. Create reminders and task lists with visible schedules.
144. Report reminder/task completion accurately.

## 9. Government forms and web workflows
145. Identify a form or service from the user's request or selected document.
146. Ask only for required missing information.
147. Read official portal instructions and identify the official source.
148. Explain eligibility rules and flag uncertain interpretations.
149. Extract fields from user-selected documents with OCR.
150. Maintain a master profile with field value and source document.
151. Detect conflicting or outdated document values and ask the user.
152. Support multi-page PDFs and duplicate-document warnings.
153. Warn about unreadable, expired, or low-quality documents.
154. Match extracted values to form fields with confidence levels.
155. Never guess a missing legal identity, date, category, or eligibility value.
156. Assist with photo/signature format preparation only after showing preview and preserving the original.
157. Use official site adapters only where technically and legally permitted.
158. Re-read the page after navigation/layout changes.
159. Show a movable/minimizable progress overlay only after the user starts a form task.
160. Overlay shows site URL, current page/field, documents checked, completed/remaining work, errors, and user actions needed.
161. Pause for OTP, CAPTCHA, biometric, payment, declaration, or final submission; user performs/confirms these steps.
162. Never auto-submit a government/legal/financial form without explicit final confirmation.
163. Provide a final completion report and save a user-approved copy/receipt.

## 10. UI, reliability, privacy, and release
164. Clean premium white-first interface; avoid default dark-only design.
165. Home screen prioritizes voice interaction and a clear listening/speaking indicator.
166. Keep chat/history accessible without making the product chat-only.
167. Keep agent/team status and active task visible without clutter.
168. Provide settings for language, voice, offline model, online endpoint, permissions, privacy, and notifications.
169. Avoid duplicate controls and decorative buttons that do nothing.
170. Every visible button must perform its stated action or be clearly disabled with an explanation.
171. Handle no-network, low-storage, low-memory, model-missing, and permission-denied states.
172. Test on the target Vivo Android phone as well as CI/emulator where possible.
173. Run unit tests, Android build, and dependency/security checks.
174. Test wake word, speech recognition, speech playback, interruption, and background lifecycle on device.
175. Test phone actions individually and record exact Android version/device results.
176. Test local model install/inference on realistic device memory and thermal limits.
177. Test online endpoint errors and confirm no paid fallback occurs.
178. Test agent concurrency, cancellation, retries, and BOSS review.
179. Test video generation/upload only with configured test accounts and user approval.
180. Test accessibility and permission revocation behavior.
181. Keep CI build logs and versioned APK artifacts.
182. Provide APK checksum/version/commit alongside download when available.
183. Clearly label debug APK versus release-signed APK.
184. Do not call a debug APK Play Store-ready.
185. Maintain a feature-status matrix: not started, coded, CI passed, device tested, verified.
186. Maintain a known-limitations list and do not hide blockers.
187. Never claim a real phone test if only CI passed.
188. Do not replace this blueprint with a short plan in later work; update this file when requirements change.
189. Every implementation session starts by checking this blueprint and current repository state.
190. Every session ends by updating the status matrix and naming the next real blocker.

## Current implementation snapshot (2026-12-02; must be re-verified against repository/CI)
- Existing repository and Android Compose/Kotlin application are present.
- Chat/history, basic app shortcuts, local GGUF inference path, optional OpenAI-compatible endpoint, task routing, and initial BOSS/worker orchestration code exist.
- Some Hindi voice input/output paths exist, but complete offline speech recognition/model integration is not verified.
- Wake-word foreground-service code was added, but its runtime API/model, permissions, wake-to-command handoff, and real-device behavior are not verified.
- BOSS plus ARYA/VEER/TARA/LEKH currently share configured model infrastructure; do not describe them as five independent models without implementation evidence.
- Social/video connectors are partial and not proven end-to-end.
- Full phone control, reliable background conversation, interruption/barge-in, robust long-term memory, government-form agent, and complete video publishing workflow are not complete.
- Latest known CI run at time of writing: https://github.com/gyarasigujjar57-ops/Ai-Agent-Personal-/actions/runs/46842765206 . Its completion/artifact status must be checked before offering an APK.
- No physical-device test is confirmed by this snapshot.

## Work protocol
1. Read this file before every project change.
2. Inspect current code and CI before deciding what is already done.
3. Work in the existing repository and integrate reusable open-source components only when their license, Android/backend fit, dependencies, and actual execution path are verified.
4. Make changes in small buildable increments; run tests and CI after each meaningful integration.
5. Do not replace functional existing code with a mock/demo.
6. Do not claim completion from source files alone.
7. Update this blueprint's current implementation snapshot and status matrix after verified changes.
8. Deliver an APK only after the build artifact is confirmed; label its exact tested scope.


## Session audit addendum — 2026-12-02

Latest repository head at audit start: `096d26429c9339ae0d52b261755eb8ab0a74aba7`. The latest CI run for this commit completed successfully: unit tests, debug APK build, and artifact upload passed. The build is not a release-signed APK and no physical-device test is recorded.

Voice implementation update: user-started visible microphone foreground service, sherpa-onnx Hey Jarvis keyword spotting, Hindi offline ASR download path, command capture with basic RMS pause detection, command auto-submit, and spoken response are present in source. Capture waits up to 8 seconds for speech, ends after about 1.3 seconds of detected silence, and has a 60-second cap. This is simple energy-based silence detection, not a robust neural VAD. Wake-word reliability, ASR accuracy, TTS echo/barge-in, battery use, background lifecycle, and OEM behaviour remain device-unverified.

The previous snapshot's wording that wake word was not implemented is superseded by this addendum. All status labels remain conservative: CI success does not count as real-phone testing. Do not claim all 190 requirements are complete. Continue with small, buildable integrations; prioritize existing open-source libraries already in the runtime path (Llamatik and sherpa-onnx) and only add another upstream runtime after verifying Android compatibility, license, dependency footprint, and a real user-flow integration.
