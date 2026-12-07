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
    // Expanded categories stay expanded while the app is running (also across settings reloads)
    private static final Set<String> expandedKeys = new HashSet<>();

    private final int collapsedCount;
    private final List<Preference> hiddenByCollapse = new ArrayList<>();
    private Preference toggle;
    private boolean expanded;
    // The category expanded or collapsed last, so the list animation can tell its rows apart
    private static java.lang.ref.WeakReference<CollapsiblePreferenceCategory> lastToggled;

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
        toggle = new Preference(getContext());
        toggle.setKey("collapse_toggle_" + getKey());
        toggle.setPersistent(false);
        toggle.setIconSpaceReserved(false);
        toggle.setOrder(Integer.MAX_VALUE);
        toggle.setOnPreferenceClickListener(p -> {
            setExpanded(!expanded);
            return true;
        });
        addPreference(toggle);
        applyState(expandedKeys.contains(getKey()));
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
            if (p != toggle && p.isVisible()) {
                visible++;
            }
        }
        return visible;
    }

    /**
     * Whether the row is one of the items just shown or hidden by expanding or collapsing.
     */
    static boolean isToggledItem(Preference p) {
        CollapsiblePreferenceCategory category = lastToggled != null ? lastToggled.get() : null;
        return category != null && p != null && p.getParent() == category && p != category.toggle;
    }

    private void setExpanded(boolean expand) {
        lastToggled = new java.lang.ref.WeakReference<>(this);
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

        if (expand) {
            toggle.setTitle(R.string.category_collapse);
            toggle.setSummary(null);
        }
        else {
            List<CharSequence> titles = new ArrayList<>();
            int seen = 0;
            for (int i = 0; i < getPreferenceCount(); i++) {
                Preference p = getPreference(i);
                if (p == toggle || !p.isVisible()) {
                    continue;
                }
                if (++seen > collapsedCount) {
                    p.setVisible(false);
                    hiddenByCollapse.add(p);
                    if (p.getTitle() != null) {
                        titles.add(p.getTitle());
                    }
                }
            }
            toggle.setTitle(getContext().getString(R.string.category_expand, hiddenByCollapse.size()));
            StringBuilder summary = new StringBuilder();
            for (int i = 0; i < titles.size() && i < 4; i++) {
                if (i > 0) summary.append(", ");
                summary.append(titles.get(i));
            }
            if (titles.size() > 4) summary.append(", …");
            toggle.setSummary(summary.toString());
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

        if (!isCollapsible()) {
            if (chevron != null) {
                chevron.setVisibility(View.GONE);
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
}
