package com.accesstechhub.japadeepam;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import java.util.Locale;
import java.util.Set;

/**
 * The app's own voice.
 *
 * One instance is bound to one engine: changing the engine means building a new
 * TextToSpeech, because a live instance keeps the engine it was born with. Every start is
 * watched by a 3 second watchdog, so an engine that never reports itself ready is noticed
 * and spoken about instead of leaving a press silent.
 */
public class Tts {

    private static final int INIT_TIMEOUT_MS = 3000;

    private final Context context;
    private final Prefs prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextToSpeech tts;
    private volatile boolean ready;
    private volatile boolean voiceResolved;
    private volatile String pending;
    private volatile boolean unusable;

    private String requestedEngine;
    private boolean fallbackActive;
    private String boundVoice;
    private String boundLang;
    private boolean triedFallback;
    private long lastStartAt;
    private int voiceAttempts;
    private int token;

    /** Why the last attempt at speech failed, in the reader's terms: null, engine, language or text. */
    private volatile String problemKind;
    private volatile String lastText;
    private boolean retriedTextLocale;

    public Tts(Context c, Prefs p) {
        context = c;
        prefs = p;
        start(prefs.engine());
    }

    private void start(String engine) {
        requestedEngine = engine;
        problemKind = null;
        fallbackActive = false;
        ready = false;
        voiceResolved = false;
        unusable = false;
        voiceAttempts = 0;
        boundVoice = null;
        lastStartAt = System.currentTimeMillis();
        final int my = ++token;
        watch(my);
        try {
            tts = new TextToSpeech(context, status -> onInit(my, status), engine);
        } catch (Throwable t) {
            watchdog(my);
        }
    }

    private void watch(final int my) {
        handler.postDelayed(() -> {
            if (my == token && !ready) watchdog(my);
        }, INIT_TIMEOUT_MS);
    }

    /** The engine never reported itself ready: say so, then use the phone default. */
    private void watchdog(final int my) {
        if (my != token || ready) return;
        try {
            if (tts != null) tts.shutdown();
        } catch (Throwable ignored) { }
        tts = null;

        if (!fallbackActive) {
            fallbackActive = true;
            speakNotice(context.getString(R.string.engine_failed, displayName(requestedEngine)));
            final int my2 = ++token;
            watch(my2);
            try {
                tts = new TextToSpeech(context, status -> onInit(my2, status), null);
            } catch (Throwable t) {
                giveUp();
            }
        } else {
            giveUp();
        }
    }

    private void giveUp() {
        unusable = true;
        voiceResolved = true;
        problemKind = "engine";
        speakNotice(context.getString(R.string.engine_failed, displayName(requestedEngine)));
    }

    private String displayName(String engineName) {
        if (engineName == null) return context.getString(R.string.phone_default);
        String mapped = Prefs.ENGINE_NAMES.get(engineName);
        return mapped != null && !mapped.isEmpty() ? mapped : engineName;
    }

    private void onInit(int my, int status) {
        if (my != token) return;
        if (status == TextToSpeech.SUCCESS && Prefs.ENGINE_NAMES.isEmpty()) {
            // fill the readable engine names once, off the main thread, so no screen shows a package name
            new Thread(() -> {
                try {
                    java.util.List<TextToSpeech.EngineInfo> all = tts.getEngines();
                    if (all == null) return;
                    for (TextToSpeech.EngineInfo e : all) {
                        if (e != null && e.name != null && e.label != null && !e.label.isEmpty()) {
                            Prefs.ENGINE_NAMES.put(e.name, e.label);
                        }
                    }
                } catch (Throwable ignored) { }
            }, "engine-names").start();
        }
        if (status != TextToSpeech.SUCCESS) {
            watchdog(my);
            return;
        }
        try {
            tts.setAudioAttributes(audioAttributes());
        } catch (Throwable ignored) { }

        // Language first: setting it after a voice would throw the voice away.
        boundLang = prefs.speechLang();
        Locale wanted = wantedLocale();
        if (!applyLocale(wanted)) {
            if (!applyLocale(Locale.getDefault())) {
                if (!applyLocale(Locale.US)) problemKind = "language";
            }
        } else {
            problemKind = null;
        }

        ready = true;

        if (fallbackActive) {
            voiceResolved = true;
            flushPending();
            return;
        }
        applyVoice();
    }

    /**
     * Speech goes to the accessibility stream only when an accessibility service is really
     * running; otherwise it goes to the media stream, which is what an ordinary phone plays.
     */
    private AudioAttributes audioAttributes() {
        int usage = accessibilityServiceOn()
                ? AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY
                : AudioAttributes.USAGE_MEDIA;
        return new AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build();
    }

    private boolean accessibilityServiceOn() {
        try {
            android.view.accessibility.AccessibilityManager am =
                    (android.view.accessibility.AccessibilityManager)
                            context.getSystemService(Context.ACCESSIBILITY_SERVICE);
            if (am == null || !am.isEnabled()) return false;
            java.util.List<android.accessibilityservice.AccessibilityServiceInfo> running =
                    am.getEnabledAccessibilityServiceList(
                            android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
            return running != null && !running.isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Sets the stored voice on this engine, retrying while the engine's voices load. */
    private void applyVoice() {
        String wantedName = prefs.voiceName();
        if (wantedName == null) {
            voiceResolved = true;
            flushPending();
            return;
        }
        Voice wanted = findVoice(wantedName);
        if (wanted != null) {
            int result = TextToSpeech.ERROR;
            try {
                result = tts.setVoice(wanted);
            } catch (Throwable ignored) { }
            if (result == TextToSpeech.SUCCESS) {
                boundVoice = wantedName;
                voiceResolved = true;
                flushPending();
                return;
            }
            giveUpOnVoice(wantedName);
            return;
        }
        if (voiceAttempts < 2) {
            voiceAttempts++;
            handler.postDelayed(this::applyVoice, 250);
            return;
        }
        // never hold speech longer than this: speak with the engine default, keep looking
        voiceResolved = true;
        flushPending();
        retryVoiceLater(wantedName, 0);
    }

    private void retryVoiceLater(final String name, final int attempt) {
        if (attempt > 10) return;
        handler.postDelayed(() -> {
            Voice v = findVoice(name);
            if (v != null) {
                try {
                    if (tts != null && tts.setVoice(v) == TextToSpeech.SUCCESS) boundVoice = name;
                } catch (Throwable ignored) { }
                return;
            }
            retryVoiceLater(name, attempt + 1);
        }, 300);
    }

    private Voice findVoice(String name) {
        try {
            Set<Voice> voices = tts.getVoices();
            if (voices == null) return null;
            for (Voice v : voices) {
                if (name.equals(v.getName())) return v;
            }
        } catch (Throwable ignored) { }
        return null;
    }

    private void giveUpOnVoice(String name) {
        voiceResolved = true;
        speakNotice(context.getString(R.string.voice_failed, name));
        flushPending();
    }

    /** Says something out loud without going through the press path. */
    private void speakNotice(String text) {
        try {
            if (tts != null && ready) {
                Bundle params = new Bundle();
                params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1f);
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "notice");
                return;
            }
        } catch (Throwable ignored) { }
        announceQuietly(text);
    }

    private void announceQuietly(String text) {
        try {
            if (context instanceof android.app.Activity) {
                ((android.app.Activity) context).getWindow().getDecorView()
                        .announceForAccessibility(text);
            }
        } catch (Throwable ignored) { }
    }

    private void flushPending() {
        String p = pending;
        pending = null;
        if (p != null && ready) speakNow(p);
    }

    private boolean applyLocale(Locale locale) {
        try {
            int result = tts.setLanguage(locale);
            return result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Told when an utterance finishes, or fails, so a button can show the right state. */
    public interface Done {
        void done(boolean spoken);
    }

    private volatile Done doneCallback;

    public void setDoneCallback(Done d) { doneCallback = d; }

    private void notifyDone(boolean spoken) {
        final Done d = doneCallback;
        if (d == null) return;
        handler.post(() -> d.done(spoken));
    }

    public boolean isReady() {
        return ready && voiceResolved && tts != null;
    }

    /** True when no engine on this phone could be started at all. */
    public boolean unusable() {
        return unusable;
    }

    private static boolean same(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    public boolean speak(String text) {
        if (text == null || text.length() == 0) return false;
        retriedTextLocale = false;
        if (!"engine".equals(problemKind) && !"language".equals(problemKind)) problemKind = null;

        String wantEngine = prefs.engine();
        String wantVoice = prefs.voiceName();
        boolean stale = !same(wantEngine, requestedEngine)
                || !same(prefs.speechLang(), boundLang)
                || (!fallbackActive && voiceResolved && !same(wantVoice, boundVoice));
        if (stale) {
            try {
                if (tts != null) tts.shutdown();
            } catch (Throwable ignored) { }
            triedFallback = false;
            start(wantEngine);
            pending = text;
            return false;
        }

        // a fallback is temporary: retry the chosen engine after a while
        if (fallbackActive && !unusable && System.currentTimeMillis() - lastStartAt > 30000) {
            restart();
            pending = text;
            return false;
        }

        if (!isReady()) {
            if (unusable) return false;
            pending = text;
            return false;
        }
        return speakNow(text);
    }

    private boolean speakNow(String text) {
        lastText = text;
        try {
            tts.setSpeechRate(0.5f + (prefs.speechRate() / 100f) * 1.5f);
        } catch (Throwable ignored) { }
        try {
            tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
                @Override public void onStart(String id) { problemKind = null; }
                @Override public void onDone(String id) { restoreLocale(); notifyDone(true); }
                @Override public void onError(String id) { failed(); }
                @Override public void onError(String id, int errorCode) { failed(); }
            });
        } catch (Throwable ignored) { }
        Bundle params = new Bundle();
        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, prefs.speechVolume() / 100f);
        try {
            int result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "count");
            return result == TextToSpeech.SUCCESS;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * The engine refused the words. Once, before blaming it, try again in the language the words
     * themselves are written in: a Malayalam verse handed to an engine set to English is the usual
     * reason, and it is not a missing engine.
     */
    private void failed() {
        if (!retriedTextLocale && lastText != null) {
            retriedTextLocale = true;
            Locale text = textLocale(lastText);
            if (text != null && !text.getLanguage().equals(boundLanguage()) && applyLocale(text)) {
                speakNow(lastText);
                return;
            }
        }
        problemKind = "text";
        restoreLocale();
        notifyDone(false);
    }

    private void restoreLocale() {
        try {
            if (tts != null) applyLocale(wantedLocale());
        } catch (Throwable ignored) { }
    }

    private Locale wantedLocale() {
        String lang = prefs.speechLang();
        return "ml".equals(lang) ? new Locale("ml", "IN") : Locale.ENGLISH;
    }

    private String boundLanguage() {
        return "ml".equals(prefs.speechLang()) ? "ml" : "en";
    }

    /** The language the words are written in, when the script tells us plainly. */
    private static Locale textLocale(String text) {
        boolean malayalam = false, devanagari = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch >= '\u0D00' && ch <= '\u0D7F') malayalam = true;
            else if (ch >= '\u0900' && ch <= '\u097F') devanagari = true;
        }
        if (malayalam && !devanagari) return new Locale("ml", "IN");
        if (devanagari && !malayalam) return new Locale("hi", "IN");
        return null;
    }

    /** Null, or why speech could not be heard: engine, language or text. */
    public String problem() { return problemKind; }

    /** The sentence a reader shows, saying what is actually missing. */
    public static String problemText(Context c, Tts t) {
        String kind = t == null ? "engine" : t.problem();
        if ("language".equals(kind)) {
            return c.getString(R.string.speech_language_missing, t.languageName(c));
        }
        if ("text".equals(kind)) return c.getString(R.string.speech_text_failed);
        return c.getString(R.string.speech_unavailable);
    }

    private String languageName(Context c) {
        return "ml".equals(prefs.speechLang())
                ? c.getString(R.string.lang_malayalam) : c.getString(R.string.lang_english);
    }

    public void stop() {
        try {
            if (tts != null) tts.stop();
        } catch (Throwable ignored) { }
    }

    public void restart() {
        try {
            if (tts != null) tts.shutdown();
        } catch (Throwable ignored) { }
        tts = null;
        triedFallback = false;
        start(prefs.engine());
    }

    public void shutdown() {
        // a new token first, so the 3 second watchdog cannot speak for a screen that has closed
        token++;
        ready = false;
        try {
            if (tts != null) {
                tts.stop();
                tts.shutdown();
            }
        } catch (Throwable ignored) { }
        tts = null;
    }
}
