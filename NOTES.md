# Japa Deepam — decisions the build tree must keep

Recorded from the user's instructions relayed through main. Newest first where it matters.

## Tabs

- Four tabs once the Vedas tab arrives: Mantras, Sandhya Namam, Recitations, Vedas.
- Full names, never shortened to fit. His words: "സന്ധ്യ എന്ന് മാത്രം ചുരുക്കി എഴുതരുത്. ചുരുക്കി എഴുതിയാൽ ആളുകൾക്ക് മനസ്സിലാകാതെ പോകും."
- The letters shrink so the names stay on one line. No sideways scrolling, no abbreviated label.
- Measured limit (PIL, unshaped, so an upper bound): three tabs at 200 percent on 320 dp need about 0.41 of the base text size, four tabs about 0.30 (roughly 8.5 dp letters). The autosize floor today is 0.5. So the fourth tab needs either a lower floor, two-line labels at large font scales, or the tab moved into the menu. Open question for when Vedas is built.
- The list tab bar sits only at the foot of the list screens, above the navigation bar. Reading screens keep Previous / Play / Next, never the tabs.
- Tabs, not a row of buttons: he chose tabs, and each tab announces its own name, its selected state and its position (tab 1 of 4) to the screen reader.

## Language

- App language governs every word of the interface and the names of entries in lists, folders and page titles.
- Reading language governs the text and the meaning you read.
- Reading language defaults to Malayalam on a fresh install (build 31). An install that already has a value keeps it.
- The Malayalam numerals choice stays in Malayalam digits in either interface; "YouTube" and "Insta" stay as written.
- Help and About are updated in the same build as any visible change, in both languages.

## Build and delivery

- versionName == versionCode == build number. APK named exactly `Japa Deepam <N>.apk`.
- Never estimate a size; measure with `stat -c %s`. Report md5, sha256, package, permissions and signer SHA-256 from the built file.
- Upload unshared to the Drive root, trash the previous build's file, and attach the APK to the message to main (he receives the file, not the link).
- One final build per round. Do not report a build until every point of the round is in it and checked.

## Duplicates across tabs

- Standing rule from the user: every text appears in exactly one section, and no text may be duplicated across sections. `tools/check-duplicates.py` runs as the first step of build.sh and stops the build (exit 1) on any cross-section duplicate. Report its result with every build.
- It compares unit by unit (mantra words, sandhya stanza or step, recitation page, and the whole entry) across mantras, sandhya, parayanam and vedas.json when present.
- The Kerala household sequence recites six sandhya dusk namas as steps; same section and by design, so it is counted and printed, never failed.
- State at build 34: 55 mantra, 12 sandhya, 7 recitation entries listed, no cross-section duplicate.

- A text lives in one tab only. Its rule: what belongs to mantras stays in Mantras, what belongs to sandhya stays in Sandhya Namam, what belongs to recitations stays in Recitations.
- Applied by data, never by a name list: a sandhya entry whose id also exists in Recitations is not listed twice (build 33), and a sandhya entry whose words equal a mantra's words is not listed twice (in the tree, ships with build 34).
- Audited text-to-text across all three tabs: 6 duplicates. Out of Sandhya Namam: Daivadasakam and Harivarasanam (build 33), plus ഓം നമഃ ശിവായ, നാരായണ നാരായണ നാരായണ, സ്വാമിയേ ശരണമയ്യപ്പാ and the Hanuman dhyana (build 34). Sandhya then holds 13 rows in 7 folders; Mantras 55; Recitations 7.
- The Kerala household sequence keeps those texts as steps; it is one row that opens a step-by-step screen, not a repeat.

## Tab bar

- The label is one line with horizontal scrolling and ellipsis off. `setSingleLine(true)` switches on both, and horizontal scrolling switches off Android's automatic shrink, which is what clipped "Sandhya N…" on a 320 dp screen.
- After layout the bar measures its widest label with the phone's own font and sets one letter size for every tab so the widest fits its share; a last-resort shrink stays as a guard. Three or four tabs go through the same rule.
- Measured at 320 dp (density 3.375): three tabs leave 317 px of text room, four leave 230 px; the widest English label needs about 360 px at the design size, so letters land at 16.7 dp with three tabs and 12.1 dp with four, the same at font scale 1.35 and 2.0.

## Data state in the tree (not yet built)

- The content-audit files are installed in app/src/main/assets (mantras 55, sandhya 20 entries, parayanam 7 entries / 332 pages). Build 33 in the user's hands still carries the older data and 17 sandhya rows.
- With the duplicate rule the sandhya tab lists 12 rows in 7 folders: Vishnu 4, Devi 3, General 1, Ganapati 1, Guru 1, Murugan 1, Sastha 1.
- Left in the cleaned data, reported to main: HTML superscript markup on narayaneeyam page 73, twelve Devanagari verse numbers inside devanagari and latin on pages 25, 59, 70, 73, 90, 100, one pipe in vishnu page 1 ("uvāca |", possibly intended).
- Sources and verification in the app covers mantras and sandhya only; the recitations' new source and verification fields are not shown anywhere yet.
- Ashtapadi pages 23 and 24 have no English meaning in the shipped file; the meaning batch will bring them.

## Navigation (build 34)

- Bar at the foot: Home, Category, More. Short names; the fit guard measures and shrinks only if a name ever does not fit.
- Category is a list of four full width rows: Mantras, Sandhya Namam, Recitations, Vedas. No tabs at the top; the user rejected shrinking four names.
- Each section opens with a Back row and the section name; Back walks up: entries, folders, sections, Home, exit.
- More is a screen: Library, Settings, Help and feedback, About and updates. The top bar keeps the app's name only.
- Counting belongs to Category; while the counter is up the bar at the foot is hidden so the count has the whole screen.
- Home: the app's name in the top bar, then the line for the day and its meaning, in the READING language, one line per local day. Candidates are the 55 mantras (all carry meanings in both languages). Sandhya is excluded on purpose: after the duplicate rule some sandhya entries are no longer listed.
- Vedas has no data yet and shows one line saying it is being prepared; that line comes out when the Rigveda data lands.

## Vedas (build 35)

- Data: the source gzip is kept at data/rigveda.json.gz; `tools/build-vedas.py` writes app/src/main/assets/vedas/index.json plus mandala-1..10.json from it. The app never parses the whole 12.4 MB: the index is 683 bytes, the largest mandala file is 2.4 MB. Measured in the APK: 10 mandalas, 1028 suktas, 10552 verses.
- Screens: Category → Vedas → Rigveda (the only Veda with data) → mandalas → suktas → verse pages. VedasActivity, MandalaActivity, SuktaReaderActivity; the mandala file is read off the drawing thread.
- A verse page: "Sukta N, verse M", the sukta's rishi/chandas/devata, page number, Devanagari and transliteration, then the meaning in the reading language (Vallathol Malayalam, or Griffith English). Next continues into the next sukta and the next mandala.
- 70 verses carry a Vallathol range: the stanza shows on the first verse it covers only. 286 verses have no Griffith verse: they show the sukta's own English.
- The duplicate check now covers the Vedas: no cross-section duplicates. 137 verse texts repeat inside the Rigveda itself (the corpus repeats mantras); reported as notes, not failures.
- If he asks for the single gzip as the asset instead, the app would have to decompress and parse 12.4 MB whole; not recommended.

- Rigveda: 10 mandalas, 1028 suktas, 10552 verses, Devanagari + transliteration + English + Vallathol Malayalam, 12.4 MB plain, 3.3 MB gzipped. Schema is its own, so it needs a loader or a remap.
- Vallathol's stanza often covers two Vedic verses: group by each verse's `malayalam_verses` or the same stanza shows twice.
- 21 hymns have English only at hymn level (Griffith merged verses): those verses carry `english` null and must fall back to the hymn's own blocks.
- Page shape (planned, not built): one verse per page, reached through mandala then sukta. That is one level deeper than today's section → folder → entries, so the Vedas section needs its own third level (mandala, sukta, then the verse pages) when it is built.
- Home carries the app name and the day's line only; the user turned down a continue-reading row.

## Meanings

- One build carries the whole meaning set; do not build per batch. Vishnu Sahasranama (109 pages) and Narayaneeyam (100 pages) come later in batches.
- Merge with `python3 tools/merge-meanings.py FILE... [--dry-run]`. It refuses the whole file if any record names an unknown entry or a page out of range.
- Sandhya per-page meanings live at `texts.<text key>.page_meanings` as `{"1": {"en": "...", "ml": "..."}}`, keyed by the page number the app shows.
- Coverage measured from build 32: mantras 55/55 both languages. Sandhya 19 shown, 16 with both meanings, 3 with none (household sequence, Daivadasakam, Harivarasanam). Parayanam 332 pages, English 121, Malayalam 86; complete in both: Harinama kirtan 68, Daivadasakam 10, Harivarasanam 8; Jnanappana 13 English only; Ashtapadi 22 of 24 English; Vishnu Sahasranama and Narayaneeyam none in either.
- Rama namam pages as the app counts them: 27 stanzas + 102 printed (101 blocks + closing page) = 129.

## Build environment

- `bash build.sh` (sets N). aapt2/javac/d8/zipalign/apksigner under /tmp/bt/android-14; platform /workspace/sdk/platforms/android-34; JDK /tmp/tc/tools/jdk-17.0.12+7.
- Keystore /workspace/TasbeehApp/keystore/tasbeeh-release.jks, alias tasbeeh, password kept outside the tree (see build.sh).
- Output /workspace/out/Japa Deepam <N>.apk.

## Build 37: Home and the reading language
- Reading language starts as Malayalam. Prefs migrates an install that never chose one, once, keyed on `readingLangMlOnce`; a chosen language is never overwritten. Help section 9 says so, in both languages.
- DailyLine takes `m.ml` directly when the reading language is Malayalam, so no other script can stand in.
- Home is no longer a ScrollView. Two weighted boxes: line 1.3, meaning 1.0; both autosize (line floor 0.75x, meaning floor 0.55x) and the meaning sits in its own fillViewport ScrollView as the last resort. Longest line in the set is 115 chars, longest meaning 180.
- Tap feedback: only the counter plays the app click (Feedback, MainActivity 1331/1334/1343). Bar cells are LinearLayout+TextView (navView 988/1019); rows and Back are Buttons (440/464/693/752/906/957/959/1145). Nothing plays its own click or vibrates elsewhere. Fix pending the user's choice of sound, vibration or both.

## Build 38: the Vedas are folders
- assets/vedas/index.json is now the list of Vedas: id, folder, name_en, name_ml, mandalas, suktas, verses. assets/vedas/<folder>/index.json holds that Veda's mandalas, assets/vedas/<folder>/mandala-N.json its suktas. Adding a Veda is one folder plus one line in the top index; no code change.
- VedasActivity lists the Veda folders (a Veda with no texts is not listed). VedaActivity (new, registered in the manifest) lists one Veda's mandalas. MandalaActivity and SuktaReaderActivity carry EXTRA_VEDA; VedasStore keys its caches by Veda.
- tools/build-vedas.py writes the folder layout; tools/check-duplicates.py walks every Veda folder (Vedas still 10552).
- Help section 4 rewritten in both languages: Vedas opens on a list of Vedas, each a folder.

## Build 39: the meaning starts at its first line, and every tap clicks
- Home: no scrolling anywhere now. Two equal boxes; the line is a wrap_content TextView centred in its box, the meaning a wrap_content TextView at the TOP of its box, both autosizing. Line 10..13sp, meaning 7..10sp. Measured with Noto Sans Malayalam (what Android uses for Malayalam) at 280dp text width: longest meaning in the set (180 chars) needs 11sp at 1.35 and 8sp at 2.0 to fit its 657-674px box; longest line (115 chars) needs 13sp at 1.35 and 11sp at 2.0 for 855-877px. The cut came from content taller than a scroll box: a ScrollView can be found part-scrolled, and that is what clipped the top.
- Tap sound: Clicks.tap(view, runnable) is the only tap path outside the counter. 55 sites across 19 screens; setSoundEffectsEnabled(false) on each; Feedback.tap() plays click.ogg at TAP_GAIN 0.6 on the media stream through one shared pool held by JapaApp. Counter keeps sound() at gain 1, its 20ms vibration and the bell; CircleCountView only loses the platform click.
- Help s10 says the tap click exists, in both languages.

## Builds 49 and 50: icon, welcome flame, the lamp always on Home
- Launcher icon from icon-final-1024.png: adaptive background #38110D (the art's own colour), foreground = bowl+flame keyed out of the flat maroon (keep pixels with g>=90 and r>=120), monochrome = the same alpha in white, legacy square and round at all five densities. Verified under circle, squircle and square masks.
- Home: header and tabs fixed, lamp fixed at drawn size above the foot bar, verse + meaning in one ScrollView above it. The lamp band = ART_ROOM (779 of the 1080x2156 art) scaled to the view width, capped at 55% of the height. Never hide the lamp for lack of room.
- Welcome: HomeLamp with no background layer, lightUp() (650ms from nothing to full) then the same breath; still and lit when graphics off or Remove animations on; stopped in onPause.
- LESSON: never retype a hash. Paste the line from sha256sum/md5sum output; printing it twice invites a typo in one of them.

## Build 54 (final of the round, 29 Dec 2026)
- Sukta rows dead: shipped sukta JSON has no mandala field, so Sukta.mandala was 0,
  MandalaActivity passed 0, VedasStore.mandala(veda,0) found nothing, list empty,
  reader finish()ed on load. Fix: Sukta(JSONObject, int mandalaNumber) from the file;
  MandalaActivity passes its own mandala; reader shows vedas_empty instead of closing;
  suktaIndex/verseIndex bounds guarded.
- MantraReadingActivity built prev/next buttons with no listeners: a one-page entry now
  shows Play alone (View.GONE). help_s8 in both languages says so.
- Audit: manifest vs startActivity targets, button built vs wired, header/Back on every
  non-tab screen, 294 string names per language, help s10 vs Settings rows, folder counts
  (55/20/7, 10 mandalas / 1028 suktas / 10552 verses), duplicate check clean.
- Left on purpose: counter Back stays the wide top bar; readers keep their foot bar.
- Drive 1VJK4J0iDhKdU8LEl7xt78cPzkQlNXve3, 4673588 bytes, build 52 trashed.

## Build 55 (Veda speech fix, 29 Dec 2026)
- Cause: SuktaReaderActivity passed "" for the Malayalam verse to Reading.scripts, so the
  spoken text was the Devanagari verse with Vedic svara marks (U+0951/U+0952), while the
  engine was bound to ml-IN (Prefs.speechLang seeded from the app language). The engine
  refused the words; the app had one message for every failure and blamed the engine.
- Fix: spoken() in SuktaReaderActivity now speaks the reading language (ml = malayalamHere,
  en = englishFor, sa = dev); Reading.plain() strips udatta/anudatta accents; applied on the
  mantra, sandhya and parayanam readers too. Tts gained problem()/problemText() with three
  honest messages (engine / language / text) and one retry in the text's own language
  (textLocale) before giving up, restoring the chosen locale after.
- New strings speech_language_missing, speech_text_failed (EN+ML); help s8 says what Play
  reads in both languages.
- Page display unchanged: Devanagari, transliteration, Vallathol Malayalam. The Devanagari
  line is Sanskrit in Devanagari, not Malayalam script.
- Drive 16Y-MCdHZTyJ_kwgZI1Q9-leOg1vzHP-4, 4673588 bytes, md5 8f103f16..., build 54 trashed.

## Build 56 (speak-the-count gate, 29 Dec 2026)
- "Speak the count" now gates EVERY word a count tap makes: the count number, the mantra on the
  first tap, and the mala words. The bell still rings regardless (it is sound, not speech).
  Press-and-hold read-count and the Save warning still speak on purpose (explicit asks).
  Help s3 updated in both languages. Default was already off.
- Defaults checked in code, all already correct: vibrateEach true, soundOn true, speakCount
  false, readingLang "ml".
- Sound assets: only click.ogg (8275 B, 0.34 s, md5 8b8cb316cf585acd0b510fe18d50445c, byte
  identical to the Tasbeeh app's only sound) and bell.ogg (11176 B, 1.6 s). NO bead-drop sound
  exists in either app. Reported to main; waiting on his pick (send a file / approve a made one).
- Drive 1t8UNT0uUmEHbkLetEwHH781Be9Hzc0o0, md5 ac5fdddc568b1c99d7ac3dfb078c5604, 55 trashed.

## Build 57 (bead count sound + Malayalam verse first, 29 Dec 2026)
- res/raw/bead_bounce.ogg = the owner's bead-bounce.ogg, byte for byte (md5
  b3c8154d4748d3d61cd686e2506dac2f, 8542 B, 0.5565 s, Opus/Ogg 48 kHz mono). Master kept at
  sound-source/bead-bounce.ogg + README. minSdk 29 so Opus is safe.
- Feedback.sound() now stops the previous bead stream then plays from the start (beadStream
  field); still gated by prefs.soundOn(); tap() keeps click.ogg at 0.6 gain; bell untouched.
- SuktaReaderActivity.verseBlocks(): ml = Malayalam stanza, Devanagari, Latin; en = Latin,
  Devanagari; sa = Devanagari, Latin. Meaning block suppressed in ml (stanza is the meaning).
- Drive 1lekcRNzf5V7JAWW_Lm-AWOA-kadHhLFR, 4685945 B, md5 a8cea784..., 56 trashed.

## Build 58 (Veda page: verse + both meanings under headings, 29 Dec 2026)
- Data facts (checked over all 10552 verses): every verse has dev, latin, malayalam, and english
  for 10266 of them; 286 verses in 21 suktas have NO english at all; 35 verses are the second of a
  Vallathol pair so malayalamHere() is empty there. There is no Malayalam or English *verse* in the
  data - Vallathol and Griffith are translations, i.e. the meanings.
- SuktaReaderActivity: ml reading = "Meaning in Malayalam" heading + stanza, then "Meaning in
  English" + Griffith (no duplicate); sa = Devanagari verse, then English, then Malayalam;
  en = transliteration, then English, then Malayalam. headed() helper adds bold muted headings
  with setAccessibilityHeading. Missing meaning = one short line (meaning_missing,
  meaning_ml_elsewhere). spoken() = verse then meanings in display order.
- Help s8 rewritten in both languages. Strings 300 per language.
- Mantra/sandhya/parayanam readers untouched (different code path) - told main.
- Drive 1Nuddu7hx0ZMV0p9Ror9a6DVCUhHeZn82, md5 f130e9ea..., 57 trashed.

## Repo hand-off (29 Dec 2026)
- Build 58 source committed locally: commit 51bad763be5d0475748104d360f2c48c333a0415,
  tag build-58, tree 3b662bd210c2c8d1d0227e219cb667172f1bd60e, APK at release/Japa Deepam 58.apk.
  Rebuild from the tree gives identical classes.dex / resources.arsc / AndroidManifest.xml.
- Cannot push: no GitHub credential here, tools github has no push/upload/release, shell refuses
  git remote add. Remote prasanththonikkuzhiyil-png/japa-deepam is EMPTY (no branches, commits,
  tags, releases) as of 12:03.
- Handed main: /workspace/japa-deepam-build58-source.tar.gz (8,081,490 B, sha256 6e3d983f...),
  no .git and no APK. GitHub agent commits it, checks tree hash 3b662bd2..., tags build-58.

## Build 59 (one Animations switch + settings audit, 29 Dec 2026)
- Prefs: animations()/setAnimations() on key "animations", default true. Constructor migration
  "animationsMerged1": animations = graphics && !animationsOff, then remove both old keys.
  graphics()/setGraphics/animationsOff()/setAnimationsOff deleted; every call site now
  prefs.animations(), phone override Prefs.systemAnimationsOff still applies everywhere.
- Settings: Animations toggle + animations_desc at the very top; Graphics row and Animations off
  row removed. Strings graphics_switch/graphics_desc/animations_off deleted (299 strings each).
- Duplicate Back removed inside the scroll on Backup, Sources, Speech (header Back stays).
  Settings' own bottom Back kept on purpose (end of a long list).
- Help s1 (lamp sentence), help s10 (list + sounds + switch), About (sounds, mala words) updated
  in both languages. No "Graphics" anywhere in either strings file.
- Drive 1zjMSIXQ9m489B9o2yO-Y0aszbV6TF-iK, md5 75be71d7..., 58 trashed. Local commits:
  51bad76 build 58, 7a4f7fb build 59 (tags build-58, build-59).

## Keystore and build 59 hand-off (29 Dec 2026)
- Keystore /workspace/TasbeehApp/keystore/tasbeeh-release.jks (PKCS12, 2666 B, created 28 Dec
  2026 16:30, alias tasbeeh, RSA 2048 SHA256withRSA, valid to 15 May 2054, CN=Access Tech Hub).
  Second copy /downloads/tasbeeh-release.jks. Signs both apps.
- The password was in build.sh, NOTES.md and app/build.gradle, so it was in the build 58 tarball.
  Removed from all three; build.sh and app/build.gradle read KS_PASS from the environment;
  the value lives in /workspace/.keystore-pass (600), not in the vault. Offered main a password
  change that keeps the same key (updates still install over the top).
- Build 59 commit amended: f620301, tag build-59, tree 18ecb947. Tarball
  /workspace/japa-deepam-build59-source.tar.gz 8,082,475 B, sha256 4a59f49a..., 109 files,
  no keystore, no password. Rebuild = byte-identical APK contents.
- Update check: /releases/latest on prasanththonikkuzhiyil-png/japa-deepam, build from tag digits,
  first .apk asset, published (not draft/prerelease) release, offers only if newer.

## Keystore password rotated (29 Dec 2026, 12:11)
- Rotation done with keytool -storepasswd; same key, same certificate (signer
  3274fc81...7d), validity 28 Dec 2026 to 15 May 2054. Old password now rejected.
- New password lives in /workspace/.keystore-pass (600) and in the vault item
  "Japa Deepam and Tasbeeh release keystore"; it is in NO file of either tree. build.sh and
  app/build.gradle read KS_PASS from the environment and stop if it is unset.
- Pre-rotation .bak deleted (it opened with the public old password); /downloads/tasbeeh-release.jks
  replaced with the rotated file. Two copies exist, both open only with the new password.
- Private-repo bundle: /workspace/japa-deepam-keystore-bundle.tar.gz (4150 B, sha256 29f3bcb4...),
  keystore + README with the password. Sent to main; for the private repo only.
- Build 58 tarball exposure: password in build.sh, NOTES.md, app/build.gradle (4 places);
  no keystore file ever in a tree or tarball.

## Build 60 (lamp always drawn, 29 Dec 2026)
- MainActivity: homeLamp.setRich(prefs.animations()) -> setRich(true) at all three sites
  (showScreen, onResume, applyAnimations). setAnimating untouched: animations off = still lamp
  and flame at rest (t=0.5, lit=1 -> 99.25% size, 87% alpha), no breathing.
- WelcomeActivity already passed true; unchanged. No other change.
- Drive 1TxCd_6tymAb3qs8754yvsoafCdV8V9uu, md5 7e703cd0..., 59 trashed.

## Build 61 (ring always drawn + three strings, 29 Dec 2026)
- CircleCountView line ~285: ring = malaRing (was malaRing && graphics). graphics still gates
  the bead fade at line 201 with animations. Drawing now independent of the switch.
- help_s1_body, help_s10_body, animations_desc rewritten in EN+ML: lamp and ring always drawn,
  Animations = movement only.
- build.sh N=61, build.gradle 61/61. Drive 1TF3ayxtFXq11N11KjFA_9vOgwrzDTWUr, md5 878a3dcb...,
  build 60 trashed (it had been published as 60, so this one is 61).

## Build 62 (Share row + 20 audit fixes, 29 Dec 2026)
- Share row in More below About: ACTION_SEND text/plain in createChooser, app name + fixed
  releases/latest/download link, content description + tap sound. Help s1 names it.
- Audit fixes 1-20 as in the commit message; notable: ring gate removed from refreshTexts,
  count re-read in onResume, volume keys only in counter mode, bell follows soundOn,
  KEEP_SCREEN_ON in SettingsActivity, rotation state in 4 readers + MainActivity
  (restoreScreen/restoreCounter applied after load), About Back closes the panel, Ui.enabled
  dims disabled buttons, readingLangChosen migration guard, migrateEngineOnce callback,
  VedasStore.text() null helper, inset null checks, Tts.shutdown token bump, ParayanamStore
  off-thread, HomeLamp inSampleSize 2, 48dp foot cells, field content descriptions, theme
  #3B1410, 5 help/about text fixes, 16 unused strings + ic_more removed (287 strings each).
- Drive 11EEyE0ROl6G7diL6yhzr-kF_jXYahpKm, md5 60fe53ea..., build 61 trashed.

## Build 63 (Share row name only + content repairs, 29 Dec 2026)
- Share row: content description removed; share_desc deleted from both languages. Other More
  rows already had none.
- Rigveda mandala-1: 21 Malayalam verses had the scanner's running head ("ഋ?ഗ്വദം [അ. n: അ. m]"
  plus a page number) cut through a word. Removed, words rejoined when the digits were glued to
  the preceding letter, single space otherwise. 0 replacement chars left in the file and in the APK.
  Verses: 1.94.10, 1.95.9, 1.100.12, 1.105.19, 1.112.10, 1.113.19, 1.116.13, 1.117.12, 1.121.11,
  1.122.9, 1.123.9, 1.129.8, 1.135.8, 1.140.9, 1.142.9, 1.161.12, 1.164.12, 1.164.34, 1.166.9,
  1.173.12, 1.186.9
- parayanam.json: 2 <sup> markers removed, 40 Devanagari digits -> Latin (verse numbers), 9 stray
  " |" removed from Vishnu Sahasranama in all three scripts.
- meaning_missing_page added and shown in ParayanamReaderActivity + SandhyaReaderActivity
  (211/332 recitation pages and 4/20 sandhya entries have no meaning).
- Harivarasanam refrain NOT changed: Malayalam only, on all 8 pages, absent from the Latin.
  Reported to main with three options.
- Drive 1gvnoEozD4iahEa0mstKnLDwEI2lfNifk, md5 d6050818..., build 62 trashed.

## Build 64 (Harivarasanam refrain in the transliteration, 29 Dec 2026)
- parayanam.json harivarasanam: every page's latin field now starts with
  "Sharanam Ayyappa Swami Sharanam Ayyappa Sharanam Ayyappa Swami Sharanam Ayyappa\n\n"
  above the verse, matching the Malayalam layout. Meanings untouched, verses unchanged.
  Verified inside the built APK: 8 of 8 pages.
- Meanings for the 211 recitation pages that lack one are NOT in this build (text not received).
- Drive 1HQ4pJPM1260MEt5OLQg63JDrBPYUD8SW, md5 ea4da1f3..., build 63 trashed.

## Build 65 (the prepared meanings files, nothing else, 29 Dec 2026)
- app/src/main/assets/sandhya.json replaced (sha256 fa43bc72dd0310975208ed94f24899fe8f59da751874cf388c7f6f441a0f45e2).
  Five entries gained meanings: household_sequence, daivadasakam, harivarasanam, harinama_kirtan
  gained meaning_en + meaning_ml; sandhya_namaskaram_christian gained meaning_ml. No key removed.
- app/src/main/assets/parayanam.json replaced (sha256 10665ff5ba620408208935d7297382bbba384c735302a992fc0c113ea5800264).
  Thirteen pages changed, all Jnanappana: meaning_en + meaning_ml on each.
- Nothing else touched: every file inside the build 64 and build 65 APKs compared; the only
  content that differs is those two assets. Manifest differs only in versionCode/versionName;
  signature files differ because signing is not byte-reproducible.
- Duplicate check inside build.sh: "no text is duplicated across the sections".
  Listed entries: Mantras 55, Recitations 7, Sandhya Namam 12, Vedas 10552.
- Drive 1piESxCylh_VV6G4giNkcRlLlt17tg8Vp, md5 a66ec8ae..., build 64 trashed.

## Build 66 (the three remaining Vedas, and labels that follow each text, 29 Dec 2026)
- app/src/main/assets/vedas/yajurveda, samaveda, atharvaveda added beside rigveda, exactly as the
  data arrived (67 files: 41 + 5 + 21). Counts checked from the files themselves, not the sender's
  summary: yajurveda 40 adhyayas, 1975 verses (42 with no English); samaveda 4 kandas, 458
  dashatis, 1810 verses (295); atharvaveda 20 kandas, 731 suktas, 5839 verses (83). 9624 verses,
  420 with no English, every verse with Devanagari and Latin, no english_blocks.
- vedas/index.json extended to four Vedas in the order Rigveda, Yajurveda, Samaveda, Atharvaveda,
  each with the counts read from its own index.json and with its own structure words in both
  languages: unit and subunit names plus their plural forms (the counts line needs a plural noun,
  and a Malayalam plural cannot be derived in code without inventing grammar). The sender's top
  index left subunit_ml empty for samaveda and atharvaveda; both are filled from those Vedas' own
  index.json (ദശതി, സൂക്തം).
- Labels now come from the data, not from hardcoded strings:
  mandala_title "%1$s %2$d", sukta_row "%1$s %2$s, %3$d verses", verse_title
  "%1$s %2$s, %3$s %4$d", plus count_named/count_pair/count_verses. veda_row, vedas_counts and
  mandala_row are gone; vedas_empty is now "This text could not be opened." Rigveda reads exactly
  as before (Mandala 1 / Sukta 1, verse 1).
- Yajurveda has one level: its adhyaya row opens straight into the reading instead of a list of
  one row. Samaveda: kanda list, then dashatis numbered as the data numbers them (1.1.1.1).
  Atharvaveda: kanda list, then suktas.
- The three new Vedas carry no Malayalam at all, and the reading default is Malayalam: without a
  change, a Malayalam reading showed no verse and the line "Vallathol's Malayalam of this verse is
  on the page before", which is false for these texts. Now, where a verse has no Malayalam, the
  page shows the verse itself in Devanagari and the Malayalam line says no Malayalam meaning is
  available; where the verse does have Vallathol's stanza on the page before (Rigveda), the old
  line stays. Speech follows the page. Help s8 says so in both languages.
- Help s4 rewritten for the four Vedas and their own levels, in both languages.
- build.sh N=66, app/build.gradle 66/66.
- Duplicate check: "no text is duplicated across the sections"; listed entries Mantras 55,
  Recitations 7, Sandhya Namam 12, Vedas 20176.
- APK 6,714,927 bytes, md5 ee337519ddea794eac946140a08dba91,
  sha256 75bbed496059cbf40fd6f0596d2421d26dcd36b235085122da072ec081b9fcf4,
  signer 3274fc81...337d.
- Against build 65 the APK differs in: AndroidManifest (version), the three signature files,
  classes.dex, resources.arsc, assets/vedas/index.json, and the 67 new files under assets/vedas.
  No other asset changed.

## Build 67 (Nitya Namam: the whole day, and labels that follow the data, 29 Dec 2026)
- app/src/main/assets/sandhya.json replaced with the sender's nitya-namam.json,
  sha256 0bea04f1ca255165407456c81b6556fe299edafda692a2427ddf755cb9c75865, 41 entries, four groups.
  Counts read back from the file: n1 Morning 5, n2 Noon 6, n3 Evening 29, n4 Night 2.
- The section is renamed Nitya Namam / നിത്യ നാമം: sandhya_section (Category row and the Sources
  heading), sandhya_note, Help s4, Help s6 title and body, About. The duplicate checker's own
  section label is renamed too, so the build log reads "Nitya Namam 33".
- The list is the file's structure, not folders by deity: the four groups in the file's order, each
  under its own title as the file carries it (English with the Malayalam in brackets). The evening
  keeps its own sub-headings, from evening_subgroups, each standing where its run of entries
  begins; the lamp verse stands first under Evening, and the eight evening entries with no
  evening_subgroup (the three svasti verses, garuda vandana, venkatesha mangalam, tripurasundari
  dhyana, durga sharana, agajanana) are listed in their own place with no heading of their own,
  because the file gives them none. Groups and sub-headings with nothing to open are not shown.
- Rows shown: Morning 5, Noon 6, Evening 21, Night 2. Eight of the 41 are not listed, by the rules
  the app already had: om_namah_shivaya_sandhya, narayana_nama, swamiye_saranam and
  hanuman_dusk_nama carry the same words as a mantra and are counted under Mantras; daivadasakam
  and harivarasanam have their full pages under Recitations; harinama_kirtan has no fixed text, so
  it stays in Sources; sandhya_namaskaram_christian is out of scope, a naming record.
- Reading page: the verse in every script the data has, the chosen reading language first, then the
  meanings in both languages under their own small bold headings, the chosen one first, and one
  short line where a meaning is missing. Play reads the verse and then both meanings. This matches
  the Veda page; Help s8 says so in both languages.
- Nine entries carry no Devanagari (Malayalam and Tamil compositions): no empty script and no
  switch, the page shows the Malayalam and the Latin line, and the file's script_note is shown
  under the name in the data's own words.
- References kept as they were: household_sequence opens the 28-step screen; sree_rama_sandhya_namam
  reads its 27 stanzas (the refrain is the first line of stanza 1 as printed, so no separate page);
  sree_rama_sandhya_namam_printed reads its 101 printed blocks and the closing verses as a 102nd
  page; daivadasakam 10 verses and harivarasanam 8 verses are read under Recitations.
- SandhyaStore reads devanagari, script_note, evening_subgroup, evening_subgroups; the old
  deity-folder machinery for this section and its four unused group-title strings are gone.
- build.sh N=67, app/build.gradle 67/67.
- Duplicate check: "no text is duplicated across the sections"; listed entries Mantras 55,
  Nitya Namam 33, Recitations 7, Vedas 20176.
- APK 6,727,215 bytes, md5 116fa25d031c2075110899f4ae78c0fb,
  sha256 fd34f545e30ea6b288fb7c667ac6ab69713d911bd98459dbee3c07b5355749c7,
  signer 3274fc81...337d.
- Against build 66 the APK differs in: AndroidManifest (version), the three signature files,
  classes.dex, resources.arsc and assets/sandhya.json. No other asset changed.

## Build 68 (group headings in the interface language, 29 Dec 2026)
- assets/sandhya.json replaced with the sender's corrected nitya-namam.json,
  sha256 fcba7c364a9561ac7fecae126e8ff6ba3e41b18bd8da6be23a0096acf17e3608. Against build 67's file
  the only differences are the added title_en and title_ml on the four groups and the five evening
  subgroups, plus one research note; entries and texts are identical.
- The four group headings now come from title_en / title_ml: Morning, Noon, Evening, Night in
  English and പ്രഭാതം, മധ്യാഹ്നം, സന്ധ്യ, രാത്രി in Malayalam. The combined title is the fallback
  only when both fields are missing.
- The five evening sub-headings use the same rule, but the file carries the English title in both
  fields (title_ml equals title_en), so those five still read in English in Malayalam. Reported;
  a Malayalam title_ml on those five is all it takes.
- Nothing else changed: resources.arsc is byte identical to build 67.
- build.sh N=68, app/build.gradle 68/68.
- Duplicate check: "no text is duplicated across the sections"; Mantras 55, Nitya Namam 33,
  Recitations 7, Vedas 20176.
- APK 6,727,215 bytes, md5 79eee0af7612a3b18977f70270448b05,
  sha256 0b189c7a0f55f9dce7f71346b080a01633cf39a273860932041748e269e91850,
  signer 3274fc81...337d.

## Build 69 (the five evening sub-headings in Malayalam, 29 Dec 2026)
- assets/sandhya.json replaced with the sender's file, sha256
  a7db6017e2bc19489a528c21ded282a7df66f3c60f4d30a7c5706d3af3132ac5. The five evening subgroups now
  carry plain English titles and Malayalam title_ml; g1's title_en lost its bracketed Malayalam.
  Entries and texts identical to build 68; one research note also differs.
- Resolved from the APK's own data: n1 Morning / പ്രഭാതം, n2 Noon / മധ്യാഹ്നം, n3 Evening / സന്ധ്യ,
  n4 Night / രാത്രി; g1 Dusk nama chants / നാമം, g2 Household sandhyanamam sequence / വീട്ടിലെ ക്രമം,
  g3 Community and temple recitations / ക്ഷേത്രവും സമൂഹവും, g4 Naming caution, not a Hindu
  recitation / പേരിനെക്കുറിച്ചുള്ള മുന്നറിയിപ്പ്, g5 Per-deity dusk namas /
  ദേവത അനുസരിച്ചുള്ള സന്ധ്യാനാമങ്ങൾ.
- Nothing else changed: classes.dex and resources.arsc are byte identical to build 68.
- build.sh N=69, app/build.gradle 69/69.
- Duplicate check: "no text is duplicated across the sections"; Mantras 55, Nitya Namam 33,
  Recitations 7, Vedas 20176.
- APK 6,727,215 bytes, md5 d1b542e5c83b6a6b7d13418b75c0b79f,
  sha256 843cec72fccb2062669fb9187493c8c6a45a729c243ed1fc69788f71eb4ffb57,
  signer 3274fc81...337d.

## Build 70 (the Vedas data corrected, 29 Dec 2026)
- Applied the two patch zips in the order given: veda-fixes-build69.zip, then veda-fixes-2-build69.zip
  on top. 27 + 18 files, 37 of them distinct, all under assets/vedas/ and all at paths that exist.
- Every written file's sha256 checked against the hash lists at the top of the two change logs:
  19 files match the first log (the zip-2 files supersede 8 of the first log's names), 18 match the
  second. No mismatches.
- Nothing else in assets/vedas/ moved: 79 files before and after, the set of changed files is exactly
  the delivered set, nothing added or removed.
- Counts after applying, from the tree and again from the APK: rigveda 10 files 1028 suktas 10552
  verses; yajurveda 40/40/1975; samaveda 4/458/1810; atharvaveda 20/731/5839; Vedas 20176.
  Mantras 55, Nitya Namam 41 entries (33 listed by the checker), Recitations 7.
- No code, string, layout or Help change: classes.dex and resources.arsc are byte identical to
  build 69; only the 37 Vedas assets and the manifest's version differ.
- build.sh N=70, app/build.gradle 70/70.
- APK 6,735,407 bytes, md5 94d0de834be81205b0417dff55329162,
  sha256 d85a2ba72d1556b651bb7cc3fc20b4c860f56184b89c47e1407f318dffd993a9,
  signer 3274fc81...337d.

## Build 71 (the Rigveda corrected, 29 Dec 2026)
- Third patch applied on top of build 70's tree: veda-fixes-3-rigveda.zip, 10 files, all under
  assets/vedas/rigveda/. Every sha256 matches changelog3. Exactly 10 files changed and nothing else
  in the tree moved: 82 asset files before and after, nothing added or removed.
- Counts unchanged: rigveda 10 files 1028 suktas 10552 verses; yajurveda 40/40/1975;
  samaveda 4/458/1810; atharvaveda 20/731/5839; Vedas 20176. Mantras 55, Nitya Namam 41 entries,
  Recitations 7.
- Effect on the text: the Rigveda now carries English on all 10,552 verses; the 286 that showed the
  no-meaning line are filled.
- Side effect of the earlier Samaveda renumbering, noted for the record: Samaveda verses without
  English went 295 -> 308, 12 verses that had an English line before the renumbering now have none
  (one more shift from the verse_count fix). Not part of this patch; reported to main.
- No code, string, layout or Help change: classes.dex and resources.arsc byte identical to build 70.
- build.sh N=71, app/build.gradle 71/71.
- APK 6,751,791 bytes, md5 73cbb612b86d09ed91bc7b83fd2d7888,
  sha256 ab70694394cf7ce9c0fbca1a14adca65f0a862c76c20ff64f3b749f0eff432c0,
  signer 3274fc81...337d.

## Build 72 (the Christian naming record taken out, 29 Dec 2026)
- Removed the entry sandhya_namaskaram_christian from assets/sandhya.json, the record marked
  verified-but-out-of-scope that the user found himself. Also removed the evening subgroup whose only
  entry it was (g4, "Naming caution, not a Hindu recitation" / പേരിനെക്കുറിച്ചുള്ള മുന്നറിയിപ്പ്), and
  the now dangling id from the Evening group's entry_ids.
- count_entries 41 -> 40; count_by_group n3 29 -> 27, so 5/6/27/2 sums to 40. Computed from the
  entries' own group field: shubham_karoti (the lamp verse) is one entry that Evening also lists, so
  Evening still lists 28 ids on screen.
- Every other entry, text, heading and field is byte identical: the whole diff is the two count
  lines, the removed id line, the g4 block and the entry block, 33 lines.
- The removed id appears nowhere in the APK (0 files). The "Naming caution" heading is gone.
- The checker's Nitya Namam listed count stays 33, not 32: the removed record never counted as a
  listed entry because its own out-of-scope tag held it out of the list (and it carried no text at
  all). What it did appear in was Sources and verification, and it is gone from there now. Reported.
- No code, string, layout or Help change: classes.dex and resources.arsc byte identical to build 71.
- build.sh N=72, app/build.gradle 72/72.
- APK 6,751,791 bytes, md5 4984ebcbd2070bf551585be99cb3e539,
  sha256 8817b75e36b6c86f6b6300b753b4222bf18f9573fe0f6b70ee292542a837da18,
  signer 3274fc81...337d. assets/sandhya.json in the APK eaf9440de513f988b7bdf6482d3cea056d58bb44bee34eb35f5845e69806bc03.

## Build 73 (bookkeeping off the page, 29 Dec 2026)
- script_note removed from the data: it was on eight entries (sree_rama_sandhya_namam, amme_narayana,
  swamiye_saranam, sree_rama_sandhya_namam_printed, household_sequence, daivadasakam, harivarasanam,
  harinama_kirtan). The word now appears only inside research_notes prose, which the app never reads.
- SandhyaStore.Entry lost scriptNote; SandhyaReaderActivity stopped rendering it as a caption under
  the name. The class comment no longer mentions it.
- New data flag no_meaning_expected on the four pointer entries (household_sequence, daivadasakam,
  harivarasanam, harinama_kirtan). SandhyaReaderActivity's pointer branch now skips the
  "No meaning is available for this page." line when the flag is set; every other page keeps the
  line exactly as it was.
- The other three pointers are read in Recitations, where every one of their pages carries both
  meanings, so the line never showed there; the flag is in place for them all the same.
- Confirmed: entries 40, evening subgroups 4, no entry carries script_note, the flag on exactly the
  four pointer ids, Mantras 55, Recitations 7, Vedas 20176.
- No other data, string, Help text or layout change. Assets changed: sandhya.json only.
- build.sh N=73, app/build.gradle 73/73.
- APK 6,751,791 bytes, md5 ec99b6fa81acedce14a524b9ddab7866,
  sha256 e2199a26bb5a606f8aff19d986f5cede168b0a17f4642d879b6a7aca0560e6a6,
  signer 3274fc81...337d. assets/sandhya.json in the APK
  b2f748fea0d438938d4d4f0061ca04a6f6b69f98d089cd2a0c4ffc7008ac2437.

## Build 74 (add your own mantra taken out, 29 Dec 2026)
- Removed the "Add your own mantra" row at the foot of the Mantras folder list, the add dialog it
  opened (addDialog, inside MainActivity; the add screen was a dialog, not an activity, so no file
  was deleted), and Prefs.addCustomMantra, which only that dialog used.
- Removed the string mantra_add in both languages, the sentence in About ("or add your own"), and the
  sentence in Help s5 ("At the end of the Mantras list you can add your own mantra; press and hold
  one you added to rename or delete it"), leaving "Press and hold a mantra to hear it."
- Kept, on purpose: the "Your own mantras" folder, which appears only when at least one exists, and
  the rename/delete long-press inside it. A mantra added before this build is stored in the app's
  preferences, is untouched, still listed there, still countable and readable. Nothing is dropped
  and nothing is orphaned. If it should go entirely, the folder and rename/delete are a second cut.
- No data changed: categories and counts as they were (Shiva 5, Vishnu 11, Devi 12, Ganapati 5,
  Murugan 4, Hanuman 4, Surya 5, Shanti 6, Kerala devotional 3, Mantras 55), Nitya Namam 40 entries,
  Recitations 7, Vedas 20176.
- Checked in the APK: no "Add your own mantra" in either language, no addDialog or addCustomMantra in
  classes.dex, no string/mantra_add resource. Only AndroidManifest, classes.dex and resources.arsc
  differ from build 73.
- build.sh N=74, app/build.gradle 74/74.
- APK 6,747,695 bytes, md5 1f6ac32dc18dea2b2b1e39f96cc914f6,
  sha256 1925c4bc6975f1a2891dc2a3eccb3e744da462f74de8ec8b069a763a17b7bdb2,
  signer 3274fc81...337d.

## Build 75 (the audited Nitya Namam data, 29 Dec 2026)
- assets/sandhya.json replaced with the sender's audited file,
  sha256 93f4ef80c270b46151a9b2b7ed2a4ae581b757fed3805327811fcdc90fabf3f0, 179,062 bytes: 38
  entries, count_by_group 8/6/22/2, five evening sub-headings (g1, g2, g3, g5, g6). No entry carries
  note, text_note or duration.
- Help s6 rewritten in both languages to name the five sub-headings exactly as the screens do:
  Dusk nama chants / സന്ധ്യാനാമം, Household sandhyanamam sequence / വീട്ടിലെ ക്രമം, Community and temple
  recitations / ക്ഷേത്രവും സമൂഹവും, Per-deity dusk verses / ഓരോ ദേവതയ്ക്കുമുള്ള ശ്ലോകങ്ങൾ, Closing
  shanti verses / സമാപന ശാന്തി ശ്ലോകങ്ങൾ. The rest of Help and About checked: nothing else described
  the naming caution or the morning and night orders, so nothing else needed changing.
- Group and Subgroup now read description_ml and resolve it by the interface language (about(lang)),
  falling back to the other language and then to description. Nothing in the app renders a group
  description today, so this changes no visible text; the store is correct for whenever one is shown.
- Duplicate filter checked and reported: it compares the entry's whole flattened text with the mantra
  set by exact equality (mantraWords().contains(words)), not by substring. ganapati_dusk_nama and
  om_sarvesham_svasti both stay listed although om_gam_ganapataye, om_pranava, om_shanti sit inside
  them. With this data no entry is held back for sharing a mantra's words at all; the three held back
  are daivadasakam, harivarasanam and harinama_kirtan, read under Recitations.
- Rows on the Nitya Namam screen: 8 / 6 / 21 / 2.
- build.sh N=75, app/build.gradle 75/75.
- APK 6,743,599 bytes, md5 b2a18879679a21fdc52bc622deab30c7,
  sha256 c32ccaf6106065f855a1c9196ab57a473930119aec44e4f8f78a85f7343b85fd,
  signer 3274fc81...337d.

## Build 76 (the update notice on Home, 29 Dec 2026)
- assets/sandhya.json replaced with the sender's file, sha256
  f0613120f768aa9fbc17c4cdd3bcabc185f98036d97f94aa3bfaba7d55fc5830, 179,641 bytes, 38 entries, five
  evening sub-headings. Only subrahmanya_dusk_nama differs from build 75: चन्दनलेपिताङ्गं in the
  Devanagari and the transliteration, the printed चन्दनलिप्ताङ्गं recorded in variants, and the
  Malayalam now carrying the prayer (99 -> 209 characters).
- Update notice on Home: a row at the top of the Home column, hidden until the background check finds
  a newer build. Update.check runs once a session off the main thread, started at the end of load()
  so the first frame and the counter never wait for it. Nothing is shown when the check fails, when
  there is no network, when the release has no APK, or when the running build is the same or newer.
- The row: one line (update_notice), a Download button (update_download label,
  update_notice_download_desc as its name) that opens the newest build's APK, and a Close button
  (update_notice_close / update_notice_close_desc) that hides it. The row itself is not an
  accessibility node; it is announced once when it appears and its line and buttons are each named.
  updateNoticeClosed is static, so a rotation inside the session does not bring it back.
- Help s13 gained one paragraph in both languages saying the notice appears at the top of Home, what
  Download does and that Close hides it until the app is opened again.
- build.sh N=76, app/build.gradle 76/76.
- APK 6,747,695 bytes, md5 cdcb594096043dd63c21eeb7bb9000f2,
  sha256 e33a4e6b230c8c6e3bbd5fd488c2e489d2e3fbcf6ac1976a8d5f80efca1c4bee,
  signer 3274fc81...337d. assets/sandhya.json in the APK f0613120...
- The live release is build-75 today, so on this build the check finds 75 <= 76 and shows nothing.

## Build 77 (the Bhagavad Gita, 29 Dec 2026)
- app/src/main/assets/gita/ added: index.json plus chapter-1 to chapter-18, the sender's files
  unchanged. Read back from the APK: 18 chapters, 701 verses, every verse carrying dev, latin,
  malayalam, meaning_ml and english, none empty. index.json sha256
  c67e7e881199ea901b82efd22ae1e2874f0c0490fa6aa85a3a2eb6a72933c657, chapter-2.json
  681ee9c4f7c1d38e81aad37686d65fab5fa89c60004647c9fdbda020810341f6.
- New section in Category, after Vedas: Bhagavad Gita / ഭഗവദ്ഗീത, opening its own screen the way the
  Vedas row does. The four existing sections keep their order and the Gita is appended, because it
  is a new scripture and interleaving it would move rows the user already knows.
- GitaStore reads the index (chapter list plus the text's own words for its levels, so counts read
  "18 chapters, 701 verses" and "47 verses" in either interface language), and one chapter file on
  demand, off the drawing thread.
- GitaActivity: the eighteen chapters in order, each row "1. Arjuna Vishada Yoga, 47 verses", the
  row's accessible name the same text. GitaChapterActivity: one verse per page in the Veda shape,
  chapter name, then the verse number ("Verse 1 of 72" / "ശ്ലോകം 1 / 72") before the text, then
  Devanagari, transliteration, Malayalam script, then the meaning in the interface language;
  Previous, Play and Next at the foot; Play speaks the verse in the reading language's script and
  the meaning shown.
- Help: a new section "Bhagavad Gita" / "ഭഗവദ്ഗീത" placed after Recitations in HelpActivity's list,
  with help_gita_title and help_gita_body in both languages.
- tools/check-duplicates.py now treats the Gita as its own section: "Bhagavad Gita 701" in the
  build log, and "no text is duplicated across the sections".
- Nothing else changed: no other asset, no other string, the counter, ring, notice and Settings are
  untouched. Against build 76 the APK differs in AndroidManifest.xml, classes.dex, resources.arsc
  and the 19 new gita files.
- build.sh N=77, app/build.gradle 77/77.
- APK 6,994,828 bytes, md5 e268846ea5f2fd4c4057ee90be6958e9,
  sha256 aacdd1cbed2ebf779bc1d42e1e364f693c1bbda60bc46b174e98c4f09d8da6b2,
  signer 3274fc81...337d.
## Build 78 (the scriptures under one folder in Category, 29 Dec 2026)

- Category is four rows now, in this order: Mantras, Nitya Namam, Recitations, Scriptures
  (ഗ്രന്ഥങ്ങൾ). The Vedas row and the Gita row are gone from Category; one Scriptures row replaces
  both, so the list is no longer five rows.
- ScripturesActivity is new: Back at the top left, the heading Scriptures / ഗ്രന്ഥങ്ങൾ, and two rows
  in this order: Vedas (വേദങ്ങൾ), Bhagavad Gita (ഭഗവദ്ഗീത). Vedas opens VedasActivity, the Gita opens
  GitaActivity. A text gets a row only when its data is in the app, so Ramayana and Bhagavata have
  no row.
- The screen reader reads the Scriptures row as one item with its own name, like any other section
  row; inside the folder the two rows are read as they are today. The heading is a heading.
- MainActivity: TAB_VEDAS (3) and TAB_GITA (4) are replaced by TAB_SCRIPTURES (3); the two
  sectionRow calls become one, and sectionRow's two branches become one, opening ScripturesActivity
  with openingChild = true, the same pattern the Vedas and the Gita used.
- Nothing about reading changed: VedasActivity, GitaActivity, GitaChapterActivity, GitaStore and
  the vedas/ and gita/ assets are byte-identical to build 77. A chapter or a verse reads exactly as
  it did.
- Help and Guide, both languages: help_s4_body rewritten for four rows and the folder (the Vedas and
  the Gita are read inside ഗ്രന്ഥങ്ങൾ). help_gita_body's first sentence now says the Gita is inside
  Scriptures after the Vedas instead of "the last section of Category". Nothing else in Help changed.
- Strings: scriptures_section added in both languages (Scriptures / ഗ്രന്ഥങ്ങൾ).
- Resolved from the APK's own data: Mantras 55, Nitya Namam 35 listed of 38 entries with
  count_by_group 8/6/22/2 and five evening sub-headings, Recitations 7, Vedas 20,176,
  Gita 18 chapters and 701 verses; check-duplicates.py reports the same five numbers and "no text is
  duplicated across the sections".
- Nothing else changed: no asset touched, the counter, ring, notice and Settings are untouched.
  Against build 77 the APK differs in AndroidManifest.xml, classes.dex and resources.arsc only.
- build.sh N=78, app/build.gradle 78/78.
- APK 6,998,924 bytes, md5 c8296bae4ae8592915dc0bf6e71a5640,
  sha256 7339446bd65f0e2666e5663ba467372a0c8c267b1f5fcfd15b1ecd64a531c858,
  signer 3274fc81...337d.
- Housekeeping, from the release of this build: the source tarball must keep the archive root layout
  builds 61-77 had - the tree itself at the archive root (./NOTES.md, ./app/...), not nested inside a
  JapaMala/ folder. Build 78 was first packed nested and had to be stripped before it could be
  pushed; it is repacked at the root now. Pack with:
  tar --exclude=.git --exclude=build --exclude=out --exclude=release --exclude='*.apk'
  --exclude='*.jks' -czf japa-deepam-build<N>-source.tar.gz -C /workspace/JapaMala .
- The git tree hash (git rev-parse HEAD^{tree}) is not a check on the archive: it hashes git's own
  object layout, so comparing it with an unpacked tarball can never close. It is no longer reported
  as one. The comparable check is the archive content hash: extract the tarball, then
  find . -type f -print0 | sort -z | xargs -0 sha256sum | sha256sum.
## Build 79 (the Gita's Malayalam in Kerala orthography, a burning flame, and an update check that works, 29 Dec 2026)

- Gita data: assets/gita/ replaced with the 19 files main sent. Checked against build 78's own files
  verse by verse: 701 verses, the malayalam field changed in 403 of them, and dev, latin, english,
  meaning_ml, source, verification, the verse keys and every chapter-level field are identical.
  index.json is byte-identical. No verse has an empty malayalam. Counts unchanged: 18 chapters,
  701 verses.
- The flame burns now instead of breathing. HomeLamp.tick() works out every frame from the clock:
  three height components (4.7, 7.9 and 12.7 a second), two width components, two brightness
  components, and a two-component tip lean, at rates that do not line up so the eye never finds a
  cycle. Every 1.1 to 3.0 seconds a deeper flicker of 0.10 to 0.22 seconds dips it further. Height
  stays inside 0.940-1.035, width inside 0.950-1.030, brightness 0.80-1.00, and the tip leans by at
  most about 0.04 of its height, so the flame moves by about 27 px up and 34 px sideways inside a
  full-size artwork that has 1377 px of room above the flame: nothing else on the screen moves or
  reflows. It is drawn from its base, so the wick end stays put.
- The flicker lives in HomeLamp, not in a screen, so Home and the welcome screen both get it and
  neither can drift: WelcomeActivity already builds its own HomeLamp and calls lightUp. Both stay
  under the same switches - Animations off, or the phone's Remove animations setting on, means a
  still flame on both, drawn at its own size. The lighting-up moment is unchanged (650 ms, then the
  flicker carries on).
- Update check: Update.askVersionFile() reads
  https://github.com/prasanththonikkuzhiyil-png/japa-deepam/releases/latest/download/version.json
  and takes build and url from it (also notes), with no content-type check because GitHub serves it
  as application/octet-stream on the final hop. A file that is missing, unreadable, or carries no
  build or no url falls through to the API call, which is unchanged. Both failing is a failure:
  About's Check for updates then says "Could not reach the server. Try again in a moment." /
  "സെർവറിലേക്ക് എത്താനായില്ല. അൽപ്പസമയത്തിനു ശേഷം വീണ്ടും ശ്രമിക്കുക." instead of claiming the app is up
  to date. Home stays silent on failure, and the row, Download, Close, the once-a-session rule and
  the only-when-older rule are untouched.
- Words: help_s1_body, help_s10_body and animations_desc in both languages now say the flame
  flickers / തിരി ഇളകി കത്തുന്നു instead of breathing.
- Resolved from the APK: Mantras 55, Nitya Namam 35 listed of 38, Recitations 7, Vedas 20,176,
  Gita 18 chapters and 701 verses with 403 Malayalam changes present, check-duplicates.py reporting
  the same five numbers and "no text is duplicated across the sections".
- build.sh N=79, app/build.gradle 79/79.
- APK 6,998,924 bytes, md5 6884c39682c7f3d48a7bc613be16ebfb,
  sha256 5564e656a1ae318359a59234d12d66eeb5c76363dcd4959fac73e61b7d34958e,
  signer 3274fc81...337d.
## Build 80 (the sources screen is called Sources and credits, 29 Dec 2026)

- The About button that opens the sources screen is renamed, in all four places at once, in both
  languages: sources_title (the button, the SourcesActivity screen title and the manifest label all
  read it), help_s13_body where the sentence about About and updates names it, and help_s14_title
  with help_s14_body.
  English: Sources and credits. Malayalam: ഉറവിടങ്ങളും അംഗീകാരങ്ങളും.
- The verification labels inside the screen are untouched: ver_verified, ver_no_count, ver_order and
  ver_single_source keep the word ഉറവിടം exactly as they were.
- A code comment in SandhyaStore.java that named the old title now names the new one; comments do not
  reach the APK, and classes.dex is byte-identical to build 79.
- Nothing else changed: no asset, no layout, no other string. Against build 79 the APK differs in
  AndroidManifest.xml, resources.arsc and the signature files only.
- Resolved from the APK: Mantras 55, Nitya Namam 35 listed of 38, Recitations 7, Vedas 20,176,
  Gita 18 chapters and 701 verses, gita chapter-2 sha256 unchanged, check-duplicates.py reporting the
  same five numbers and "no text is duplicated across the sections".
- Tree identifiers: from this build only the tarball's own sha256 and the commit hash are reported.
  The archive content hash is gone: it hashed a sorted file list, and the sort follows the locale of
  whoever runs it, so it did not reproduce on another machine. Never report a check that was not
  tried somewhere other than here.
- build.sh N=80, app/build.gradle 80/80.
- APK 6,998,924 bytes, md5 70f920b65224bc818f7aa82155a3f531,
  sha256 452c4229e87301bf688d0bd8931720721c5596b6ad85514aed855b78af230fe7,
  signer 3274fc81...337d.
## Build 80 (the audit fixes, the sources screen that credits the scriptures, and the five-flame lamp, 29 Dec 2026)

Every numbered item of the build 80 list, and what was done for it.

A. FIXED
- A1: the recitation ids are a Set in code (ParayanamStore.IDS), so the Nitya Namam list leaves
  Daivadasakam and Harivarasanam out from the first open, whichever tab was visited first. Nothing
  is parsed on the main thread to know them. tools/check-duplicates.py now fails the build if that
  set and parayanam.json ever disagree, and it prints the match on every run.
- A2: BackupActivity's restore dialog passes the file's count first, then the count it replaces.
- A3: Prefs.importLibrary copies every field of every record, so the mantra (and anything a later
  build adds) survives a restore. exportJson's currentCount stays written and read by nothing: a
  restore replaces the library and must not change the count in hand.
- A4: Sources and credits lists the recitations (name, verification, source, declared pages), the
  four Vedas (counts, recension, the Sanskrit and English sources with their URLs) and the Bhagavad
  Gita (recension, what each verse carries, then the eighteen chapters). Built off the drawing
  thread; the two files it needs are 2.5 MB. The lamp's credit line is on the same screen.
- A7: the About status line and the Feedback status lines are announced, not only drawn.
- A8: every paging reader says the page after a turn (page number, then the entry's name) through
  announcePage() in SettingsActivity; the requestFocus() calls on a non-focusable layout are gone,
  and the Veda reader announces too, which it never did.
- A9: inSection and the section's scroll are saved and restored, so a rotation or a language change
  keeps the open folder.
- A10: the household sequence builds its store once.
- A11: Test for problems parses the three data files on a background thread; the speech engine check
  and the report write come back to the UI thread.
- A12: a chapter that will not load is shown as empty once, not reloaded for ever.
- A13: the Gita follows the reading language and the script order of every other reader, with both
  meanings under their own headings, the chosen one first.
- A14: the counter's mantra line is two lines at most, autosizing down and ellipsizing, so the count
  button cannot be pushed off the bottom.
- A15: Home's line and meaning are fitted to the room above the lamp: the lamp band never moves and
  the two texts shrink together to a floor before anything scrolls.
- A16: ACCESS_NETWORK_STATE removed; the app uses INTERNET only.
- A17: res/values-night/themes.xml deleted, so the night mode is the app's own maroon from
  values/; the welcome placeholder path sets the bar colours too.
- A18: the Home notice's Download uses Update.download -> Update.install, the same checked path as
  About, with its own status line; it no longer opens a browser.
- A19: about_text names the four sections, Scriptures with the Vedas and the Gita, and the line for
  the day, in both languages, in step with help s4.
- A20: the mandala list adds its rows in batches of 30 on later frames, so a 398-row kanda opens on
  its first frame instead of building 400 buttons at once.

B. REMOVED
- welcome.jpg (unused), the three unused deity strings, the Arabic-Indic numerals option with
  Numeral.ARABIC_INDIC, the "arabic" mapping in Prefs.numerals(), the "ar" branches in Prefs.wrap
  and the two locale helpers, SettingsActivity.addTopBack() and its six calls, and
  MantraStore.hasTraditionalCount() with MantraStore.description().
- Kept, with reasons: SettingsActivity.announceLine() is now used by announcePage(), and
  bottomBar() stays as the extension point every screen without a bar relies on (it returns null and
  the readers override it). The TASBEEH signature block is untouched, as instructed.

C. HELP AND INTERFACE (each mismatch resolved; which side changed)
- D1 words: the rows say Japa / Read / Japa or read / Chant, so help s5 now names those marks and
  points to Sources and credits for the long forms.
- D2 words: help s9 now says Numerals changes the count and the saved numbers only, and that page
  numbers, verse numbers, the mala target and the build number stay western.
- D3 fixed in the app by A1; the sentence stays true.
- D4 words: help s15 now describes the two rows Contact holds, Phone and Email, and what each opens.
- D5 words: help s8 now says a page number appears only when an entry has more than one page, and
  that a Veda page counts its own sukta's verses and a Gita page its chapter's.
- D6 words: help s1 now says the lamp stands under the line and has five flames.
- D7 fixed in the app by A18; help s13's sentence is true of both routes now.
- D8 fixed by A4; sources_note is true now.
- D9 fixed by A19.
- D10 app: restore_message and restore_done take a plural ("1 saved japa", "3 saved japas"), with
  one Malayalam form.
- D11 removed by A13; help_gita_body now says the verse is laid out like every other reading page.
- D12 words: help s3 now says the 108th fills the ring and the next count clears it.

D. THE RENAME
- sources_title, help_s13_body, help_s14_title and help_s14_body: Sources and credits /
  ഉറവിടങ്ങളും അംഗീകാരങ്ങളും. The ver_ labels keep ഉറവിടം. The screen gains the lamp credit:
  "Photo: Dinuraj K (kdinuraj), CC BY 2.0, via Flickr" with the Flickr page URL, in both languages.

E. THE LAMP
- home_lamp.png (1080x2156) and home_flame.png (48x73) replaced.
- HomeLamp draws the flame sprite at five wicks, bottom centre at (0.3167, 0.8922), (0.4277,
  0.8519), (0.5557, 0.9004), (0.5728, 0.8519) and (0.6477, 0.8676) of the artwork. Each has its own
  phase offsets and its own deeper-flicker schedule, so the five never pulse together. The sprite is
  decoded whole (it is 48x73; half size would blur it). The flicker maths, the bounds, the switch
  and the lighting-up moment are unchanged, and the lamp stays invisible to a screen reader.

NOT in this build, as instructed: A5 (targetSdk 36 and an app bundle), A6 and the other content
gaps, and the B additions except where an A item covered them.

- Resolved from the APK: Mantras 55, Nitya Namam 35 listed of 38, Recitations 7, Vedas 20,176,
  Gita 18 chapters and 701 verses, and check-duplicates.py reporting the same five numbers, no
  duplicate text, and the recitation ids matching the data.
- build.sh N=80, app/build.gradle 80/80.
## Build 81 (the seven additions held out of build 80, 29 Dec 2026)

- B1: version.json may carry "sha256"; Update reads it, and the download is checked against it
  before anything is installed. A file that does not match is deleted and reported as
  "The download did not arrive whole. Try again." / Malayalam, on About and in the Home notice.
  A release with no sha256 field still works exactly as before (the signature check remains).
  Both download paths pass the hash through: About's panel and the Home notice.
- B3: the Gita chapter row now carries the chapter's own meaning from gita/index.json
  ("Arjuna's despair" and the rest) as a line under the row, and in the row's content description,
  so a screen reader hears it with the chapter.
- B4: Library's Continue opens the counter (MainActivity with EXTRA_OPEN_COUNTER, CLEAR_TOP and
  SINGLE_TOP) instead of closing onto More with nothing visibly changed.
- B5: share_text carries one sentence saying what the app is, in both languages, between the name
  and the link.
- B6: a text that will not open can be asked for again: the Gita chapter screen and the Veda reader
  show "Try again" / "വീണ്ടും ശ്രമിക്കുക" beside the empty line, which resets the attempt and loads.
- B7: the counter shows the chosen mantra's name, in the app's language, above the mantra itself in
  the reading language, so "Om Namah Shivaya" and ഓം നമഃ ശിവായ sit together. The name line is
  hidden when there is no name or when it would repeat the mantra.
- B8: Keep the screen on now applies to Help, About, Library, Vedas, Gita, Save and Feedback, through
  Prefs.keepScreenOn(); Settings and every screen built on it already had it.
- Not in this build, held for 82 by the owner's decision: the Help folder restructure. The work was
  built, then parked (the eleven sections and the two new screens are saved outside the tree and go
  in next build).
- Data unchanged: Mantras 55, Nitya Namam 38 entries / 35 listed, Recitations 7, Vedas 20,176,
  Gita 18 chapters / 701 verses; the duplicate check and the recitation-id check both clean.
- build.sh N=81, app/build.gradle 81/81.
- APK 6,986,557 bytes, md5 758273182488b87776ffb4f720edad3b,
  sha256 543ada34f7e922ba2c2a717f43ad84ef2539678717f2f7aef3f4f60203a966a9,
  signer 3274fc81...337d. That sha256 is the one build 81's version.json must carry.
## Build 82 (the Help folder and the About screen in labelled parts, 29 Dec 2026)

- Help and feedback now opens on a Help folder at the top. The folder holds eleven sections, in the
  owner's order, each on a screen of its own with only its own text:
  1 Getting started (Home, the line for the day, the nilavilakku, the sections, and using a screen
  reader), 2 Counting (the counter, the mala and its ring, saving and the Library), 3 Mantras,
  4 Nitya Namam, 5 Recitations, 6 Scriptures (the reading pages and the Bhagavad Gita), 7 Settings
  (languages and the settings list), 8 Backup and restore, 9 Updates, 10 Sources and credits,
  11 Help and feedback.
- The text is the help that was already there, moved and split, not rewritten. Every one of the old
  bodies is present word for word in its new section, checked by comparing the shipped strings with
  the build 81 file: 16 old bodies, 0 missing, in both languages. The only new words are the three
  section names the owner chose (Counting, Scriptures, Updates) and the folder's own name.
- New screens: HelpSectionsActivity (the folder, eleven named rows) and HelpSectionActivity (one
  section: its name as a real accessibility heading, then its text). Both are registered in the
  manifest with Help as the parent, and both hold the screen awake. The contact, community, problem
  report and send feedback rows stay on the Help and feedback screen as they were.
- The About screen's body is five labelled parts, each label a real accessibility heading, in both
  languages: What the app does; What is in it (the four sections, the Vedas 20,176 verses and the
  Gita 701); The line for the day; The internet (the update check only); Who made it. All 26
  sentences of the old about_text are present across the five parts, checked the same way. The app
  name, Made by, Version, the Sources and credits row and the pinned Check for updates row are
  untouched, and the layout above the pinned row is untouched: only the text's structure changed.
- about_text, the sixteen help_sN_title/body pairs and help_gita_title/body are gone from both
  strings files, replaced by 22 hs_ strings and 10 about_p strings; both languages have 300 strings.
- Data unchanged: Mantras 55, Nitya Namam 38 entries / 35 listed, Recitations 7, Vedas 20,176,
  Gita 18 chapters / 701 verses; the duplicate check and the recitation-id check both clean.
- build.sh N=82, app/build.gradle 82/82.
- APK 6,986,557 bytes, md5 03a7b1c96463952e23b2701b6bd9702c,
  sha256 e065e5556f4acac676295720574347921b7a2663e3c9850c16f473f6321c368d,
  signer 3274fc81...337d.
## Build 83 (the two missing Samaveda kandas, 29 Dec 2026)

- The patch from the content agent was verified before it went in: the zip's sha256
  (1783325de67b7ac4a705b040e710d603f62fb1f1a354a464a48cec86660e34b1, 25,000 bytes) and the four
  files against its own SHA256SUMS and against the hashes main stated. Applied:
  vedas/samaveda/mandala-5.json f0baa34d... (Aranyaka Kanda, 5 dashatis, 55 verses),
  mandala-6.json 1ab9410a... (Mahanamnyarcika, 1 dashati, 10 verses), samaveda/index.json 610f2384...
  and vedas/index.json c07efce4....
- Samaveda now reads 6 kandas / 464 dashatis / 1,875 verses and the four Vedas 20,241. The four
  existing kandas are byte-identical to build 82's, the other three Vedas' indexes are untouched,
  and no field was added to any of the 1,810 existing verses.
- english_source, the patch's new per-verse string: 35 of the 65 new verses carry one, 30 carry
  null. 23 read exactly "Griffith, this verse"; the other 12 name the verse the English came from
  and what differs (one word, one letter, two words, word order; one takes its English from
  Samaveda 4.6.3.5.1 rather than the Rigveda). VedasStore.Verse reads it, and the Veda page prints
  it under the English meaning only when it is not the plain case, so the 23 stay quiet and the 12
  are visible where the verse is read.
- Sources and credits: each Veda now also lists the kandas that carry a source of their own (the two
  new ones do, with the Sanskrit edition and the English line, which for the Mahanamni states that
  no public-domain English exists), and a count of where the English came from: "English: 23 verses,
  Griffith's translation of the same verse; 12 taken from a near-identical verse, named on the page."
  Both languages. One kanda file is parsed at a time on the background thread.
- About's "what is in it" now says 20,241 verses instead of 20,176, in both languages. The Help text
  quotes no Veda total (only the Gita's 701 and a page-number example), so nothing else changed.
- Data read back out of the APK: Mantras 55, Nitya Namam 35 listed, Recitations 7, Vedas 20,241,
  Gita 18 chapters / 701 verses; the duplicate check reports Vedas 20241 and no duplicate text.
- build.sh N=83, app/build.gradle 83/83.
- APK 7,007,201 bytes, md5 98c4127bcc643a3ad87ccc0c6d9743b2,
  sha256 4c692de77f81a4ced7f315116ce4c580df5c563199721d501c094d7f7aa29de0,
  signer 3274fc81...337d.

## Build 84 (the Ashtapadi meanings, 29 Dec 2026)

- Two data files arrived from the content agent, both checked against the sha256 main stated and
  against their own SHA256SUMS: ashtapadi_meanings-e6260a88.json (50fdd4e9..., 24 pages) and
  parayanam.with_meanings-e5d92e85.json (4bb27a47..., 332 pages). A third,
  parayanam.with_meanings_short_en-f8cce126.json (a63640b6...), was also checked and not used: it
  differs from the full file only in the Ashtapadi's English, which it carries short (318 chars
  average against the full file's 1,189). Both full files use the app's schema
  (ml, latin, dev, meaning_en, meaning_ml), the same 7 entry ids in the same order.
- The full file also rewrote the English meaning of 13 Jnanappana pages, which was not part of this
  build and was not approved. Those 13 were reverted to build 83's text byte for byte before the
  merge; the restored block hashes to
  sha256 c2ee874d2124423369553792501a4a7c979bcd5520a55d8e1475bcd60a19803a, the same value it has in
  build 83's shipped parayanam.json. Reverting the Jnanappana rewrite is a build of its own if it is
  wanted; it is not in this one.
- Deltas against build 83's shipped parayanam.json, field by field over all 332 pages: ashtapadi
  meaning_ml added on 24 pages, ashtapadi meaning_en changed on 24 pages. Nothing else differs -
  same entry ids, same order, same page counts, same top-level and entry-level fields.
- The Ashtapadi English is the corrected text the content agent supplied, and it is visibly
  different from what build 83 showed, so the release notes say so plainly.
- Sources and credits prints the Ashtapadi credit under its entry, in the words the source sets
  (sources_ashtapadi_credit, the same bibliographic text in both languages, edition details and
  all). Help's Sources and credits section now says that where a source sets the words of its own
  credit, the credit is printed under that entry as given - both languages.
- Data read back out of the APK: 332 pages, ashtapadi 24 pages with both meanings, no Ashtapadi
  page left without a meaning (the 209 pages without one are Vishnu Sahasranama 109 and
  Narayaneeyam 100, unchanged from build 83); Mantras 55, Nitya Namam 35 listed, Recitations 7,
  Vedas 20,241, Gita 18 chapters / 701 verses; the duplicate check is clean.
- build.sh N=84, app/build.gradle 84/84.
- APK 6,994,913 bytes, md5 e1c825a68bf4d03f00b856c42106202d,
  sha256 49b57afc0aa942def2cf9d31fb7bece3ed4a6cd94679070376483106e05b8dac, signer 3274fc81...337d.

## Build 85 (deleting the japa on the counter, 30 Dec 2026)

- Deleting the saved japa that is on the counter left activeId and activeName set, so the counter kept
  its name and MainActivity.autosave put the deleted japa back on the next save. The Library delete
  handler now clears both when the deleted id is the active one:
    if (id.equals(prefs.activeId())) { prefs.clearActive(); prefs.setCount(0); }
  setCount(0) is needed as well as clearActive: clearing the active record alone would leave the
  running count to be saved again under a newly generated name, the same resurrection by another
  route. autosave returns early when count <= 0, so nothing is written. Same shape as Tasbeeh
  Counter build 48.
- Continue in Library needed nothing: build 81's B4 fix already sends it to the counter
  (EXTRA_OPEN_COUNTER with CLEAR_TOP | SINGLE_TOP) and MainActivity.onResume already re-reads the
  count (count = prefs.count(); then refreshTextsNow()). Checked in build 84's bytecode before
  touching anything.
- Help and the guide are unchanged: hs2 already says "Library lists every saved japa with its count
  and the date, Continue goes back to one, and Delete removes it" (and the Malayalam line reads the
  same), which the repair makes true rather than wrong. The APK's resource table and its assets are
  byte-identical to build 84's; the only difference in the build is one method body.
- Nothing else in this build. The mantras addendum and the Jnanappana English rewrite are not in it.
- build.sh N=85, app/build.gradle 85/85.
- APK 6,994,913 bytes, md5 a57ee265ab8de06f8fbf61ff2da96473,
  sha256 e6ffc3d58e88a7fd5e0da5a285a400b60fb9ffce1058c43237d294fc470ab2f2, signer 3274fc81...337d.

## Build 86 (the Home notice found in time, and its shape, 30 Dec 2026)

- Why the notice never appeared on his phone: the check ran once per process. startUpdateCheck was
  called only from load() at app start, and the three flags behind it (updateNoticeChecked,
  updateNoticeClosed, updateNoticeFound) are static, so a check made at 5:56 on build 84 - before 85
  was published at 5:57 - marked the process checked and the app never looked again. Nothing was
  persisted, so there was no rule to wait out; there was no rule at all.
- Now: a static long updateNoticeCheckedAt and UPDATE_RECHECK_MS = 15 minutes. startUpdateCheck asks
  again when the last answer is older than that, and onResume calls it (after the existing work), so
  coming back to the app from another app re-checks. The first check of a run stays where it was, in
  load() after the first frame.
- The already-checked branch no longer returns blindly: it re-measures the stored answer against the
  installed build each time, shows it if it is still newer, and hides the row if a build installed by
  hand has caught up. The check callback compares against Update.installedBuild() at answer time, so
  the comparison is always against what is on the phone now.
- A newer answer replaces an older row: updateNoticeShownBuild records what the visible row offers,
  and showUpdateNotice announces again only when the build differs, so a phone left open does not
  repeat the line every fifteen minutes.
- The row's shape, as he asked: the line now names the build - update_notice gained %1$d, "A newer
  version of Japa Deepam is available: build %1$d." and the Malayalam "ജപദീപത്തിന്റെ പുതിയ പതിപ്പ്
  ലഭ്യമാണ്: ബിൽഡ് %1$d." - and the buttons are Close on the left and Download on the right, half the
  row each. The labels are the app's own: update_notice_close "Close" and update_download "Download",
  unchanged. Download still downloads inside the app, checks the release's sha256, then hands the
  file to the installer.
- Fit at font scale 1.35, measured on a 360dp wide screen (the row sits inside the scrolling text
  area above the lamp, so it can never push the lamp or the tab bar): each button is 156dp wide with
  140dp of text room. "Download" needs 114dp, "Close" 63dp, both fit whole. The Malayalam labels are
  wider than their room - ഡൗൺലോഡ് needs 169dp and അടയ്ക്കുക 151dp - so on that width they shrink to
  about 83% and 93% of the set size rather than wrap or clip, which is the app's rule for every
  button; on a 411dp phone both fit at full size. The line wraps to three lines, making the row 174dp
  of the 460dp text area; the verse and its meaning then scroll in the rest.
- build.sh N=86, app/build.gradle 86/86. Resources differ from build 85 only in update_notice, both
  languages; assets are byte-identical.
- APK 6,994,913 bytes, md5 e79678a02fec4d0e1e97ebd4f4ea0cbb,
  sha256 b62d6613418aa4eeb45e82c242fdbf0d2628465bae06415379c5ea1a8914cc0f, signer 3274fc81...337d.

## Build 87 (the Category tab is now Chants, 30 Dec 2026)

- The tab's label and every sentence that named it, in both languages. Five strings changed, all of
  them found by grepping the two string files for "Category" and "വിഭാഗ":
  nav_category: "Category" -> "Chants"; "വിഭാഗം" -> "ജപം".
  about_p1_body: "Choose a mantra from the list under Category." -> "... under Chants.";
    "വിഭാഗത്തിലെ ലിസ്റ്റിൽ നിന്ന്" -> "ജപത്തിലെ ലിസ്റ്റിൽ നിന്ന്".
  about_p2_body: "Category has four sections: ..." -> "Chants has four sections: ...";
    "വിഭാഗത്തിൽ നാലു സെക്ഷനുകളാണ്" -> "ജപത്തിൽ നാലു സെക്ഷനുകളാണ്".
  hs1_body (Help, Getting started): "a bar of three: Home, Category and More. Category holds the
    sections, and it is where counting happens." -> "... Home, Chants and More. Chants holds the
    sections ..."; "Category opens on a list of four sections: ..." -> "Chants opens on ...";
    "ഹോം, വിഭാഗം, കൂടുതൽ. സെക്ഷനുകൾ വിഭാഗത്തിലാണ് ..." -> "ഹോം, ജപം, കൂടുതൽ. സെക്ഷനുകൾ
    ജപത്തിലാണ് ..."; "വിഭാഗം തുറക്കുമ്പോൾ ..." -> "ജപം തുറക്കുമ്പോൾ ...".
- One occurrence of വിഭാഗം is left on purpose, in hs1_body: "ഓരോ വേദവും അതിന്റെ വിഭാഗങ്ങളെ സ്വന്തം
  പേരുകളിൽ അറിയിക്കും", where it means a Veda's own divisions, not the tab.
- Code comments in MainActivity.java and ScripturesActivity.java that named the tab were updated to
  Chants so the source does not mislead later; no behaviour changed.
- Read back out of the APK: "Category" appears nowhere in the resource table; "Chants" appears in
  exactly four strings (nav_category, about_p1_body, about_p2_body, hs1_body); the five Malayalam
  fragments are present and the five old ones are gone. Assets are byte-identical to build 86, so no
  content changed.
- The label is shorter than before in both languages (Chants 6 characters against Category 8, ജപം 3
  glyphs against വിഭാഗം 6), and tab labels autosize anyway, so nothing about the bar changes.
- build.sh N=87, app/build.gradle 87/87.
- APK 6,994,913 bytes, md5 aebe80c76b537d6dcb3391f4cadd3ec5,
  sha256 301c7e26e536a6382d24eb39cc5a46a57a101657237a7d56ee34a7d5def4ba38, signer 3274fc81...337d.

## Build 88 (Reading mode, 30 Dec 2026)

- New switch in Settings, under Speak the count: Reading mode (വായനാ മോഡ്), on to begin with, with
  the note "Read aloud and turn pages" (വായിച്ചു കേൾക്കാനും പേജ് മാറ്റാനും). Keys reading_mode and
  reading_mode_desc. It is its own switch; Speak the count stays about the counting.
- All six reading screens (Gita chapter, mantra, parayanam, sandhya reader, sandhya sequence, sukta)
  hide the whole Previous, Play and Next row while Reading mode is off. Swiping is untouched and
  turns the page either way, and the screen-reader Next page and Previous page actions stay.
- Help hs6 says the row is not there while Reading mode is off.
- build.sh now takes the build number from the environment (N=88) instead of having 87 written in.
- APK 6,999,009 bytes, md5 f680972fd824a431d0b5d7ffd4b6fd73,
  sha256 2e4a1a3b7ceb6dd5cbfea682201771b10d6f0e64bf3b91bf0bb054e1a5b0ad82, versionCode 88.

## Build 89 (Reading mode off to begin with, 30 Dec 2026)

- Reading mode now starts off. A fresh install has it off, and an install that ran build 88 (where
  it started on and the switch recorded no choice) is moved to off once by the migration in Prefs,
  because nobody had chosen it. From this build on, turning it on sets readingModeChosen and that
  choice is never overridden.
- The preference key is readingMode now, with the old textToSpeech key removed by the same migration.
- Nothing else changed: the row of Previous, Play and Next is hidden while it is off, swiping turns
  the page either way, and the screen-reader page actions stay.
- APK 6,999,009 bytes, md5 dce23beb04a66f3329806b00eec2774e, sha256 160e5671f773dacd34032eb03761f158967d55a37dc52fc223303dae833f7d43, versionCode 89.

## Build 90 (the circle says its count, 30 Dec 2026)

- The counting circle now carries the count in its name: a screen reader says "Count 20"
  (കൗണ്ട് 20), and the number changes with every count. count_button_desc was the word alone
  before; its Malayalam was എണ്ണുക and is now കൗണ്ട്, the noun, the same word Vachana Deepam uses.
- The row is unchanged and already reads Save on the left, the circle in the middle, Reset on the
  right; it is kept as it is so the two counters match.
- Help and feedback, section Counting, both languages: says the round button sits in the middle with
  Save on its left and Reset on its right, and that the button is announced with the count.
- APK 6,999,009 bytes, md5 fa931a2f80726c85d91d603db308af28,
  sha256 f0008708fe7952697f35fd0e724f70ed7f7929f9c2582761e07d8d611fddda2c, versionCode 90.

## Build 91 (Save and Reset keep their words, 30 Dec 2026)

- Save and Reset are measured before the circle is: each is given the width its own label needs on
  one line at the phone's text size, plus 2dp of slack. The circle then takes what is left, and it
  gives up its own width first, down to 64dp, before a label is ever broken.
- The row was already pinned at the foot of the counter screen, above the navigation bar, so its
  position is unchanged.
- APK 6,999,009 bytes, md5 812aa8f3410c05f95a0bb37c83750017,
  sha256 f52f6e11e026180440ba607c2ab465515a4bea59a0b4eb4a7a28eecf22196820, versionCode 91.
