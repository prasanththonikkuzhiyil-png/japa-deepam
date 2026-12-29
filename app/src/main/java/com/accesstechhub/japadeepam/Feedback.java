package com.accesstechhub.japadeepam;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/**
 * Sound and vibration for counting.
 *
 * The click plays on the media stream, so the phone's ringer mode cannot silence it: silent,
 * vibrate and do-not-disturb all leave media alone. Only the app's own Sound switch decides
 * whether it plays. The app never reads the ringer mode, never asks for audio focus, and
 * never changes the phone's volume.
 */
public class Feedback {

    /** The app's own click level, not the phone's. The media stream volume still scales it. */
    private static final float CLICK_GAIN = 1f;

    /** The count sound: a bead landing in the bowl, at the app's own level. */
    private static final float COUNT_GAIN = 1f;

    /** Everything that is not the counter taps at this gain, so counting sounds different. */
    private static final float TAP_GAIN = 0.6f;

    private final SoundPool pool;
    private final int clickId;
    private final int beadId;
    private final int bellId;
    private final Vibrator vibrator;

    /** The bead still sounding, so the next count can cut it short instead of piling up. */
    private int beadStream;

    public Feedback(Context c) {
        // media usage, not assistance-sonification: the latter rides the system stream, which
        // the phone mutes in silent and vibrate mode. Media keeps playing.
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build();
        clickId = pool.load(c, R.raw.click, 1);
        beadId = pool.load(c, R.raw.bead_bounce, 1);
        bellId = pool.load(c, R.raw.bell, 1);

        Vibrator v = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vm = (VibratorManager) c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            if (vm != null) v = vm.getDefaultVibrator();
        }
        if (v == null) v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        vibrator = v;
    }

    /**
     * The count sound: one bead dropping, at the app's own level, whatever the ringer is set to.
     * A tap that lands while the last bead is still sounding cuts it short and starts again from
     * the beginning, so fast counting never plays two beads over each other.
     */
    public void sound() {
        if (beadStream != 0) {
            try {
                pool.stop(beadStream);
            } catch (Throwable ignored) {
                // a sound that has already finished has nothing to stop
            }
            beadStream = 0;
        }
        beadStream = pool.play(beadId, COUNT_GAIN, COUNT_GAIN, 1, 0, 1f);
    }

    /** The tap for everything that is not the counter: the click, softer. */
    public void tap() {
        pool.play(clickId, TAP_GAIN, TAP_GAIN, 1, 0, 1f);
    }

    /** The bell at the end of a mala, on the same stream as the click. */
    public void bell() {
        pool.play(bellId, CLICK_GAIN, CLICK_GAIN, 1, 0, 1f);
    }

    public void vibrate(int millis) {
        if (vibrator == null || !vibrator.hasVibrator()) return;
        vibrator.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE));
    }

    public void release() {
        pool.release();
    }
}
