package com.cappielloantonio.tempo.ui.custom;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.ui.DefaultTimeBar;

import com.google.android.material.color.MaterialColors;

/**
 * A Material 3 Expressive wavy progress indicator that still behaves as a media scrubber.
 *
 * <p>Media3 binds {@code R.id.exo_progress} with a hard cast to {@link androidx.media3.ui.TimeBar},
 * so a plain LinearProgressIndicator cannot go there. Extending {@link DefaultTimeBar} keeps that
 * contract intact (scrubbing, accessibility, listeners) while {@link WavyProgressRenderer} draws
 * the Expressive treatment.
 */
public class MaterialTimeBar extends DefaultTimeBar {

    private static final float TRACK_HEIGHT_DP = 4f;
    private static final float THUMB_RADIUS_DP = 6f;
    private static final float STOP_DOT_RADIUS_DP = 2f;
    private static final float STOP_GAP_DP = 4f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final WavyProgressRenderer renderer;

    private long positionMs = 0;
    private long durationMs = 0;
    private long bufferedPositionMs = 0;

    public MaterialTimeBar(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        renderer = new WavyProgressRenderer(context);
        init();
    }

    public MaterialTimeBar(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        renderer = new WavyProgressRenderer(context);
        init();
    }

    public MaterialTimeBar(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, @Nullable AttributeSet timebarAttrs) {
        super(context, attrs, defStyleAttr, timebarAttrs);
        renderer = new WavyProgressRenderer(context);
        init();
    }

    public MaterialTimeBar(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, @Nullable AttributeSet timebarAttrs, int defStyleRes) {
        super(context, attrs, defStyleAttr, timebarAttrs, defStyleRes);
        renderer = new WavyProgressRenderer(context);
        init();
    }

    private void init() {
        setWillNotDraw(false);
        setClickable(true);
        setFocusable(true);
    }

    @Override
    public void setPosition(long position) {
        super.setPosition(position);
        this.positionMs = position;
        renderer.markProgress();
        invalidate();
    }

    @Override
    public void setDuration(long duration) {
        super.setDuration(duration);
        this.durationMs = duration;
        invalidate();
    }

    @Override
    public void setBufferedPosition(long bufferedPosition) {
        super.setBufferedPosition(bufferedPosition);
        this.bufferedPositionMs = bufferedPosition;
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
    protected void onVisibilityChanged(@NonNull android.view.View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        updateAnimationState();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        updateAnimationState();
    }

    /** The wave only travels while this view can actually be seen. */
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
    public void onDraw(Canvas canvas) {
        int width = getWidth();
        if (width <= 0) return;

        float left = getPaddingLeft();
        float right = width - getPaddingRight();
        if (right <= left) return;

        float centerY = getHeight() / 2f;

        int trackColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHighest);
        int activeColor = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary);
        int bufferedColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant);

        float playedFraction = durationMs > 0 ? (float) positionMs / durationMs : 0f;
        float bufferedFraction = durationMs > 0 ? (float) bufferedPositionMs / durationMs : 0f;

        renderer.draw(canvas, left, right, centerY, dp(TRACK_HEIGHT_DP),
                playedFraction, bufferedFraction,
                trackColor, bufferedColor, activeColor,
                dp(STOP_DOT_RADIUS_DP), dp(STOP_GAP_DP));

        // Thumb only while interacting, the way a progress indicator behaves.
        if (isPressed() || isFocused()) {
            float available = right - left;
            float activeLimit = right - dp(STOP_DOT_RADIUS_DP) * 2f - dp(STOP_GAP_DP);
            float playedEnd = Math.min(left + available * Math.min(1f, Math.max(0f, playedFraction)), activeLimit);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(activeColor);
            canvas.drawCircle(playedEnd, centerY, dp(THUMB_RADIUS_DP), paint);
        }
    }
}
