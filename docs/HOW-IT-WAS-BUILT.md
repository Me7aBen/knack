# How Knack was built

Knack was built between **20 November and 7 December 2026** for the Kotlin Multiplatform Contest. Benjamín Pareja
designed and directed it: the idea, the kits and their content, the buddy, the design calls and every trade-off below
are his. The code was written together with AI coding agents. He reviewed the work, tested it on real devices, and made
every one of the repository's commits himself; the agents never commit. Each change also had to pass the same automatic
checks: ktlint, detekt, the tests and the repository rules (`scripts/checks/`).

This page shows how the design grew and the decisions that shaped the app, in order.

---

## 1. A first direction, and why it was dropped (22 Nov)

The first reference screens were explored in **Stitch**, in three rounds that changed one thing at a time on the same
screen: density (tiles of 56, 68 dp or connector columns), typeface (Atkinson Hyperlegible won: its 1/l/I and 6/8/9
never look alike) and colour. The criteria: readable at arm's length, usable with gloves, an ordinary mistake and a
critical one told apart without relying on colour alone.

![First direction: list-based screens for ordering wires, a mistake, the critical crimp, the result and the catalog](design/01-first-direction.jpg)

It worked, but it looked like any other app: cards, lists, a generic robot. **Verdict: too ordinary.**

## 2. The bench is the interface (22 Nov)

The second direction drops cards and lists. The whole screen is a **cutting mat seen from above**, and each step
happens on the drawn object: the wires slide into the plug, the crimper is squeezed by its handles. Three styles were
compared (flat, tactile, bold-outline graphic); the graphic one won, and then a dark slate mat won over a light one.

![Three styles of the same step: flat, tactile and bold-outline graphic](design/02-bench-rounds.jpg)

![The chosen bench: slide the wires, two wires swapped, the critical crimp, the inspection tag](design/03-the-bench.jpg)

## 3. The buddy is Benjamín's (22 Nov)

The design tool's robot was discarded. The buddy is the character Benjamín drew by hand: a soft orange shape with no
mouth, whose two eyes carry every emotion. In the app it is drawn in code from a table of shapes, so it can blink, worry
and cheer in step with the engine's events, and the same drawing became the app icon.

![Benjamín's original buddy and his sketches of its emotions](design/04-buddy.jpg)

## 4. From reference to Compose (23 Nov)

The design was rebuilt by hand in Compose Multiplatform (no generated code was copied), measured against the reference
images, with every text in resources and in Spanish from the start. The desktop UI tests render the real screens, which
is how these were captured:

![The first Compose screens: catalog, a step, a mistake explained, a critical step, the result](design/05-in-compose.jpg)

## 5. What the tests could not see (23–25 Nov)

All tests passed, but on an iPhone Benjamín found what a mouse hides: *"the finger covers the part and I have no idea
where to put it"*. Parts now float above the finger with a shadow where they will land, valid holes glow, and tap-tap
works as well as dragging. After practising the RJ45 kit he wrote seven more notes; the biggest one replaced a dial
("turn the dial" looked nothing like the real job) with a **ruler and a cutter** that slide along the drawn cable.

![The ruler steps that replaced the dial, and the plug inspection](design/06-from-the-finger.jpg)

## 6. An icon that says "practice" (25–26 Nov)

The first icon was only the buddy. Benjamín asked for one that tells what the app does; sixteen sketches in three
rounds later he chose the buddy on top of steps 1-2-3: practice, then level up.

![Icon variants: the buddy on three numbered steps](design/07-icon.jpg)

## 7. The teacher's side (24–26 Nov)

- **A live class with no internet.** The desktop opens a room on the local Wi-Fi (an embedded Ktor server with
  WebSockets); phones join with a code or a QR code, the teacher starts a kit on every phone and follows each bench.
- **Grades that leave the room.** Peru grades from 0 to 20, which is not international, so scores can also be shown as
  a percentage or A–F. At the end of class the grades export as CSV for Canvas and Moodle and as xAPI statements, with no
  server and no keys.
- **An editor that stops asking for JSON.** Benjamín opened the first kit editor and said it was *"almost impossible
  for anyone to create something"*. It now edits a kit step by step beside a phone preview, and *Create with AI*
  copies ready-made instructions into any chat assistant the teacher already uses; the reply is checked like any
  other kit. Knack itself never calls an AI service and needs no key.

![The live room with four phones, and the kit editor](design/09-teacher.jpg)

## 8. 3D, and Peru (26 Nov – 6 Dec)

- **Explore before practising.** A kit can open with a 3D model whose numbered points the learner opens one by one;
  *Start* unlocks once all are seen (no read-only steps). Compose does not draw 3D, so the real model floats in the
  room only on Android XR; phones, iPhone and desktop turn a 36-frame turntable of the same model. Both models (a
  multimeter and the dengue mosquito) were made in Blender with scripts written for Knack; the mosquito's is in
  `models/mosquito/`.
- **Kits for what Peru faces today.** Dengue at home, earthquakes and digital scams joined the workshop skills, with
  every fact taken from an official source (MINSA, WHO, CDC, INDECI, SBS). The home screen became two shelves, Peru
  first.
- **Quechua (beta).** Every kit text is data, so adding Runasimi took one field with a fallback to Spanish. Compose
  has no plural rules for `qu`, which crashed "9 steps"; Quechua does not mark plural after a number, so the app uses
  one form there. The Quechua text is a draft that a Quechua speaker is reviewing.

![The mosquito standing in the room on a Samsung Galaxy XR headset](design/10-xr.jpg)

![Today's home screen on a phone and on a tablet](design/08-catalog-today.jpg)

## 9. Rules kept from day one

- **Frozen stack** (Kotlin 2.4.21, Compose Multiplatform 1.12.2, AGP 9.3.3…): changing a version needs its own
  `build(stack):` commit.
- **Offline-first:** no server, account, internet or key to practise; nothing leaves the phone unless the learner joins
  a live class.
- **Every step is done, not read:** order, tap, drag, turn a dial, hold, swipe, match.
- **Scenes change how a step looks, never how it is checked:** the engine and the score do not know about drawings.
- **At least 80 % shared code** (89 % today), checked in CI by `scripts/checks/shared-ratio.sh`.
- **Kotlin coding conventions**, enforced by ktlint and detekt and, for what the linters do not cover, a full pass
  before the submission (see *Code style* in the README).
