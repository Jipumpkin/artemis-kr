package com.limelight.preferences;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Card style for the settings list: each category becomes a rounded card with its header above
 * it, and the list keeps a readable width on wide screens.
 */
public class SettingsStyler {
    private static final int MAX_CONTENT_WIDTH_DP = 900;

    public static void apply(PreferenceFragmentCompat fragment) {
        RecyclerView list = fragment.getListView();
        if (list == null) {
            return;
        }
        Context context = list.getContext();
        fragment.setDivider(new ColorDrawable(Color.TRANSPARENT));
        fragment.setDividerHeight(0);

        CardDecoration decoration = new CardDecoration(context);
        list.addItemDecoration(decoration);
        // Draws the cards last, after every row is in place, to read the frame for the debug record
        list.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void onDrawOver(@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                decoration.recordFrame(parent);
            }
        });
        // Updating the header arrow or the show more / less text must not cross-fade two copies
        if (list.getItemAnimator() instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) list.getItemAnimator()).setSupportsChangeAnimations(false);
        }
        list.setClipToPadding(false);

        final int minSide = dp(context, 12);
        final int maxWidth = dp(context, MAX_CONTENT_WIDTH_DP);
        final int bottom = dp(context, 24);
        list.addOnLayoutChangeListener((v, left, top, right, bottomPos, oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int side = Math.max(minSide, (width - maxWidth) / 2);
            if (v.getPaddingLeft() != side || v.getPaddingRight() != side || v.getPaddingBottom() != bottom) {
                // Changing padding during a layout pass is ignored, so apply it on the next frame
                v.post(() -> v.setPadding(side, v.getPaddingTop(), side, bottom));
            }
        });
    }

    /**
     * Accent color of the current theme (the color of checkboxes).
     */
    public static int getAccentColor(Context context) {
        // A violet close to the checkbox color, but strong enough to stand out from white text
        return androidx.core.content.ContextCompat.getColor(context, com.limelight.R.color.settingsAccent);
    }

    public static boolean isDarkTheme(Context context) {
        TypedArray a = context.obtainStyledAttributes(new int[] {android.R.attr.textColorPrimary});
        int color = a.getColor(0, Color.WHITE);
        a.recycle();
        return (Color.red(color) + Color.green(color) + Color.blue(color)) / 3 > 128;
    }

    static int dp(Context context, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    private static Preference rowPreference(View child) {
        Object tag = child.getTag(com.limelight.R.id.settings_row_preference);
        return tag instanceof Preference ? (Preference) tag : null;
    }

    private static class CardDecoration extends RecyclerView.ItemDecoration {
        private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dividerPaint = new Paint();
        private final Paint togglePaint = new Paint();
        private final float radius;
        private final int categoryGap;
        private final int dividerInset;
        private final RectF rect = new RectF();
        private final Path path = new Path();
        // Card rectangles of the frame being drawn, for the debug record
        private final StringBuilder frameCards = new StringBuilder();
        private StringBuilder record;
        private long recordStart;
        private int recordFrames;

        CardDecoration(Context context) {
            boolean dark = isDarkTheme(context);
            cardPaint.setColor(dark ? Color.argb(20, 255, 255, 255) : Color.argb(12, 0, 0, 0));
            dividerPaint.setColor(dark ? Color.argb(22, 255, 255, 255) : Color.argb(20, 0, 0, 0));
            // Tinted bar behind "show / hide advanced settings" at the bottom of a card
            int accent = getAccentColor(context);
            togglePaint.setColor(Color.argb(dark ? 38 : 28, Color.red(accent), Color.green(accent), Color.blue(accent)));
            dividerPaint.setStrokeWidth(Math.max(1, dp(context, 1) / 2f));
            radius = dp(context, 16);
            categoryGap = dp(context, 20);
            dividerInset = dp(context, 16);
        }

        private static final int MAX_RECORD_FRAMES = 240;

        private static boolean isRecording(RecyclerView parent) {
            return parent.isAnimating() && androidx.preference.PreferenceManager
                    .getDefaultSharedPreferences(parent.getContext())
                    .getBoolean(com.limelight.profiles.ProfilesManager.UI_DEBUG_LOG_PREF, false);
        }

        private static String label(Preference p) {
            CharSequence title = p.getTitle();
            String text = title != null && title.length() > 0 ? title.toString()
                    : (p.getKey() != null ? p.getKey() : p.getClass().getSimpleName());
            text = text.replace('\n', ' ');
            return text.length() > 10 ? text.substring(0, 10) : text;
        }

        /**
         * While the list animates and the debug switch is on, writes one line per frame: the time,
         * every row on screen (header rows start with #, toggle rows with >) with its drawn top and
         * bottom and its alpha when not 1, then each card. When the animation ends, the record is
         * copied to the clipboard and the log.
         */
        void recordFrame(RecyclerView parent) {
            if (record == null) {
                if (!isRecording(parent)) {
                    frameCards.setLength(0);
                    return;
                }
                record = new StringBuilder();
                recordStart = android.os.SystemClock.uptimeMillis();
                recordFrames = 0;
                record.append("list h").append(parent.getHeight()).append(" w").append(parent.getWidth())
                        .append(" pad").append(parent.getPaddingTop()).append('/').append(parent.getPaddingBottom())
                        .append('\n');
                RecyclerView.ItemAnimator animator = parent.getItemAnimator();
                if (animator != null) {
                    animator.isRunning(() -> parent.post(() -> {
                        // One more frame at rest, then hand over the record
                        parent.invalidate();
                        parent.post(() -> finishRecord(parent));
                    }));
                }
            }
            if (recordFrames >= MAX_RECORD_FRAMES) {
                frameCards.setLength(0);
                return;
            }
            recordFrames++;
            record.append('t').append(android.os.SystemClock.uptimeMillis() - recordStart).append(':');
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                Preference p = rowPreference(child);
                record.append(' ');
                if (p instanceof PreferenceCategory) record.append('#');
                else if (p instanceof CollapsiblePreferenceCategory.ToggleRow) record.append('>');
                record.append(p != null ? label(p) : "?").append(' ')
                        .append(Math.round(child.getTop() + child.getTranslationY())).append('-')
                        .append(Math.round(child.getBottom() + child.getTranslationY()));
                if (child.getAlpha() < 1f) {
                    record.append(" a").append(Math.round(child.getAlpha() * 100));
                }
                if (child.getHeight() == 0 || child.getVisibility() != View.VISIBLE) {
                    record.append(" hidden");
                }
                record.append(';');
            }
            record.append(" |").append(frameCards).append('\n');
            frameCards.setLength(0);
        }

        private void finishRecord(RecyclerView parent) {
            if (record == null) {
                return;
            }
            String text = record.toString();
            int frames = recordFrames;
            record = null;
            for (String line : text.split("\n")) {
                android.util.Log.d("UiDebug", line);
            }
            Context context = parent.getContext();
            android.content.ClipboardManager clipboard =
                    (android.content.ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("UI debug record", text));
            }
            android.widget.Toast.makeText(context,
                    context.getString(com.limelight.R.string.ui_debug_log_copied, frames),
                    android.widget.Toast.LENGTH_SHORT).show();
        }

        @SuppressLint("RestrictedApi")
        private static Preference itemAt(RecyclerView parent, int position) {
            RecyclerView.Adapter<?> adapter = parent.getAdapter();
            if (!(adapter instanceof PreferenceGroupAdapter) || position < 0 || position >= adapter.getItemCount()) {
                return null;
            }
            return ((PreferenceGroupAdapter) adapter).getItem(position);
        }

        private static boolean isCardItem(Preference p) {
            return p != null && !(p instanceof PreferenceCategory) && !(p instanceof SectionToggle);
        }

        @Override
        public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent,
                                   @NonNull RecyclerView.State state) {
            int position = parent.getChildAdapterPosition(view);
            if (position == RecyclerView.NO_POSITION) {
                return;
            }
            Preference p = itemAt(parent, position);
            if (p instanceof PreferenceCategory && position > 0) {
                outRect.top = categoryGap;
            }
        }

        @Override
        public void onDraw(@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
            float left = parent.getPaddingLeft();
            float right = parent.getWidth() - parent.getPaddingRight();

            // One card per category, spanning the rows of that category currently on screen, at
            // their animated positions. While a category expands or collapses, the card ends where
            // the next category begins, so it grows and shrinks together with the rows below
            // sliding away, instead of following rows that are only fading in or out.
            Map<PreferenceGroup, float[]> cards = new LinkedHashMap<>();
            Map<PreferenceGroup, boolean[]> edges = new HashMap<>();
            Map<PreferenceGroup, Float> lastRowBottoms = new HashMap<>();
            List<Float> nextCategoryTops = new ArrayList<>();
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                Preference p = rowPreference(child);
                if (p instanceof PreferenceCategory) {
                    // The header layout has its own top margin on top of the gap we add
                    int margin = child.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams
                            ? ((android.view.ViewGroup.MarginLayoutParams) child.getLayoutParams()).topMargin : 0;
                    nextCategoryTops.add(child.getTop() + child.getTranslationY() - margin - categoryGap);
                    continue;
                }
                if (!isCardItem(p) || p.getParent() == null) {
                    continue;
                }
                PreferenceGroup group = p.getParent();
                float top = child.getTop() + child.getTranslationY();
                float bottom = child.getBottom() + child.getTranslationY();
                float[] bounds = cards.get(group);
                if (bounds == null) {
                    cards.put(group, new float[] {top, bottom});
                }
                else {
                    bounds[0] = Math.min(bounds[0], top);
                    bounds[1] = Math.max(bounds[1], bottom);
                }
                boolean[] edge = edges.get(group);
                if (edge == null) {
                    edge = new boolean[] {false, false};
                    edges.put(group, edge);
                }
                if (p == firstVisible(group)) edge[0] = true;
                if (p == lastVisible(group)) {
                    edge[1] = true;
                    lastRowBottoms.put(group, bottom);
                }
            }

            for (Map.Entry<PreferenceGroup, float[]> card : cards.entrySet()) {
                float[] bounds = card.getValue();
                boolean[] edge = edges.get(card.getKey());
                // A card whose first row is not on screen continues past the top of the list
                float top = edge[0] ? bounds[0] : Math.min(bounds[0], 0) - radius;
                Float nextCategory = null;
                for (Float y : nextCategoryTops) {
                    if (y > bounds[0] && (nextCategory == null || y < nextCategory)) {
                        nextCategory = y;
                    }
                }
                float bottom;
                if (edge[1]) {
                    // The card ends with its last row, wherever that row is moving. Headers
                    // below can be fading out at a different position, so they are not used here.
                    bottom = lastRowBottoms.get(card.getKey());
                }
                else if (nextCategory != null) {
                    bottom = nextCategory;
                }
                else {
                    // Continues past the bottom of the list
                    bottom = Math.max(bounds[1], parent.getHeight()) + radius;
                }
                rect.set(left, top, right, bottom);
                if (record != null || isRecording(parent)) {
                    frameCards.append(" [").append(label(card.getKey())).append(' ')
                            .append(Math.round(top)).append('-').append(Math.round(bottom)).append(']');
                }
                path.reset();
                path.addRoundRect(rect, radius, radius, Path.Direction.CW);
                c.drawPath(path, cardPaint);

                // The bar follows the rounded bottom corners of the card
                for (int i = 0; i < parent.getChildCount(); i++) {
                    View child = parent.getChildAt(i);
                    Preference p = rowPreference(child);
                    if (!(p instanceof CollapsiblePreferenceCategory.ToggleRow) || p.getParent() != card.getKey()) {
                        continue;
                    }
                    int alpha = togglePaint.getAlpha();
                    togglePaint.setAlpha(Math.round(alpha * child.getAlpha()));
                    c.save();
                    c.clipPath(path);
                    c.drawRect(left, child.getTop() + child.getTranslationY(), right,
                            child.getBottom() + child.getTranslationY(), togglePaint);
                    c.restore();
                    togglePaint.setAlpha(alpha);
                }
            }

            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                Preference p = rowPreference(child);
                if (!isCardItem(p) || p.getParent() == null || p == lastVisible(p.getParent())) {
                    continue;
                }
                float bottom = child.getBottom() + child.getTranslationY();
                int alpha = dividerPaint.getAlpha();
                dividerPaint.setAlpha(Math.round(alpha * child.getAlpha()));
                c.drawLine(left + dividerInset, bottom, right - dividerInset, bottom, dividerPaint);
                dividerPaint.setAlpha(alpha);
            }
        }

        private static Preference firstVisible(PreferenceGroup group) {
            for (int i = 0; i < group.getPreferenceCount(); i++) {
                if (group.getPreference(i).isVisible()) return group.getPreference(i);
            }
            return null;
        }

        private static Preference lastVisible(PreferenceGroup group) {
            Preference last = null;
            for (int i = 0; i < group.getPreferenceCount(); i++) {
                if (group.getPreference(i).isVisible()) last = group.getPreference(i);
            }
            return last;
        }
    }
}
