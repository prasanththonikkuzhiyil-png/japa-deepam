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
