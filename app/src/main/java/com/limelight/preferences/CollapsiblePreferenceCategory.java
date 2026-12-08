package com.limelight.preferences;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceViewHolder;

import com.limelight.R;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Settings category that shows only its first few items and can be expanded and collapsed
 * again, by tapping the header or the row at the bottom of the category.
 * Uses app:initialExpandedChildrenCount from XML as the number of items shown when collapsed.
 */
public class CollapsiblePreferenceCategory extends PreferenceCategory {
    private static final String CHEVRON_TAG = "category_chevron";
    private static final String CHEVRON_LABEL_TAG = "category_chevron_label";
    // Expanded categories stay expanded while the app is running (also across settings reloads)
    private static final Set<String> expandedKeys = new HashSet<>();

    private final int collapsedCount;
    private final List<Preference> hiddenByCollapse = new ArrayList<>();
    // "Show N more" and "Show less" are two rows, so switching between them is part of the same
    // list update as the rows shown or hidden (changing one row's text would be a separate update
    // that interrupts the animation)
    private Preference toggle;
    private Preference collapseToggle;
    private boolean expanded;

    /**
     * A category made in code: styled like the others, never collapsed.
     */
    public CollapsiblePreferenceCategory(@NonNull Context context) {
        super(context);
        collapsedCount = -1;
        setIconSpaceReserved(false);
    }

    public CollapsiblePreferenceCategory(@NonNull Context context, AttributeSet attrs) {
        super(context, attrs);
        int count = getInitialExpandedChildrenCount();
        collapsedCount = count == Integer.MAX_VALUE ? -1 : count;
        // We collapse ourselves instead of using the one-way "Advanced" expand button
        setInitialExpandedChildrenCount(Integer.MAX_VALUE);
    }

    /**
     * Call once the visibility of the items is final (after settings are hidden for the device).
     */
    public void setupCollapsing() {
        if (collapsedCount < 0 || toggle != null || getKey() == null) {
            return;
        }
        if (countVisibleItems() <= collapsedCount) {
            return;
        }
        toggle = createToggle("collapse_toggle_" + getKey(), true);
        collapseToggle = createToggle("collapse_toggle_" + getKey() + "_less", false);
        collapseToggle.setTitle(R.string.category_collapse);
        applyState(expandedKeys.contains(getKey()));
    }

    private Preference createToggle(String key, boolean expand) {
        Preference row = new ToggleRow(getContext(), expand);
        row.setKey(key);
        row.setPersistent(false);
        row.setIconSpaceReserved(false);
        row.setOrder(Integer.MAX_VALUE);
        row.setOnPreferenceClickListener(p -> {
            setExpanded(expand);
            return true;
        });
        addPreference(row);
        return row;
    }

    public static void setupAll(PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference p = group.getPreference(i);
            if (p instanceof CollapsiblePreferenceCategory) {
                ((CollapsiblePreferenceCategory) p).setupCollapsing();
            }
        }
    }

    private boolean isCollapsible() {
        return toggle != null;
    }

    private int countVisibleItems() {
        int visible = 0;
        for (int i = 0; i < getPreferenceCount(); i++) {
            Preference p = getPreference(i);
            if (p != toggle && p != collapseToggle && p.isVisible()) {
                visible++;
            }
        }
        return visible;
    }

    private void setExpanded(boolean expand) {
        if (expand) {
            expandedKeys.add(getKey());
        }
        else {
            expandedKeys.remove(getKey());
        }
        applyState(expand);
    }

    private void applyState(boolean expand) {
        expanded = expand;
        for (Preference p : hiddenByCollapse) {
            p.setVisible(true);
        }
        hiddenByCollapse.clear();

        toggle.setVisible(!expand);
        collapseToggle.setVisible(expand);
        if (!expand) {
            int seen = 0;
            for (int i = 0; i < getPreferenceCount(); i++) {
                Preference p = getPreference(i);
                if (p == toggle || p == collapseToggle || !p.isVisible()) {
                    continue;
                }
                if (++seen > collapsedCount) {
                    p.setVisible(false);
                    hiddenByCollapse.add(p);
                }
            }
            toggle.setTitle(getContext().getString(R.string.category_expand, hiddenByCollapse.size()));
        }
        notifyChanged();
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        View itemView = holder.itemView;

        // Category title: accent color, a bit larger and bold so sections are easy to spot
        View titleView = holder.findViewById(android.R.id.title);
        if (titleView instanceof TextView) {
            TextView title = (TextView) titleView;
            title.setTextColor(SettingsStyler.getAccentColor(itemView.getContext()));
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        }
        ImageView chevron = itemView.findViewWithTag(CHEVRON_TAG);
        TextView chevronLabel = itemView.findViewWithTag(CHEVRON_LABEL_TAG);

        if (!isCollapsible()) {
            if (chevron != null) {
                chevron.setVisibility(View.GONE);
            }
            if (chevronLabel != null) {
                chevronLabel.setVisibility(View.GONE);
            }
            itemView.setOnClickListener(null);
            itemView.setClickable(false);
            return;
        }

        if (chevron == null && itemView instanceof LinearLayout) {
            Context context = itemView.getContext();
            int size = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 24,
                    context.getResources().getDisplayMetrics()));
            chevron = new ImageView(context);
            chevron.setTag(CHEVRON_TAG);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.gravity = Gravity.CENTER_VERTICAL;
            ((LinearLayout) itemView).addView(chevron, params);
        }
        if (chevronLabel == null && chevron != null && itemView instanceof LinearLayout) {
            // "Expand" / "Collapse" in front of the arrow, so the header reads as a button
            Context context = itemView.getContext();
            chevronLabel = new TextView(context);
            chevronLabel.setTag(CHEVRON_LABEL_TAG);
            chevronLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            chevronLabel.setTextColor(SettingsStyler.getAccentColor(context));
            chevronLabel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.gravity = Gravity.CENTER_VERTICAL;
            params.setMarginEnd(Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 2,
                    context.getResources().getDisplayMetrics())));
            LinearLayout row = (LinearLayout) itemView;
            row.addView(chevronLabel, row.indexOfChild(chevron), params);
        }
        if (chevronLabel != null) {
            chevronLabel.setVisibility(View.VISIBLE);
            chevronLabel.setText(expanded ? R.string.category_header_collapse : R.string.category_header_expand);
        }
        if (chevron != null) {
            chevron.setVisibility(View.VISIBLE);
            chevron.setImageResource(expanded ? R.drawable.ic_category_collapse : R.drawable.ic_category_expand);
            chevron.setContentDescription(getContext().getString(expanded ? R.string.category_collapse : R.string.category_expand_short));
        }

        // Categories are drawn disabled; enable the row itself so the header can be tapped
        itemView.setEnabled(true);
        itemView.setClickable(true);
        TypedValue background = new TypedValue();
        if (itemView.getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, background, true)) {
            itemView.setBackgroundResource(background.resourceId);
        }
        itemView.setOnClickListener(v -> setExpanded(!expanded));
    }

    /**
     * The show / hide row at the bottom of a category: a full width bar with an icon, the text
     * and an arrow, so it reads as a button and not as another setting. The card background
     * draws the tinted bar behind it.
     */
    public static class ToggleRow extends Preference {
        private boolean expands;

        public ToggleRow(Context context, boolean expands) {
            super(context);
            this.expands = expands;
            setLayoutResource(R.layout.preference_collapse_toggle);
        }

        private CharSequence label;
        private View boundView;

        /**
         * Switches the text and arrow between "show more" and "show less" on the same row, for a
         * toggle whose card must keep its size (the rows it shows are outside the card). The row
         * is updated directly instead of being bound again: while the list animates, a row being
         * rebound is briefly missing, and its card would be drawn down to the bottom of the screen.
         */
        public void setState(boolean expands, CharSequence label) {
            this.expands = expands;
            this.label = label;
            if (boundView != null && boundView.getTag(R.id.settings_row_preference) == this) {
                applyTo(boundView);
            }
        }

        private void applyTo(View itemView) {
            View chevron = itemView.findViewById(R.id.collapse_toggle_chevron);
            if (chevron instanceof ImageView) {
                ((ImageView) chevron).setImageResource(expands ? R.drawable.ic_category_expand : R.drawable.ic_category_collapse);
            }
            View title = itemView.findViewById(android.R.id.title);
            if (label != null && title instanceof TextView) {
                ((TextView) title).setText(label);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
            super.onBindViewHolder(holder);
            boundView = holder.itemView;
            applyTo(holder.itemView);
        }
    }
}
