# كواليس · Kawalees

An offline Android app for actors: keep your plays, analyse each character (psychological / physical / social dimensions, a social network, notes), and read or rehearse the script with your lines highlighted.

Native Kotlin + Jetpack Compose. Data stays on the phone and nothing uses the network.

## Build

1. Open the `Kawalees` folder in **Android Studio** (Ladybug 2024.2 or newer).
2. Let Gradle sync. The first sync downloads Gradle 8.11.1, AGP 8.7.3, and the Compose libraries.
3. Plug in your phone with USB debugging on, then press **Run ▶**.
   You can also use **Build → Build APK(s)** and install `app/build/outputs/apk/debug/app-debug.apk` on the phone.

To build from the command line, run `./gradlew assembleDebug` (JDK 17).

## What's inside

| Screen | What it does |
|---|---|
| Plays | Curtain-opening header with sound. Add, open, and delete plays (each delete can be undone). Has the theme picker. |
| Play → Characters | Add characters and mark yours with ★. |
| Play → Script | Paste/type, or import a `.txt` file or a PDF. A PDF is kept so you can view the original pages. The app spots speaker names before «:» and offers to add them as characters. |
| Script reader | Search, zoom, auto-highlight any character's lines, and rehearsal mode. **Highlighter pen** lets you tap a line to colour it (5 colours). Long-press a line to recolour it or remove the colour, and jump between coloured lines. |
| Play → Scenes (optional) | Meisner scene prep, switched on from the play's ⋮ menu. Each scene covers ما الذي يدور حوله؟ / من؟ (others, self, place, likes, dislikes, bio) / متى؟ / أين؟ / لماذا الآن؟, with a progress bar, one-tap fill from your character's network and traits, and copy as text. |
| Character | Three dimension cards with smart suggestions: every trait you pick suggests related traits in all three dimensions and says why (e.g. picking «مدخن» suggests «عصبي»), and contradicting traits are flagged. You can hide suggestions per character with the 💡 button. The screen also has the social-network graph, people cards, notes with **voice notes** (record, playback, seek, caption), and copy as text. |
| Themes | Five themes: ستارة حمرا، ليل الخشبة، ورق النص، زمرد، غروب. |

### PDF import
Each line is rebuilt from where its letters sit on the page, so Arabic comes out in reading order without flipping letters. If a file still comes out wrong, the snackbar offers **الطريقة التانية**, which uses the PDF's own text order. Scanned PDFs (images only) have no text layer, but you can still read them under **الـ PDF الأصلي**.

### How the script reader finds lines
The name is whatever comes before «:», compared loosely: أ/ا, ة/ه, ى/ي and tashkeel don't matter. The reader also handles:
- `سعاد (بغضب): ...`
- a name alone on its own line, with the lines below it counting as that character's until the next blank line
- a dash instead of a colon

Lines that start with `(` or `[` are treated as stage directions.

### Trait suggestions
The trait links and contradictions are in `ui/Traits.kt`. You can add your own: `EDGES` holds related pairs with a weight from 1 to 3, `CONFLICTS` holds opposites, and `ALIASES` holds other spellings.

## Code map
```
app/src/main/java/com/hypatia/kawalees/
  MainActivity.kt          navigation + forced RTL
  AppViewModel.kt          state + persistence
  data/Model.kt            Play / Character / Person / Note + JSON
  data/Store.kt            data.json + scripts/<playId>.txt in app storage
  ui/Theme.kt              colours, relation types, dimensions + suggestions
  ui/Sfx.kt                synthesized sound effects (AudioTrack, no files)
  ui/Components.kt         chips, tag input, dimension card, curtain, dialogs
  ui/PlaysScreen.kt        home
  ui/PlayScreen.kt         characters tab + script tab + importing
  ui/ScriptReader.kt       speaker parsing, highlight, search, rehearsal
  ui/ScriptEditScreen.kt   editor
  ui/Traits.kt             trait graph: related traits, conflicts, aliases
  ui/Meisner.kt            optional scene preparation
  ui/Voice.kt              voice notes: recorder, player, composer
  ui/PdfView.kt            original PDF pages
  ui/CharacterScreen.kt    the character analysis
  ui/NetworkGraph.kt       Canvas social graph
  ui/Importers.kt          .txt and PDF import (position-based Arabic)
```
