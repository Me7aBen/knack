# Knack

Practice hands-on procedures before doing them for real. Knack turns a procedure written as data (`procedure.json`)
into a guided, graded practice on Android, iOS, desktop and Android XR, built with Kotlin Multiplatform and Compose
Multiplatform. About 87 % of the code is shared. A teacher can run a live class from the desktop and export the grades
for an LMS. Everything works offline, with no account.

- **What it does, how it is built and tested, and what is left:** [docs/STATUS.md](docs/STATUS.md)
- **Sound effects and 3D models, and where they come from:** [licenses/sounds.md](licenses/sounds.md),
  [licenses/models.md](licenses/models.md)

## Try it in five minutes

The downloadable builds (Android APK and desktop app) are on the repository's **Releases** page. You can also build
them yourself (see *Run it*). The app follows the device language (English or Spanish); *Settings* changes it.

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
6. **A live class** (desktop and a phone on the same Wi-Fi). On the desktop, *Teacher → Live class* opens a room with a QR
   code. On the phone, tap *Join a live class* and scan it. Start a kit from the desktop: it opens on the phone, the
   bench fills in as the learner works, and *End class* shows the grades with *Export* for Canvas, Moodle or xAPI.
7. **Write a kit.** On the desktop, *Teacher → Kit editor*: edit a kit step by step and see each step as a phone shows
   it, or paste a manual into *Create with AI*. Saved kits reach the phones the next time they join the live class.

## Run it

| Target | Command |
|---|---|
| Desktop | `./gradlew :desktopApp:run` (add `KNACK_LIVE_ROOM=1` to open the live room, `KNACK_KIT_EDITOR=1` for the kit editor) |
| Android | `./gradlew :androidApp:installDebug` |
| iOS | Open `iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme |
| Checks | `./gradlew check` and `scripts/checks/run-all.sh` |

## License

MIT, see [LICENSE](LICENSE).
