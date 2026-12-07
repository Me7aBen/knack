# Knack

Practice hands-on procedures before doing them for real. Knack turns a procedure written as data (`procedure.json`)
into a guided, graded practice on Android, iOS, desktop and Android XR, built with Kotlin Multiplatform and Compose
Multiplatform. About 89 % of the code is shared. A teacher can run a live class from the desktop and export the grades
for an LMS. Everything works offline, with no account.

Built for the [Kotlin Multiplatform Contest](https://kotlinconf.com/contest/) (KotlinConf 2027). **Watch the video (4:47):** <https://www.youtube.com/watch?v=6wwKTTOEnMM>

[![Watch the Knack video on YouTube (4:47)](docs/video-thumbnail.jpg)](https://www.youtube.com/watch?v=6wwKTTOEnMM)

![Knack's home screen on a phone and on a tablet: kits on two shelves, Peru first](docs/design/08-catalog-today.jpg)

- **What it does, how it is built and tested, and what is left:** [docs/STATUS.md](docs/STATUS.md)
- **How the design grew, and the decisions behind it:** [docs/HOW-IT-WAS-BUILT.md](docs/HOW-IT-WAS-BUILT.md)
- **Sound effects and 3D models, and where they come from:** [licenses/sounds.md](licenses/sounds.md),
  [licenses/models.md](licenses/models.md)

## Try it in five minutes

Every target can be built from this repository (see *Run it*). Ready-made builds are on the
[latest release](https://github.com/Me7aBen/knack/releases/latest): the Android APK, the desktop app for macOS (`.dmg`)
and Windows (`.msi`, which adds Knack to the Start menu and the desktop), and an iOS Simulator build, with their SHA-256
sums. The installers are not signed: Windows may show *Windows protected your PC* (choose *More info → Run anyway*), and
macOS may block the first launch (open *System Settings → Privacy & Security* and choose *Open Anyway*).
The app follows the device language (English or
Spanish); *Settings* changes it, and also offers Quechua (beta) for the learner screens and the three Peru kits.

1. **A workshop skill.** On the home screen, open *Crimp an RJ45 cable* → *Practice*. Strip the jacket by sliding the
   cutter along the ruler, seat the eight wires in the plug, inspect it and squeeze the crimper until it clicks. Make a
   mistake on purpose: the buddy explains it in the kit's own words, and the hint button helps.
2. **A critical step.** Start the same kit as an *Exam* and crimp too early (release the crimper before the window). The
   attempt ends without a grade, and the result offers *Practice step 6* as a drill.
3. **Learn, then answer.** Open *Spot a digital scam*. The first step is an *explore* drawing of a fake text message:
   open every numbered point, then sort messages by swiping them, match red flags with lines and pick answers.
4. **3D before practicing.** Open *Stop dengue at home* → *Practice*. Turn the mosquito with your finger and open its
   points; then follow its life cycle, find the breeding site left in a patio and match each container with what to do.
5. **Your progress.** The *Progress* tab shows the streak, the week and the best exam grade of each kit.
6. **A live class** (desktop and a phone on the same Wi-Fi). On the desktop, *Teacher → Live class* opens a room with a
   QR code. On the phone, tap *Join a live class* and scan it. Start a kit from the desktop: it opens on the phone, the
   bench fills in as the learner works, and *End class* shows the grades with *Export* for Canvas, Moodle or xAPI.
7. **Write a kit.** On the desktop, *Teacher → Kit editor*: edit a kit step by step and see each step as a phone shows
   it, or paste a manual into *Create with AI*. Saved kits reach the phones the next time they join the live class.
   See *Write your own kit* below for where the menu is.

### Write your own kit

Kits are written on the **desktop app**; the phones only receive them.

1. **Open the editor.** The desktop app has a **Teacher** menu (*Docente* in Spanish) with *Live class* and
   *Kit editor*. On macOS it is in the **menu bar at the top of the screen**, not inside the window: click the Knack
   window first so its menus show. On Windows and Linux it is in the window's own menu bar. Starting the app with
   `KNACK_KIT_EDITOR=1 ./gradlew :desktopApp:run` opens the editor directly.
2. **Start a kit.** *New kit*, or pick one under *Your kits*. Give it a title and what it practices.
3. **Add steps** in the *Steps* tab: choose a type (checklist, put in order, set a value, press and hold, tap the spot,
   tap in order, drag into place, swipe cards, match with lines, pick the answer), write what the student does, an
   optional hint and whether the step is critical. A preview shows each step as a phone will.
4. **Or start from a manual** in *Create with AI*: paste your notes, *Copy instructions for the AI*, paste them into any
   chat assistant, then paste its whole reply and *Use this kit*. The result is checked like any other kit.
5. **Save.** It is enabled once the kit is valid; any problem is listed with its step. Kits are saved in
   `~/Documents/Knack/kits/`.
6. **Send it to the phones.** Open *Teacher → Live class*: the phones download new or changed kits when they join and
   keep them offline afterwards.

### If a phone stays on *Connecting*

The phones connect straight to the teacher's computer on TCP port **8765**, with no internet, so both must be on the
**same network**. School and campus networks often break this:

- **Same network.** Compare the computer's address in the room window with the phone's (*Settings → Wi-Fi*). If they
  start differently (for example `172.16.…` and `172.22.…`), they are on different networks: a computer on a cable and
  phones on Wi-Fi often are. Put everyone on the same Wi-Fi.
- **Check from the phone.** Open `http://<computer address>:8765/catalog?room=<room code>` in the phone's browser.
  Text in brackets means the network is fine; a page that never loads means the phone cannot reach the computer.
- **Guest Wi-Fi.** Many guest and student networks stop devices from reaching each other. Use a network of your own:
  the computer's mobile hotspot (Windows: *Settings → Network & internet → Mobile hotspot*), a small router or a phone's
  hotspot.
- **Firewall.** On Windows, allow Knack (or Java, when run from Gradle) when the room first opens, or allow the port from an administrator PowerShell:
  `New-NetFirewallRule -DisplayName "Knack live class" -Direction Inbound -Protocol TCP -LocalPort 8765 -Action Allow`.
- **The computer changed network.** The room shows the address it had when it opened; close it and open it again.
- **iPhone.** Allow Knack in *Settings → Privacy & Security → Local Network*.

## Run it

One codebase, four kinds of device. Screens from an Android phone emulator, the iOS Simulator, the desktop app and a
Samsung Galaxy XR headset:

<table>
  <tr>
    <td align="center"><img src="docs/platforms/android-phone.jpg" height="360" alt="Android phone: the RJ45 kit, sliding the cutter along a ruler to strip the jacket"><br><b>Android phone</b><br>The RJ45 bench</td>
    <td align="center"><img src="docs/platforms/iphone.jpg" height="360" alt="iPhone: the dengue mosquito as a 3D turntable with six numbered points"><br><b>iPhone</b><br>3D turntable of the mosquito</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/platforms/desktop-live-class.jpg" height="250" alt="Desktop: the teacher's live class with the room QR code and four learners' benches"><br><b>Desktop (teacher)</b><br>Live class: room code and each learner's bench</td>
    <td align="center"><img src="docs/platforms/android-xr.jpg" height="250" alt="Android XR: the 3D mosquito placed in the room next to Knack's spatial panel"><br><b>Android XR (Galaxy XR)</b><br>The same APK: the model placed in the room</td>
  </tr>
</table>

| Target | Command |
|---|---|
| Desktop (macOS, Windows) | `./gradlew :desktopApp:run` (add `KNACK_LIVE_ROOM=1` to open the live room, `KNACK_KIT_EDITOR=1` for the kit editor). On Windows use `gradlew.bat`; the JetBrains JDK 21 is required |
| Desktop installer | `./gradlew :desktopApp:packageDmg` on macOS, `gradlew.bat :desktopApp:packageMsi` on Windows (`desktopApp/build/compose/binaries/main/`) |
| Android | `./gradlew :androidApp:installDebug` |
| Android XR | The same Android app: run `./gradlew :androidApp:installDebug` with an Android XR headset or the Android XR emulator connected |
| iOS | Open `iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme |
| Checks | `./gradlew check` and `scripts/checks/run-all.sh` |

## Architecture

One Kotlin Multiplatform module, `shared`, holds the app: every screen, the engine, the scoring, the live-class
client, the drawings and the kits. The three apps around it are thin launchers.

```mermaid
flowchart TB
    subgraph shared["shared · Kotlin Multiplatform + Compose Multiplatform (commonMain ≈ 89 % of the code)"]
        direction TB
        kits["Kits<br/>procedure.json + drawings + 3D turntables"]
        model["model<br/>Procedure, Step types, validator"]
        engine["engine<br/>pure reduce(state, action) + event trace"]
        scoring["scoring<br/>points, critical errors, 0–20 / % / A–F"]
        ui["ui<br/>catalog, practice, scenes, buddy, results, editor"]
        data["history · live · results<br/>Room, WebSocket client, CSV and xAPI"]
        kits --> model --> engine --> scoring
        ui --> engine
        ui --> data
    end
    android["androidApp<br/>one APK"] --> shared
    phone["Android phone / tablet"] --> android
    xr["Android XR headset<br/>spatial panel + .glb model in the room"] --> android
    ios["iosApp<br/>SwiftUI host for the Compose UI"] --> shared
    desktop["desktopApp<br/>teacher: live room (Ktor server) + kit editor"] --> shared
    desktop -. "live class: local Wi-Fi, WebSocket, no internet" .- phone
    desktop -. "live class: local Wi-Fi, WebSocket, no internet" .- ios
```

**A kit is data.** A `procedure.json` lists the steps (`order`, `tapZone`, `tapSequence`, `dragToTarget`, `setValue`,
`hold`, `checklist`, `choose`, `explore`) in English, Spanish and Quechua. It is validated when it loads, so a teacher's
kit and a bundled one go through the same checks.

**The engine is a pure function.** `Engine.reduce(state, action)` returns the next state, with no I/O and no clock of
its own; each answer is recorded as an event (correct, mistake, critical) in the attempt's trace. The same answers give
the same trace and the same grade on every platform. That trace drives the buddy, the sounds and haptics, the score,
the live bench on the teacher's screen and the xAPI export.

**Drawings never decide.** A step's optional `scene` (`rj45-plug`, `crimper`, `breadboard`, `swipe`, `match`…) changes
only how it looks; checking and scoring stay in the engine. That keeps a new drawing from changing a grade.

**Platform code is small and behind `expect`/`actual`:**

| Need | Android | iOS | Desktop (JVM) |
|---|---|---|---|
| Live-class HTTP client | Ktor OkHttp | Ktor Darwin | Ktor CIO |
| Database | Room 3 + bundled SQLite, file in app storage | same | same |
| Sound | `SoundPool` | `AVAudioPlayer` | Java Sound (`Clip`) |
| Haptics | Compose haptic feedback | UIKit feedback generators | none |
| Settings | `SharedPreferences` | `NSUserDefaults` | `java.util.prefs` |
| 3D intro | `.glb` placed in the room (XR) | 36-frame turntable | 36-frame turntable |

Platform files are named `*.android.kt`, `*.ios.kt` and `*.jvm.kt`. The desktop app adds what only a teacher needs: the
embedded Ktor server for the live room, the kit folder, the editor window and the grade export.

**Tested where it runs.** The `commonTest` suite runs on JVM, the Android host and the iOS simulator. The desktop tests
click through the real app (practice, exam, a critical step, the questions, the 3D intro, a live class with four
simulated phones, the kit editor) and save screenshots.

## How it was built

Benjamín Pareja designed and directed Knack: the idea, the kits, the buddy he drew by hand, and the design decisions.
The code was written together with AI coding agents; he reviewed and tested the work and made every commit himself.
[docs/HOW-IT-WAS-BUILT.md](docs/HOW-IT-WAS-BUILT.md) shows how the design grew, from the first Stitch reference to the
bench, with the decisions behind each turn.

![The bench design: wires slid into the plug, a swap explained, the critical crimp, the inspection tag](docs/design/03-the-bench.jpg)

## Code style

The code follows the [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
(`kotlin.code.style=official`). ktlint, with the `ktlint_official` style (`.editorconfig`), and detekt
(`config/detekt/detekt.yml`) run in `./gradlew check` and in CI on every push and pull request; the pre-commit hook
(`scripts/checks/hooks`) runs ktlint, detekt on `commonMain` and the shared tests. The code also follows the conventions
the linters do not enforce: `for` loops rather than `forEach` (which stays only at the end of a call chain), `..<` for
ranges with an open end, string templates rather than concatenation, named arguments for `true` and `false`, `if` for
two-way conditions, extension functions as `private` or `internal` unless another module calls them, two-letter
acronyms in capitals (`CreateWithAIPanel`), and platform files with top-level declarations named `*.android.kt`,
`*.ios.kt` and `*.jvm.kt`.

## License

MIT, see [LICENSE](LICENSE).
