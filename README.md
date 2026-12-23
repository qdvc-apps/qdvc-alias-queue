# QDVC Alias Queue (Android)

Shown on the phone as **Alias Queue**.

A small Android app that keeps a queue of spare email aliases, ready for the
moment someone asks for your email address in person (at a hotel check-in, a
gym front desk, a shop's loyalty scheme), when creating a fresh alias on the
spot is too fiddly.

You create a dozen or so aliases in advance with your "hide my email" style
service, paste them into the app, and from then on the next one is always one
tap away. When you hand one out, you tap it and type what it was for; the app
moves it to your history, so you can later tell which service an alias was
given to (and therefore who leaked or sold it, if spam starts arriving there).

The app works with any alias service. It doesn't talk to the service: it only
stores the addresses you give it.

- **Language / UI:** Kotlin, Jetpack Compose, Material 3, single Activity.
- **applicationId / namespace:** `qdvc.aliasqueue.android.app`
- **Toolchain:** Gradle 9.9.4 (wrapper), Android Gradle Plugin 9.5.3 with
  built-in Kotlin, Kotlin 2.4.21 (Compose compiler plugin), Compose BOM
  2026.12.00, JDK 17 bytecode.
- **SDK levels:** minSdk 26 (Android 8.0), compileSdk 37.2, targetSdk 37
  (Android 17). Compose 1.13 requires compiling against API 37.1 or later; a
  minor API level is set with the `compileSdk { version = release(37) { minorApiLevel = 2 } }`
  block, because `compileSdk = 37` means 37.0.
- **Permissions:** none.
- **Icon:** "Boo", a friendly ghost with an @ on its belly, with a themed
  (monochrome) layer for Android 13+. Sources and generator: `design/icon/`.

## Using it

The bottom bar has three slots.

1. **Next**: the next few aliases (three by default) as large cards. The top one
   is marked **Next**.
   - **Tap a card** to mark it as used. A dialog asks what it's for, with the
     keyboard already up, and takes an optional note. Leaving "Used for" blank is
     fine; you can fill it in later. A snackbar offers **Undo**, which puts the
     alias back exactly where it was.
   - Each address stays on one line, shrinking to fit if it's long. The
     labelled **Copy** and **Show large** buttons sit on their own row beneath it.
   - **Copy** puts the address on the clipboard, for signing up on your own phone.
   - **Show large** opens a full-screen view for showing someone your screen or
     reading the address out. The part before the @ is spelled in the NATO
     alphabet ("quiet7" is Quebec, Uniform, India, Echo, Tango, Seven), and
     the screen stays on while it's open. You can mark the alias as used from
     there, too.
   - A **low-stock banner** appears when only a few aliases are left (four or
     fewer by default), with a shortcut to add more.
   - The **⋮ menu** holds Add aliases and Settings.
2. **Queue**: every queued alias, in order. Tap one to mark it as used, or use
   its ⋮ menu to show it large, copy it, move it to the front or back, or delete
   it. **+** adds aliases.
3. **Used**: what each alias was handed out for, most recent first, with a
   search box that matches services, addresses and notes. Tap a record to see it
   in full, edit it, copy or show the address, put it back in the queue (if it
   was never actually handed out), or delete it.

**Adding aliases.** Paste as many as you like at once: one per line, or
separated by spaces, commas or semicolons. `mailto:`, angle brackets and quotes
are stripped. The dialog shows as you type how many it will add, how many are
already in your list (queued or used: the same alias is never queued twice),
and anything it doesn't recognise as an address.

**Settings** (from Next's ⋮ menu): appearance (automatic, light or dark), the
light and dark colour themes (Daylight, Midnight, OLED Black), how many aliases
Next shows (1 to 6), the low-stock threshold (0 turns it off, up to 20), and
backup export and import.

## Where the data lives

All aliases and records are kept in one JSON file, `aliases.json`, in the
app's private storage. That folder is included in Android's own app backup if
you have it turned on. **Export backup** writes the same JSON to a file you
choose; **Import backup** adds the entries from such a file and skips any
address already present, so the copy on the phone always wins.

```json
{ "format": "qdvc-alias-queue", "version": 1,
  "aliases": [
    { "id": "…", "address": "quiet7@duck.com", "addedAt": 1766300000000,
      "usedAt": null, "service": null, "note": null } ] }
```

The array order is the queue order (for entries with no `usedAt`). Times are
milliseconds since the epoch.

Saving is crash-safe (`AtomicFile`), and every change is written before it is
shown, so a failed write changes nothing and says so. If the file ever can't be
read, it is copied aside as `aliases-unreadable-<time>.json` before anything new
is written.

## How it follows the QDVC Android conventions

This is not a folder-backed editor, so it doesn't use the specification's
workspaces, switcher or search index. It does follow the
[QDVC Android app specification](https://github.com/qdvc-apps/qdvc-android-app-specification)
and [QDVC Checklists](https://github.com/qdvc-apps/qdvc-checklists-android) in
the following ways:

- **Haptics (spec A9/B14).** Everything goes through one `Haptics` class
  (`ui/components/Haptics.kt`) calling `View.performHapticFeedback`, so the
  system's touch-feedback setting is honoured and no `VIBRATE` permission is
  needed. Taps use `VIRTUAL_KEY`, never the too-faint `CONTEXT_CLICK`; commits use
  `CONFIRM`, deletions and Undo use `REJECT` (both API 30+, with `LONG_PRESS` as
  the fallback). Disabled controls, opening menus and cancelling dialogs are
  silent. The full event table is in the class's comment.
- **Transitions (spec A8/B7).** There are two vocabularies (`ui/components/Motion.kt`).
  Switching bottom-bar slots uses the non-directional scale-and-fade. Moving in
  depth (a Used record, Settings pages, opening Show large or Settings over the
  tabs) uses the horizontal slide. Every `AnimatedContent` snaps its size, to
  avoid the diagonal-drift glitch.
- **The bottom bar blends into the system navigation bar (spec A6/B4).** This
  app targets SDK 37, and from Android 15 the window colour approach used by QDVC
  Checklists (which targets 34) is ignored. Instead, `MainActivity` makes both
  system bars transparent with explicit `SystemBarStyle.light/dark` styles (the
  no-argument `enableEdgeToEdge()` leaves a translucent scrim over three-button
  navigation) and turns off navigation-bar contrast enforcement. The app's
  `NavigationBar` keeps its default insets, so it extends behind the
  back/home/recents buttons, and uses the plain `surface` colour with no tonal
  elevation, the same colour as every top bar. Icon contrast follows the app's
  own light/dark setting, and is re-applied when it changes.
- **Insets and keyboard (spec B2).** Each inset edge has one owner, the manifest
  declares `adjustNothing`, and the bottom bar hides while the keyboard is up.
- **Back (spec A2).** Wherever there is a toolbar back arrow, system back runs the
  same lambda. System back on Queue or Used returns to Next, and on Next it closes
  the app. Re-tapping Used while a record is open returns to the list.
- **Lists keep their place** across slot switches: their states are held above
  the slot-switching `AnimatedContent`.
- **Themes are data** (`assets/themes/*.json`), as in the specification.

## Building

Open the folder in a current Android Studio and let it sync, or use the script:

```sh
scripts/build-app.sh                   # build the personal APK
scripts/build-app.sh --install         # build, install on your phone over Wi-Fi, and open it
scripts/build-app.sh --install --debug # the debuggable build, only when you need the debugger
```

**Which build lands on the phone.** By default the script builds the
`personal` build type: the release code, not debuggable, signed with this
computer's automatic debug key (`~/.android/debug.keystore`, which the Android
Gradle Plugin creates by itself). That's deliberate. On GrapheneOS a debuggable
build runs interpreted, because the Android runtime gives debuggable apps no
ahead-of-time code and GrapheneOS turns the JIT off, so a debug build there is
noticeably slower than the app really is (Cursed Knowledge:
[On GrapheneOS, debug builds run interpreted](https://github.com/qdvc-apps/qdvc-cursed-knowledge/blob/357ac016271a2340edfcb3c25102f00296fa9cdc/reports/processed/2026-12-23-android-build-debug-builds-run-interpreted-on-grapheneos.md)).
Because both builds use the same key, either installs over the other and keeps
the app's data. The key belongs to the computer: installing from a second
computer fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE` unless you copy
`~/.android/debug.keystore` across. In Android Studio, pick `personal` in the
**Build Variants** panel for the same build (the debugger can't attach to it).

After opening the app, the script checks it's still running a few seconds
later. If it isn't, it prints the phone's crash log (cleared just before
launch), since an app that crashes while starting simply closes, with nothing
on the phone to say why. With `--debug` on a phone whose JIT is off, it warns
that the build will run interpreted there.

`--install` uses wireless debugging (Android 11 or later). The first time, it
walks you through pairing: on the phone, turn on Settings > Developer options >
Wireless debugging, tap "Pair device with pairing code", and type the code the
script asks for. After that, the phone is found on the network by itself
whenever wireless debugging is on and both are on the same Wi-Fi. Reinstalling
keeps the app's data. See `scripts/build-app.sh --help` for the other options
(`--debug`, `--serial` for a USB phone or emulator, `--java-home`, `--pair`,
`--no-launch`, `--clean`).
The script finds the Android SDK and a JDK 17 or later (a full JDK with
`javac`, not just a Java runtime): `JAVA_HOME` if that is one, otherwise
Android Studio's bundled JDK, otherwise the newest JDK installed. To choose
one yourself, pass `--java-home`; it takes priority over `JAVA_HOME`, and a
folder that isn't a JDK 17+ is refused with the reason rather than replaced:

```sh
scripts/build-app.sh --install --java-home ~/android-studio/jbr
```

It runs on macOS and Linux (including macOS's bash 3.2).

Unit tests: `./gradlew test`.

The pure logic (queue operations, address parsing, spelling, date and message
text) is in `model/` and `util/`, with no Android dependencies, and is covered by
`PureLogicTest`. `AliasJsonTest` round-trips the storage format through the real
`org.json` (added as a test dependency, because local unit tests otherwise only
see Android's stubs).

## Cursed Knowledge

This project is part of the [QDVC suite](https://github.com/qdvc-apps) and
follows the [QDVC Cursed Knowledge](https://github.com/qdvc-apps/qdvc-cursed-knowledge)
document. Reports of new platform gotchas met while building this app go in
[`cursed-knowledge-reports/`](cursed-knowledge-reports/), to be filed in that
repository's inbox.
