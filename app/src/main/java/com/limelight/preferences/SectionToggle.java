package com.limelight.preferences;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.limelight.R;

/**
 * Show / hide button for sections listed below it, outside any card: a divider with the text
 * and an arrow in the middle, and a note under it. The card background skips this row.
 */
public class SectionToggle extends Preference {
    private boolean expanded;
    private CharSequence label;
    private View boundView;
    private CharSequence heading;

    /**
     * Name of the sections the button shows, above the note.
     */
    public void setHeading(CharSequence heading) {
        this.heading = heading;
        notifyChanged();
    }

    public SectionToggle(Context context) {
        super(context);
        setLayoutResource(R.layout.preference_section_toggle);
        setPersistent(false);
        setIconSpaceReserved(false);
    }

    /**
     * Updates the text and arrow on the row already on screen instead of binding it again, so
     * the row stays in place while the sections below animate in or out.
     */
    public void setState(boolean expanded, CharSequence label) {
        this.expanded = expanded;
        this.label = label;
        if (boundView != null && boundView.getTag(R.id.settings_row_preference) == this) {
            applyTo(boundView);
        }
    }

    private void applyTo(View itemView) {
        View chevron = itemView.findViewById(R.id.collapse_toggle_chevron);
        if (chevron instanceof ImageView) {
            ((ImageView) chevron).setImageResource(expanded ? R.drawable.ic_category_collapse : R.drawable.ic_category_expand);
        }
        View title = itemView.findViewById(android.R.id.title);
        if (label != null && title instanceof TextView) {
            ((TextView) title).setText(label);
            // The row has no preference title, so the bind hides this view
            title.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        boundView = holder.itemView;
        // Tapping shows or hides the sections, without a highlight on the row
        holder.itemView.setBackground(null);
        View headingView = holder.findViewById(R.id.section_toggle_heading);
        if (headingView instanceof TextView) {
            ((TextView) headingView).setText(heading);
            headingView.setVisibility(heading != null ? View.VISIBLE : View.GONE);
        }
        applyTo(holder.itemView);
    }
}
