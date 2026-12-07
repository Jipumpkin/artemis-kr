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
import androidx.preference.PreferenceGroupAdapter;
import androidx.recyclerview.widget.RecyclerView;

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

        list.addItemDecoration(new CardDecoration(context));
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

    static boolean isDarkTheme(Context context) {
        TypedArray a = context.obtainStyledAttributes(new int[] {android.R.attr.textColorPrimary});
        int color = a.getColor(0, Color.WHITE);
        a.recycle();
        return (Color.red(color) + Color.green(color) + Color.blue(color)) / 3 > 128;
    }

    static int dp(Context context, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    private static class CardDecoration extends RecyclerView.ItemDecoration {
        private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dividerPaint = new Paint();
        private final float radius;
        private final int categoryGap;
        private final int dividerInset;
        private final RectF rect = new RectF();
        private final Path path = new Path();

        CardDecoration(Context context) {
            boolean dark = isDarkTheme(context);
            cardPaint.setColor(dark ? Color.argb(20, 255, 255, 255) : Color.argb(12, 0, 0, 0));
            dividerPaint.setColor(dark ? Color.argb(22, 255, 255, 255) : Color.argb(20, 0, 0, 0));
            dividerPaint.setStrokeWidth(Math.max(1, dp(context, 1) / 2f));
            radius = dp(context, 16);
            categoryGap = dp(context, 20);
            dividerInset = dp(context, 16);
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
            return p != null && !(p instanceof PreferenceCategory);
        }

        private static boolean sameCard(Preference a, Preference b) {
            return isCardItem(a) && isCardItem(b) && a.getParent() == b.getParent();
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
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                int position = parent.getChildAdapterPosition(child);
                if (position == RecyclerView.NO_POSITION) {
                    continue;
                }
                Preference p = itemAt(parent, position);
                if (!isCardItem(p)) {
                    continue;
                }
                boolean first = !sameCard(itemAt(parent, position - 1), p);
                boolean last = !sameCard(p, itemAt(parent, position + 1));

                float top = child.getTop() + child.getTranslationY();
                float bottom = child.getBottom() + child.getTranslationY();
                rect.set(left, top, right, bottom);
                float t = first ? radius : 0;
                float b = last ? radius : 0;
                path.reset();
                path.addRoundRect(rect, new float[] {t, t, t, t, b, b, b, b}, Path.Direction.CW);
                c.drawPath(path, cardPaint);

                if (!last) {
                    c.drawLine(left + dividerInset, bottom, right - dividerInset, bottom, dividerPaint);
                }
            }
        }
    }
}
