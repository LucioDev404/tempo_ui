package com.cappielloantonio.tempo.ui.custom;

import android.animation.ValueAnimator;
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
 * player's scrubber and the mini player's display-only bar, which keeps both at the
 * same speed by construction.
 */
public final class WavyProgressRenderer {

    /** Seconds for the wave to travel one full wavelength. */
    private static final float CYCLE_SECONDS = 0.45f;

    /** The amplitude breathes on a slower clock, so the wave reads as live rather than looping. */
    private static final float BREATH_SECONDS = 1.9f;
    private static final float BREATH_DEPTH = 0.28f;

    /** Distance over which the wave grows from flat to full amplitude. */
    private static final float RAMP_DP = 8f;

    /** Segment length used to approximate the sine curve, in pixels. */
    private static final float STEP_PX = 2f;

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

    private float wavePhase;
    private float breathPhase;

    private boolean running;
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
    }

    private void advance(float deltaSeconds) {
        wavePhase = wrap(wavePhase + (float) (2 * Math.PI) * (deltaSeconds / CYCLE_SECONDS));
        breathPhase = wrap(breathPhase + (float) (2 * Math.PI) * (deltaSeconds / BREATH_SECONDS));
    }

    private static float wrap(float phase) {
        return phase > 2 * Math.PI ? phase - (float) (2 * Math.PI) : phase;
    }

    /** Begins the frame loop. Respects the system setting for animations. */
    public void start(View host) {
        this.host = host;
        if (running || !ValueAnimator.areAnimatorsEnabled()) return;

        running = true;
        lastFrameMs = SystemClock.uptimeMillis();
        lastProgressMs = lastFrameMs;
        host.postOnAnimation(frame);
    }

    public void stop() {
        running = false;
        if (host != null) host.removeCallbacks(frame);
    }

    /** Call whenever the position moved, so the wave keeps travelling. */
    public void markProgress() {
        lastProgressMs = SystemClock.uptimeMillis();
        if (!running && host != null && host.isAttachedToWindow() && host.isShown()) {
            start(host);
        }
    }

    /**
     * Draws track, buffered and played as one continuous wave, plus the stop indicator
     * sitting on the line at the far end.
     */
    public void draw(Canvas canvas,
                     float left, float right, float centerY, float strokeWidth,
                     float playedFraction, float bufferedFraction,
                     int trackColor, int bufferedColor, int activeColor,
                     float stopRadius, float stopGap) {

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

        for (float x = startX + STEP_PX; x < endX; x += STEP_PX) {
            path.lineTo(x, centerY + offsetAt(x, originX, amplitude));
        }

        path.lineTo(endX, centerY + offsetAt(endX, originX, amplitude));
    }
}
