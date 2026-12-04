package com.cappielloantonio.tempo.ui.custom;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.color.MaterialColors;

/**
 * The mini player's progress bar.
 *
 * <p>Display only: it shows how far the track has played and never takes touches, since
 * scrubbing belongs on the full player. Draws through {@link WavyProgressRenderer}, so it
 * runs at the same speed and rides the same wave shape as the full player's scrubber.
 */
public class WavyProgressBar extends View {

    private static final float TRACK_HEIGHT_DP = 4f;
    private static final float STOP_DOT_RADIUS_DP = 2f;
    private static final float STOP_GAP_DP = 4f;

    private final WavyProgressRenderer renderer;

    private int max = 100;
    private int progress = 0;
    private int secondaryProgress = 0;

    public WavyProgressBar(@NonNull Context context) {
        super(context);
        renderer = new WavyProgressRenderer(context);
    }

    public WavyProgressBar(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        renderer = new WavyProgressRenderer(context);
    }

    public WavyProgressBar(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        renderer = new WavyProgressRenderer(context);
    }

    public void setMax(int max) {
        this.max = Math.max(1, max);
        invalidate();
    }

    public int getMax() {
        return max;
    }

    /** Mirrors the SeekBar call the player code already makes. */
    public void setProgressCompat(int progress, boolean animate) {
        this.progress = progress;
        renderer.markProgress();
        invalidate();
    }

    public void setSecondaryProgress(int secondaryProgress) {
        this.secondaryProgress = secondaryProgress;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateAnimationState();
    }

    @Override
    protected void onDetachedFromWindow() {
        renderer.stop();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(@NonNull View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        updateAnimationState();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        updateAnimationState();
    }

    private void updateAnimationState() {
        if (isAttachedToWindow() && getWindowVisibility() == VISIBLE && isShown()) {
            renderer.start(this);
        } else {
            renderer.stop();
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        if (width <= 0) return;

        float left = getPaddingLeft();
        float right = width - getPaddingRight();
        if (right <= left) return;

        float centerY = getHeight() / 2f;

        int trackColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHighest);
        int activeColor = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary);
        int bufferedColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant);

        renderer.draw(canvas, left, right, centerY, dp(TRACK_HEIGHT_DP),
                (float) progress / max, (float) secondaryProgress / max,
                trackColor, bufferedColor, activeColor,
                dp(STOP_DOT_RADIUS_DP), dp(STOP_GAP_DP));
    }
}
