package com.cappielloantonio.tempo.ui.custom;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.ui.DefaultTimeBar;
import androidx.media3.ui.TimeBar;

import com.google.android.material.color.MaterialColors;

/**
 * A Material 3 Expressive wavy progress indicator that still behaves as a media scrubber.
 *
 * <p>Media3 binds {@code R.id.exo_progress} with a hard cast to {@link androidx.media3.ui.TimeBar},
 * so a plain LinearProgressIndicator cannot go there. Extending {@link DefaultTimeBar} keeps that
 * contract intact (scrubbing, accessibility, listeners) while {@link WavyProgressRenderer} draws
 * the Expressive treatment.
 *
 * <p>The same class drives the mini player's bar, so a drag reads the same on both surfaces and
 * there is one implementation of the gesture to keep right.
 *
 * <p>The bar also tracks the finger during a drag. Media3 only commits the seek when the finger
 * lifts, so the playhead has to follow the touch itself, otherwise it would sit at the playback
 * position for the whole gesture and jump at the end.
 *
 * <p>That tracking only reads as a drag when the finger and the handle share one coordinate
 * space. {@link DefaultTimeBar} insets the bar it maps touches on by half a scrubber diameter,
 * room for the handle it would draw itself; this view draws the handle from its padding box
 * instead. The layout therefore zeroes the scrubber metrics, which leaves both with the same
 * rect.
 */
@UnstableApi
public class MaterialTimeBar extends DefaultTimeBar implements TimeBar.OnScrubListener {

    private static final float TRACK_HEIGHT_DP = 4f;
    private static final float PLAYHEAD_RADIUS_DP = 4f;
    private static final float THUMB_RADIUS_DP = 6f;
    private static final float STOP_DOT_RADIUS_DP = 2f;
    private static final float STOP_GAP_DP = 4f;

    /**
     * How close the player has to land to the released position to count as the seek having
     * arrived. Below this the playhead follows the player again.
     */
    private static final long SEEK_SETTLE_TOLERANCE_MS = 1_500;

    /** Upper bound on holding the released position, for seeks that never land (live streams). */
    private static final long SEEK_SETTLE_TIMEOUT_MS = 1_000;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final WavyProgressRenderer renderer;

    private long positionMs = 0;
    private long durationMs = 0;
    private long bufferedPositionMs = 0;

    private boolean scrubbing;
    private long scrubPositionMs = 0;
    private long heldPositionMs = -1;
    private long heldUntilMs = 0;

    /**
     * Theme colours, resolved once per theme instead of per frame.
     *
     * <p>{@link MaterialColors#getColor} resolves a theme attribute, so calling it from
     * {@code onDraw} means three resource lookups per frame, on the same thread that has to
     * answer the finger. The bar is motion, which makes that cost visible as a handle that
     * trails the touch.
     */
    private int trackColor;
    private int activeColor;
    private int bufferedColor;
    private boolean colorsResolved;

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
        addListener(this);
    }

    @Override
    public void setPosition(long position) {
        super.setPosition(position);
        this.positionMs = position;

        // The released position is held until the seek shows up in the player, so the playhead
        // does not snap back to the old time for the frames before the seek is applied.
        if (heldPositionMs >= 0
                && (Math.abs(position - heldPositionMs) <= SEEK_SETTLE_TOLERANCE_MS
                || SystemClock.uptimeMillis() > heldUntilMs)) {
            heldPositionMs = -1;
        }

        renderer.markProgress();
        invalidate();
    }

    @Override
    public void onScrubStart(@NonNull TimeBar timeBar, long position) {
        scrubbing = true;
        scrubPositionMs = position;
        heldPositionMs = -1;
        renderer.setScrubbing(true);
        invalidate();
    }

    @Override
    public void onScrubMove(@NonNull TimeBar timeBar, long position) {
        if (!scrubbing || position == scrubPositionMs) return;

        scrubPositionMs = position;
        renderer.markProgress();
        invalidate();
    }

    @Override
    public void onScrubStop(@NonNull TimeBar timeBar, long position, boolean canceled) {
        scrubbing = false;
        heldPositionMs = position;
        heldUntilMs = SystemClock.uptimeMillis() + SEEK_SETTLE_TIMEOUT_MS;
        renderer.setScrubbing(false);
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
        resolveColors();
        updateAnimationState();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // A theme change lands here before the next frame, so let the next draw re-read it.
        colorsResolved = false;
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

    /** Reads the bar's palette from the theme once, rather than on every frame. */
    private void resolveColors() {
        if (colorsResolved) return;

        trackColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHighest);
        activeColor = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary);
        bufferedColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant);
        colorsResolved = true;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    /** The finger while dragging, the release point until the seek lands, the player otherwise. */
    private long shownPositionMs() {
        if (scrubbing) return scrubPositionMs;

        if (heldPositionMs >= 0) {
            if (SystemClock.uptimeMillis() <= heldUntilMs) return heldPositionMs;
            heldPositionMs = -1;
        }

        return positionMs;
    }

    @Override
    public void onDraw(Canvas canvas) {
        int width = getWidth();
        if (width <= 0) return;

        float left = getPaddingLeft();
        float right = width - getPaddingRight();
        if (right <= left) return;

        float centerY = getHeight() / 2f;

        resolveColors();

        float playedFraction = durationMs > 0 ? (float) shownPositionMs() / durationMs : 0f;
        float bufferedFraction = durationMs > 0 ? (float) bufferedPositionMs / durationMs : 0f;

        renderer.draw(canvas, left, right, centerY, dp(TRACK_HEIGHT_DP),
                playedFraction, bufferedFraction,
                trackColor, bufferedColor, activeColor,
                dp(STOP_DOT_RADIUS_DP), dp(STOP_GAP_DP), dp(PLAYHEAD_RADIUS_DP));

        // The handle grows while dragging, the way a slider does. This cannot key off
        // isPressed(): DefaultTimeBar overrides onTouchEvent without calling through to
        // View.onTouchEvent, which is where pressed is normally set, so a scrub never marks
        // the view pressed. The scrub listener is the state that follows the gesture.
        if (scrubbing || isFocused()) {
            float available = right - left;
            float activeLimit = right - dp(STOP_DOT_RADIUS_DP) * 2f - dp(STOP_GAP_DP);
            float playedEnd = Math.min(left + available * Math.min(1f, Math.max(0f, playedFraction)), activeLimit);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(activeColor);
            canvas.drawCircle(playedEnd, centerY, dp(THUMB_RADIUS_DP), paint);
        }
    }
}
