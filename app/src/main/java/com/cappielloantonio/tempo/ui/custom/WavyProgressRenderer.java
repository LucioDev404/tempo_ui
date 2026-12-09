package com.cappielloantonio.tempo.ui.custom;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

import com.cappielloantonio.tempo.R;

/**
 * Draws the M3 Expressive wavy progress bar and drives its animation.
 *
 * <p>Track, buffered and played segments all ride the same wave, so the bar reads as
 * one continuous line and only the colour marks the segments. Shared by the full
 * player's scrubber and the mini player's bar, which keeps both at the same speed by
 * construction.
 */
public final class WavyProgressRenderer {

    /**
     * Seconds for the wave to travel one full wavelength. This is the one speed knob:
     * the full player's scrubber and the mini player's bar both read it, so they cannot
     * drift apart.
     *
     * <p>At the 16dp wavelength this is 48px on a 3x display, so the crest moves at about
     * 170px/s and takes roughly six seconds to cross a 1080px bar. The number is chosen
     * for the character of the motion: calm enough that the eye reads a current rather
     * than a shimmer, and slow enough that the wave does not pull the eye away from the
     * played position when the bar is being dragged.
     */
    private static final float CYCLE_SECONDS = 0.28f;

    /** The amplitude breathes on a slower clock, so the wave reads as live rather than looping. */
    private static final float BREATH_SECONDS = 1.9f;
    private static final float BREATH_DEPTH = 0.28f;

    /** Distance over which the wave grows from flat to full amplitude. */
    private static final float RAMP_DP = 8f;

    /**
     * Points used to approximate one wavelength of the sine curve.
     *
     * <p>The curve is rebuilt every frame, so this sets the frame cost as much as the
     * smoothness: at twelve points the chord error stays well under a pixel, below what a
     * 4dp stroke can show, while the bar stops spending the frame budget on path segments
     * nobody can see.
     */
    private static final int SAMPLES_PER_WAVELENGTH = 12;

    /** Floor for the sample step, so a low-density screen does not over-sample the curve. */
    private static final float MIN_STEP_PX = 2f;

    /**
     * No progress update for this long means paused or buffering, and the wave parks.
     * Position arrives about once a second, so this is measured in time, not frames.
     */
    private static final long STALL_TIMEOUT_MS = 1500;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private final float amplitudePx;
    private final float wavelengthPx;
    private final float rampPx;
    private final float stepPx;

    private float wavePhase;
    private float breathPhase;

    private boolean running;
    private boolean scrubbing;
    private long lastFrameMs;
    private long lastProgressMs;
    private View host;

    private final Runnable frame = new Runnable() {
        @Override
        public void run() {
            if (!running || host == null) return;

            long now = SystemClock.uptimeMillis();
            float deltaSeconds = (now - lastFrameMs) / 1000f;
            lastFrameMs = now;

            if (now - lastProgressMs > STALL_TIMEOUT_MS) {
                stop();
                host.invalidate();
                return;
            }

            advance(deltaSeconds);
            host.invalidate();
            host.postOnAnimation(this);
        }
    };

    public WavyProgressRenderer(Context context) {
        amplitudePx = context.getResources().getDimension(R.dimen.wave_amplitude);
        wavelengthPx = context.getResources().getDimension(R.dimen.wave_wavelength);
        rampPx = RAMP_DP * context.getResources().getDisplayMetrics().density;
        stepPx = Math.max(MIN_STEP_PX, wavelengthPx / SAMPLES_PER_WAVELENGTH);
    }

    private void advance(float deltaSeconds) {
        wavePhase = wrap(wavePhase + (float) (2 * Math.PI) * (deltaSeconds / CYCLE_SECONDS));
        breathPhase = wrap(breathPhase + (float) (2 * Math.PI) * (deltaSeconds / BREATH_SECONDS));
    }

    private static float wrap(float phase) {
        return phase > 2 * Math.PI ? phase - (float) (2 * Math.PI) : phase;
    }

    /**
     * Begins the frame loop.
     *
     * <p>Deliberately independent of the system animator scale: devices that switch animations
     * off (a common lab and accessibility setting) would otherwise park the wave as a still
     * image, and the wave is the indicator, not decoration. The loop is driven by
     * postOnAnimation, so it follows vsync and stops as soon as the bar leaves the screen.
     */
    public void start(View host) {
        this.host = host;
        if (running || scrubbing) return;

        running = true;
        lastFrameMs = SystemClock.uptimeMillis();
        lastProgressMs = lastFrameMs;
        host.postOnAnimation(frame);
    }

    public void stop() {
        running = false;
        if (host != null) host.removeCallbacks(frame);
    }

    /**
     * Parks the wave while a finger is on the bar.
     *
     * <p>A scrub is the one moment the bar has to hold still: the handle is what the eye
     * tracks, and motion underneath it reads as the handle wandering off the finger. The
     * drag's own redraws keep the handle under the touch, so the loop resumes from the
     * same phase as soon as the finger lifts.
     */
    public void setScrubbing(boolean scrubbing) {
        this.scrubbing = scrubbing;
        if (scrubbing) {
            stop();
        } else {
            markProgress();
        }
    }

    /** Call whenever the position moved, so the wave keeps travelling. */
    public void markProgress() {
        lastProgressMs = SystemClock.uptimeMillis();
        if (!scrubbing && !running && host != null && host.isAttachedToWindow() && host.isShown()) {
            start(host);
        }
    }

    /**
     * Draws track, buffered and played as one continuous wave, plus the playhead dot at the
     * played position and the stop indicator sitting on the line at the far end.
     */
    public void draw(Canvas canvas,
                     float left, float right, float centerY, float strokeWidth,
                     float playedFraction, float bufferedFraction,
                     int trackColor, int bufferedColor, int activeColor,
                     float stopRadius, float stopGap, float playheadRadius) {

        if (right <= left) return;

        float available = right - left;
        float breath = 1f + (float) Math.sin(breathPhase) * BREATH_DEPTH;
        float amplitude = amplitudePx * breath;

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(strokeWidth);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);

        // The whole track rides the wave, so every segment shares one phase.
        paint.setColor(trackColor);
        buildPath(left, right, centerY, left, amplitude);
        canvas.drawPath(path, paint);

        float activeLimit = right - stopRadius * 2f - stopGap;
        float bufferedEnd = Math.min(left + available * clamp(bufferedFraction), activeLimit);
        float playedEnd = Math.min(left + available * clamp(playedFraction), activeLimit);

        // Buffered, drawn quiet so it reads as a hint rather than a second bar.
        if (bufferedEnd > playedEnd) {
            paint.setColor(bufferedColor);
            paint.setAlpha(90);
            buildPath(left, bufferedEnd, centerY, left, amplitude);
            canvas.drawPath(path, paint);
            paint.setAlpha(255);
        }

        if (playedEnd > left) {
            paint.setColor(activeColor);
            buildPath(left, playedEnd, centerY, left, amplitude);
            canvas.drawPath(path, paint);
        }

        // Playhead: the dot marks where playback is, the way a handle reads on a slider.
        // It sits on the flat centre line for the same reason the stop indicator does.
        if (playheadRadius > 0f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(activeColor);
            canvas.drawCircle(playedEnd, centerY, playheadRadius, paint);
        }

        // Stop indicator sits on the flat centre line, matching how the wave starts flat
        // at the leading edge. A dot that rode the wave would look like it was sliding.
        float stopX = right - stopRadius;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(activeColor);
        canvas.drawCircle(stopX, centerY, stopRadius, paint);
    }

    private static float clamp(float fraction) {
        return Math.min(1f, Math.max(0f, fraction));
    }

    /** Vertical offset of the wave at an absolute x, measured from the bar's left edge. */
    private float offsetAt(float x, float originX, float amplitude) {
        float distance = x - originX;
        if (distance <= 0) return 0f;

        float ramp = Math.min(1f, distance / rampPx);
        float angle = (float) (2 * Math.PI * (distance / wavelengthPx) + wavePhase);
        return (float) Math.sin(angle) * amplitude * ramp;
    }

    private void buildPath(float startX, float endX, float centerY, float originX, float amplitude) {
        path.reset();
        if (endX <= startX) return;

        path.moveTo(startX, centerY + offsetAt(startX, originX, amplitude));

        for (float x = startX + stepPx; x < endX; x += stepPx) {
            path.lineTo(x, centerY + offsetAt(x, originX, amplitude));
        }

        path.lineTo(endX, centerY + offsetAt(endX, originX, amplitude));
    }
}
