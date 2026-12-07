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
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.RecyclerView;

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

        list.addItemDecoration(new CardDecoration(context));
        list.setItemAnimator(new SettingsItemAnimator(list));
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

    /**
     * Expanding a category pushes the rows below it off the bottom of the screen. RecyclerView
     * does not know where those rows go and fades them out in place, so the new rows fade in on
     * top of them. Here they slide down out of the screen instead (and slide up from the bottom
     * when a category collapses), and only the rows really shown or hidden fade.
     */
    private static class SettingsItemAnimator extends DefaultItemAnimator {
        private final RecyclerView list;
        private final List<RecyclerView.ViewHolder> slideOut = new ArrayList<>();
        private final List<ItemHolderInfo> slideOutFrom = new ArrayList<>();
        private final List<RecyclerView.ViewHolder> slideIn = new ArrayList<>();
        private final List<ItemHolderInfo> slideInTo = new ArrayList<>();
        // New rows fade in only after the rows below made room for them
        private final List<RecyclerView.ViewHolder> pendingAdds = new ArrayList<>();
        private final List<RecyclerView.ViewHolder> runningAdds = new ArrayList<>();
        private boolean movedThisPass;

        SettingsItemAnimator(RecyclerView list) {
            this.list = list;
            // Updating the header arrow or the show more / less text must not cross-fade two copies
            setSupportsChangeAnimations(false);
        }

        @Override
        public boolean animateDisappearance(@NonNull RecyclerView.ViewHolder holder, @NonNull ItemHolderInfo pre,
                                            ItemHolderInfo post) {
            Preference p = rowPreference(holder.itemView);
            if (post == null && p != null && p.isVisible()) {
                // Still shown in the list, only moved below the screen
                slideOut.add(holder);
                slideOutFrom.add(pre);
                return true;
            }
            return super.animateDisappearance(holder, pre, post);
        }

        @Override
        public boolean animateAppearance(@NonNull RecyclerView.ViewHolder holder, ItemHolderInfo pre,
                                         @NonNull ItemHolderInfo post) {
            if (pre == null && !CollapsiblePreferenceCategory.isToggledItem(rowPreference(holder.itemView))) {
                // Was in the list already, only below the screen
                slideIn.add(holder);
                slideInTo.add(post);
                return true;
            }
            return super.animateAppearance(holder, pre, post);
        }

        private void queueSlides() {
            if (slideOut.isEmpty() && slideIn.isEmpty()) {
                return;
            }
            // Take the lists first: animateMove can call endAnimation, which comes back here
            List<RecyclerView.ViewHolder> slideOut = new ArrayList<>(this.slideOut);
            List<ItemHolderInfo> slideOutFrom = new ArrayList<>(this.slideOutFrom);
            List<RecyclerView.ViewHolder> slideIn = new ArrayList<>(this.slideIn);
            List<ItemHolderInfo> slideInTo = new ArrayList<>(this.slideInTo);
            this.slideOut.clear();
            this.slideOutFrom.clear();
            this.slideIn.clear();
            this.slideInTo.clear();

            int height = list.getHeight() + list.getPaddingBottom();
            if (!slideOut.isEmpty()) {
                int minTop = Integer.MAX_VALUE;
                for (ItemHolderInfo info : slideOutFrom) minTop = Math.min(minTop, info.top);
                // The same distance for all rows keeps them together while they leave
                int offset = Math.max(1, height - minTop);
                for (int i = 0; i < slideOut.size(); i++) {
                    RecyclerView.ViewHolder holder = slideOut.get(i);
                    ItemHolderInfo from = slideOutFrom.get(i);
                    View v = holder.itemView;
                    v.layout(from.left, from.top + offset, from.left + v.getWidth(), from.top + offset + v.getHeight());
                    animateMove(holder, from.left, from.top, from.left, from.top + offset);
                }
            }
            if (!slideIn.isEmpty()) {
                int minTop = Integer.MAX_VALUE;
                for (ItemHolderInfo info : slideInTo) minTop = Math.min(minTop, info.top);
                int offset = Math.max(1, height - minTop);
                for (int i = 0; i < slideIn.size(); i++) {
                    ItemHolderInfo to = slideInTo.get(i);
                    animateMove(slideIn.get(i), to.left, to.top + offset, to.left, to.top);
                }
            }
        }

        @Override
        public boolean animateMove(RecyclerView.ViewHolder holder, int fromX, int fromY, int toX, int toY) {
            boolean moves = super.animateMove(holder, fromX, fromY, toX, toY);
            movedThisPass |= moves;
            return moves;
        }

        @Override
        public boolean animateAdd(RecyclerView.ViewHolder holder) {
            endAnimation(holder);
            holder.itemView.setAlpha(0);
            pendingAdds.add(holder);
            return true;
        }

        @Override
        public void runPendingAnimations() {
            queueSlides();
            boolean waitForMoves = movedThisPass;
            movedThisPass = false;
            super.runPendingAnimations();

            List<RecyclerView.ViewHolder> adds = new ArrayList<>(pendingAdds);
            pendingAdds.clear();
            for (RecyclerView.ViewHolder holder : adds) {
                runningAdds.add(holder);
                holder.itemView.animate()
                        .alpha(1)
                        .setDuration(getAddDuration())
                        .setStartDelay(waitForMoves ? getMoveDuration() : 0)
                        .withStartAction(() -> dispatchAddStarting(holder))
                        .withEndAction(() -> finishAdd(holder));
            }
        }

        private void finishAdd(RecyclerView.ViewHolder holder) {
            if (!runningAdds.remove(holder) && !pendingAdds.remove(holder)) {
                return;
            }
            holder.itemView.animate().setListener(null).setStartDelay(0);
            holder.itemView.setAlpha(1);
            dispatchAddFinished(holder);
            if (!isRunning()) {
                dispatchAnimationsFinished();
            }
        }

        @Override
        public void endAnimation(@NonNull RecyclerView.ViewHolder item) {
            queueSlides();
            if (runningAdds.contains(item) || pendingAdds.contains(item)) {
                item.itemView.animate().cancel();
                finishAdd(item);
            }
            super.endAnimation(item);
        }

        @Override
        public void endAnimations() {
            queueSlides();
            for (RecyclerView.ViewHolder holder : new ArrayList<>(pendingAdds)) {
                finishAdd(holder);
            }
            for (RecyclerView.ViewHolder holder : new ArrayList<>(runningAdds)) {
                holder.itemView.animate().cancel();
                finishAdd(holder);
            }
            super.endAnimations();
        }

        @Override
        public boolean isRunning() {
            return !slideOut.isEmpty() || !slideIn.isEmpty() || !pendingAdds.isEmpty() || !runningAdds.isEmpty()
                    || super.isRunning();
        }
    }

    private static Preference rowPreference(View child) {
        Object tag = child.getTag(com.limelight.R.id.settings_row_preference);
        return tag instanceof Preference ? (Preference) tag : null;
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

            // One card per category, spanning the rows of that category currently on screen.
            // Using the rows' animated positions (not adapter positions) keeps the card in step
            // with rows sliding and fading while a category expands or collapses.
            // Rows fading in or out (alpha < 1) do not size the card: when a category expands, the
            // new rows are already laid out at their final place but still invisible, and the card
            // must grow together with the rows below sliding down instead of covering them at once.
            Map<PreferenceGroup, float[]> cards = new LinkedHashMap<>();
            Map<PreferenceGroup, float[]> opaqueCards = new HashMap<>();
            Map<PreferenceGroup, boolean[]> edges = new HashMap<>();
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                Preference p = rowPreference(child);
                if (!isCardItem(p) || p.getParent() == null) {
                    continue;
                }
                PreferenceGroup group = p.getParent();
                float top = child.getTop() + child.getTranslationY();
                float bottom = child.getBottom() + child.getTranslationY();
                union(cards, group, top, bottom);
                if (child.getAlpha() >= 0.99f) {
                    union(opaqueCards, group, top, bottom);
                }
                boolean[] edge = edges.get(group);
                if (edge == null) {
                    edge = new boolean[] {false, false};
                    edges.put(group, edge);
                }
                if (p == firstVisible(group)) edge[0] = true;
                if (p == lastVisible(group)) edge[1] = true;
            }

            for (Map.Entry<PreferenceGroup, float[]> card : cards.entrySet()) {
                float[] opaque = opaqueCards.get(card.getKey());
                float[] bounds = opaque != null ? opaque : card.getValue();
                boolean[] edge = edges.get(card.getKey());
                // A card continuing off screen keeps square edges there
                float top = edge[0] ? bounds[0] : bounds[0] - radius;
                float bottom = edge[1] ? bounds[1] : bounds[1] + radius;
                rect.set(left, top, right, bottom);
                path.reset();
                path.addRoundRect(rect, radius, radius, Path.Direction.CW);
                c.drawPath(path, cardPaint);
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

        private static void union(Map<PreferenceGroup, float[]> cards, PreferenceGroup group, float top, float bottom) {
            float[] bounds = cards.get(group);
            if (bounds == null) {
                cards.put(group, new float[] {top, bottom});
            }
            else {
                bounds[0] = Math.min(bounds[0], top);
                bounds[1] = Math.max(bounds[1], bottom);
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
