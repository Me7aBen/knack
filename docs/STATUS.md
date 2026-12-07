# Knack: project status

Last updated: **2026-12-07**. Submission for the Kotlin Multiplatform Contest: **2026-12-07**.

Knack turns a procedure written as data (`procedure.json`) into a guided, graded practice that runs on Android, iOS,
desktop and Android XR headsets. It started with workshop skills (crimping a network cable, lighting an LED) and now
also covers everyday safety in Peru: dengue at home, earthquakes and digital scams. A teacher can run a live class from
the desktop: start a kit on every phone, follow each bench, see the grades at the end and export them for an LMS.

This page lists what the app does today, how it is built and tested, its known limits, and what is still left.

---

## 1. What works today

### Learner (phone, tablet, desktop, XR panel)

- **Catalog** of kits on a cutting-mat home screen, each with *Practice* and *Exam*, on two shelves: *Stay safe in
  Peru* first, then *Technical skills*. On a phone each shelf slides sideways, so both show on the first screen. Kits
  from a teacher get a third shelf and a *From your teacher* label.
- **Nine bundled kits**, every text in English and Spanish:

  | Kit | Steps | What it practices |
  |---|---|---|
  | Crimp an RJ45 cable | 7 | Strip the jacket on a ruler, seat the 8 wires (T568B), trim, inspect, crimp (critical), verify. |
  | Light an LED on a breadboard | 7 | Find the anode, pick the resistor, place the parts (critical), trace the current. |
  | Measure a battery with a multimeter | 8 | Opens with a 3D multimeter to explore; sockets, dial and a safe reading. |
  | Stop dengue at home | 9 | Opens with a 3D *Aedes aegypti*; life cycle, breeding sites in a patio, cleaning a barrel, warning signs (critical). |
  | Be ready for an earthquake | 7 | Safe zones at home, the emergency backpack, what to do during (critical) and after. |
  | Spot a digital scam | 7 | Anatomy of a fake text message, scam or not, red flags, what to do if you fell for it (critical). |
  | Check a 12 V solar battery | 6 | Readings and their meaning with a multimeter. |
  | Connect a small solar home system | 6 | Connection order and values (3 critical steps). |
  | Change a bicycle inner tube | 6 | Order of the work and the tyre pressure. |

  The dengue, earthquake and scam facts come from public health and civil defence sources (MINSA, WHO, CDC, INDECI,
  SBS); the phone numbers are Peru's (105, 106, 113, 116, 119).
- **Nine step types**, all data-driven:
  - hands-on: `order`, `tapZone`, `tapSequence`, `dragToTarget`, `setValue`, `hold`, `checklist`;
  - questions: `choose` (one of 3–4 answers), and `dragToTarget` shown as **swipe cards** into two piles or as
    **lines to match** (one to one);
  - theory: `explore`, a drawing with numbered points the learner opens one by one before the questions. It has no
    wrong answer: *Continue* unlocks once every point has been seen.
- **3D intro**: a kit can open with a model to turn with the finger and numbered points to open (a multimeter and the
  dengue mosquito, both made in Blender from scripts written for this project; see `licenses/models.md`). The practice
  starts once every point has been seen. In Android XR the same model can float in the room.
- **Scenes**: drawings that change how a step looks, never how it is checked: `rj45-plug`, `crimper`, `breadboard`,
  `cable-strip`, `cable-trim`, `swipe`, `match`. Kits can also draw a step in code (the dengue patio, the mosquito's
  life cycle, the fake message, the room seen with earthquake eyes).
- **Practice and exam modes.** Practice allows hints and retries; exam allows one answer per step and hides right or
  wrong until the end.
- **Critical steps.** A critical mistake ends the attempt without a grade. The result then offers *Practice step N*,
  which opens that step alone as a drill that does not count as an attempt.
- **Feedback on every event**: haptics, 8 sound effects (see `licenses/sounds.md`) and a buddy that reacts to the
  engine's events, speaks hints in a bubble and can be tapped to hear them again. A wrong answer explains itself in the
  kit's own words.
- **Result screen**: points, percent, grade in the chosen scale (percent, 0–20 or A–F), and how each step went.
- **History on the device** (Room 3, bundled SQLite): the *Progress* tab shows the daily streak, the week and the best
  exam grade per kit. A **streak buddy** comments on the streak from the home screen.
- **Offline-first**: the app works fresh after install, with no server, account, internet or key. Nothing leaves the
  device unless the learner joins a live class.

### Live class (teacher on desktop, learners on phones)

- The teacher opens a **room** from the desktop menu (*Teacher → Live class*): a 4-digit code, the local address and a
  QR code. The embedded Ktor server (WebSockets) only runs while the room window is open.
- Learners **join** in one tap from the home screen, or by scanning the QR code. The connection retries quietly;
  practice never waits for it.
- The teacher **starts a kit** as practice or exam on every phone. Late joiners get the current kit; a phone that
  reconnects keeps its practice.
- Each **bench** shows live progress and then the grade or *critical error*. **End class** shows the grades, the class at
  a glance and *Teach next time* (the steps where most learners went wrong).
- **Export** writes a Canvas gradebook CSV, a Moodle grades CSV and xAPI 1.0.3 statements to
  `~/Downloads/Knack/<kit>-<date>/`. The learner is only the name they joined with: no email, no account.

### Teacher's kits

- **Kit editor** on the desktop (*Teacher → Kit editor*) with three tabs:
  - *Steps*: edit the title and each step in a form (instruction, hint, critical, items, values, cards, pairs,
    answers), move and remove steps, and see beside it how a phone shows the step;
  - *Create with AI*: paste a manual or notes, copy ready-made instructions into any chat assistant (for example Gemini)
    and paste its reply back; the kit is checked like any other before it can be saved;
  - *JSON (advanced)*: the `procedure.json` itself.
- *Save* is enabled only for a valid kit; problems are listed with their step, in the app's language.
- Saved kits live in `~/Documents/Knack/kits/` and are **offered in the live room**. Phones download new or changed kits
  when they join and open them offline afterwards. A bundled kit is never replaced by a teacher's kit with the same id.
- In *Settings*, *Kits from your teacher* opens the live class card, since that is how those kits arrive.

### Platforms

| Platform | Status |
|---|---|
| Android | Runs on emulators (API 36). |
| iOS | Runs on a physical iPhone 16 Pro Max and on the iOS 26 simulator. Live class needs Wi-Fi and the local network permission. |
| Desktop (macOS, JVM) | Runs; it also hosts the teacher's live room and kit editor. |
| Desktop (Windows, JVM) | The `.msi` installer was installed and opened on a physical Windows PC; it adds Start menu and desktop shortcuts. |
| Android XR | The same Compose UI in a spatial panel, and the intro model in the room. Runs on a Samsung Galaxy XR headset (Android 14) and on the XR emulator. |

---

## 2. How it is built

- **Modules**: `shared` (Kotlin Multiplatform library: Android, JVM, iosArm64, iosSimulatorArm64), `androidApp`,
  `desktopApp`, `iosApp`.
- **Shared code**: about **89 %** of production code is in `commonMain` (checked by `scripts/checks/shared-ratio.sh`;
  the minimum is 80 %). All screens, the engine, scoring, the live client, the drawings and the kits are common. Platform
  code is small: database location, audio, haptics, the 3D viewer in XR and the HTTP engine; the desktop holds the Ktor
  server, the teacher's windows, the kit folder and the export files.
- **Main packages** (`shared/src/commonMain/kotlin/io/github/me7aben/knack/`):
  - `model`: `Procedure`, the `Step` types, `Intro`, `Scenes`, `ProcedureValidator` with its question, explore and
    intro rules, `PackageLoader`.
  - `engine`: a pure state machine `reduce(state, action)`, the `Checker` and the event trace.
  - `scoring`: points, deductions, critical errors, grade scales.
  - `results`: `ResultRecord`, gradebook CSV, xAPI statements, class summary.
  - `history`: Room database (attempts and teacher kits), progress summary, streak note.
  - `live`: WebSocket client, class messages, teacher catalog download.
  - `intro`: the turntable and the tour of the intro's points.
  - `editor`: kit edits, draft check, template and the instructions for an AI assistant.
  - `ui`: catalog, practice, interactions, kit drawings, buddy, feedback, results, progress, settings, editor, live
    class panels.
- **Package format**: `procedure.json` with `schemaVersion`, validated on load; every bundled kit is validated by a test,
  and the points of every drawn step are checked against their drawing.
- **Frozen stack**: Kotlin 2.4.21, Compose Multiplatform 1.12.2 (material3 1.12.0-alpha03), AGP 9.3.3, KSP 2.3.14,
  Room 3.0.3 with sqlite-bundled 2.7.1, Ktor 3.6.1, kotlinx.serialization 1.13.0, coroutines 1.11.0, qrose 1.3.1,
  Android XR compose 1.0.0-rc01, JBR 21.

---

## 3. How it is tested

- **481 tests**: 383 in `shared` (the `commonTest` suite runs on JVM, Android host and iOS; a few Room tests run on
  JVM only) and 98 in `desktopApp`.
  The desktop tests click through the real app (practice, exam, critical drill, the questions, the 3D intro, the
  explore steps, live class with four simulated phones on the loopback network, kit editor) and save screenshots.
- Notable checks: every bundled kit loads; drawn tap zones and explore points match their drawings; a version 1 database
  migrates to version 2; every touch target on the main screens is at least 48 × 48 dp; an explore step's markers do not
  move while its explanation changes.
- `./gradlew check` runs tests, ktlint and detekt. `scripts/checks/run-all.sh` runs the repository checks the CI also
  runs (license, no secrets, no agent configuration files, shared-code ratio, XR imports only in `androidApp`).
- Git hooks run a fast subset before each commit and check the commit message format.

---

## 4. Known limits

- Kits shared by a teacher are **text only**: a kit that names an image is rejected, so an `explore` step written by a
  teacher has no drawing yet. Drawings exist only in bundled kits.
- In an exam, an `explore` step counts as a passed step.
- The room's QR code opens Knack through the `knack://` scheme on Android and iOS. Some Android camera apps only show the
  link as text; then the learner types the address, port and code.
- Results sent while disconnected are queued **in memory** and resent when the phone reconnects to the same room;
  closing the app drops the queue (the attempt stays in the device's history).
- The daily reminder's next time uses the UTC offset at scheduling, so it can be an hour off once on a daylight-saving
  change day. The XR orbiter labels follow the device language, not the in-app one.
- On the Galaxy XR, resizing the panel or switching between home and full space froze the app once: an ANR while
  Compose for XR creates its session on the main thread, as the activity is recreated after the window changes size.

---

## 5. What is left before submission

### Product

- [x] Settings, language selector (System, EN, ES, QU), daily reminder (#37), first-run screen.
- [x] Quechua (beta): learner screens and the three Peru kits in Southern Quechua; teacher and editor screens and the other kits fall back to Spanish. Compose has no plural rules for `qu`, so counts use plain strings there (`countString`).
- [x] Teacher catalog (#20), step-by-step kit editor (#21), accessibility pass (#27).
- [x] Questions (swipe, match, choose), 3D intro, explore steps, nine kits.
- [x] #25 Run on an Android XR headset (Samsung Galaxy XR, 6 Dec).

### Submission

- [x] #30 README with a judge's walkthrough.
- [ ] #31 300-word essay.
- [ ] #32 3–5 minute video.
- [ ] #38 Downloadable builds (Android APK, desktop app).
- [ ] #33 Make the repository public and submit the form.

### Optional, if time allows

- #15 RJ45 kit with own photos · #23 Soldering inspection kit · #26 glTF model in XR beyond the intro ·
  #28 AI draft of a procedure inside the app · #39 On-device LLM coach.
