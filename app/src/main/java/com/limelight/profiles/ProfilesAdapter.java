package com.limelight.profiles;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.text.format.DateUtils;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.limelight.EditProfileActivity;
import com.limelight.R;
import com.limelight.preferences.SettingsStyler;
import com.limelight.utils.NetworkPresetPicker;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Profile list grouped by network: LAN, WAN, mobile data and "not assigned".
 * In a network group the selected profile is the default preset of that network; in the
 * "not assigned" group it is the forced profile, used on every network.
 */
public class ProfilesAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    public static final int UNASSIGNED = -1;
    private static final int[] SECTIONS = {0, 1, 2, UNASSIGNED};

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_PROFILE = 1;
    private static final int TYPE_EMPTY = 2;
    private static final int TYPE_INTRO = 3;

    private static class Item {
        final int type;
        final int section;
        final SettingsProfile profile;
        // First / last row of the card of its group
        boolean first;
        boolean last;

        Item(int type, int section, SettingsProfile profile) {
            this.type = type;
            this.section = section;
            this.profile = profile;
        }
    }

    private final Context context;
    private final ProfilesManager profilesManager;
    private final List<Item> items = new ArrayList<>();
    private Consumer<RecyclerView.ViewHolder> dragStarter;
    private CharSequence status;
    private int statusColor;

    public ProfilesAdapter(Context context) {
        this.context = context;
        this.profilesManager = ProfilesManager.getInstance();
        rebuild();
    }

    /**
     * Called when the drag handle of a row is touched.
     */
    public void setDragStarter(Consumer<RecyclerView.ViewHolder> dragStarter) {
        this.dragStarter = dragStarter;
    }

    /**
     * Line under the description saying what applies right now (or null).
     */
    public void setStatus(CharSequence status, int color) {
        this.status = status;
        this.statusColor = color;
    }

    public void rebuild() {
        items.clear();
        items.add(new Item(TYPE_INTRO, UNASSIGNED, null));
        List<SettingsProfile> all = profilesManager.getProfiles();
        for (int section : SECTIONS) {
            items.add(new Item(TYPE_HEADER, section, null));
            int firstCard = items.size();
            int count = 0;
            for (SettingsProfile p : all) {
                boolean inSection = section == UNASSIGNED ? p.getNetworkMask() == 0 : p.isForNetwork(section);
                if (inSection) {
                    items.add(new Item(TYPE_PROFILE, section, p));
                    count++;
                }
            }
            if (count == 0) {
                items.add(new Item(TYPE_EMPTY, section, null));
            }
            items.get(firstCard).first = true;
            items.get(items.size() - 1).last = true;
        }
        notifyDataSetChanged();
    }

    public boolean isProfile(int position) {
        return position >= 0 && position < items.size() && items.get(position).type == TYPE_PROFILE;
    }

    /**
     * Profiles can be moved within their group only.
     */
    public boolean canMove(int from, int to) {
        return isProfile(from) && isProfile(to) && items.get(from).section == items.get(to).section;
    }

    public void moveItem(int from, int to) {
        List<SettingsProfile> all = profilesManager.getProfiles();
        profilesManager.move(all.indexOf(items.get(from).profile), all.indexOf(items.get(to).profile));
        // The card edges stay with the positions, not with the moved rows
        Item a = items.get(from), b = items.get(to);
        boolean aFirst = a.first, aLast = a.last;
        a.first = b.first; a.last = b.last;
        b.first = aFirst; b.last = aLast;
        items.add(to, items.remove(from));
        notifyItemMoved(from, to);
        notifyItemChanged(from);
        notifyItemChanged(to);
    }

    private boolean presetsUsed() {
        return androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
                .getBoolean(com.limelight.preferences.PreferenceConfiguration.NETWORK_PRESETS_PREF_STRING, false);
    }

    private String sectionName(int section) {
        return section == UNASSIGNED ? context.getString(R.string.profiles_section_unassigned)
                : NetworkPresetPicker.getNetworkName(context, section);
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).type;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    private int groupColor(int section) {
        int res;
        switch (section) {
            case 0: res = R.color.profileGroupLocal; break;
            case 1: res = R.color.profileGroupRemote; break;
            case 2: res = R.color.profileGroupMetered; break;
            default: res = R.color.profileGroupOverride; break;
        }
        return androidx.core.content.ContextCompat.getColor(context, res);
    }

    private static int groupIcon(int section) {
        switch (section) {
            case 0: return R.drawable.ic_net_local;
            case 1: return R.drawable.ic_net_remote;
            case 2: return R.drawable.ic_net_metered;
            default: return R.drawable.ic_net_override;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_PROFILE) {
            View view = LayoutInflater.from(context).inflate(R.layout.row_profile, parent, false);
            RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            view.setLayoutParams(params);
            return new ProfileViewHolder(view);
        }
        if (viewType == TYPE_INTRO) {
            LinearLayout intro = new LinearLayout(context);
            intro.setOrientation(LinearLayout.VERTICAL);
            intro.setPadding(dp(16), dp(16), dp(16), dp(0));
            TextView description = new TextView(context);
            description.setText(R.string.profile_manager_profiles_description);
            description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            description.setTextColor(0xB3FFFFFF);
            description.setLineSpacing(dp(2), 1f);
            TextView statusView = new TextView(context);
            statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            statusView.setTypeface(Typeface.DEFAULT_BOLD);
            statusView.setPadding(0, dp(10), 0, 0);
            intro.addView(description);
            intro.addView(statusView);
            intro.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            return new TextHolder(intro, statusView, null);
        }
        if (viewType == TYPE_HEADER) {
            // Same look as the category titles of the settings, with the icon of the group
            LinearLayout header = new LinearLayout(context);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(android.view.Gravity.CENTER_VERTICAL);
            header.setPadding(dp(16), dp(28), dp(16), dp(10));
            android.widget.ImageView icon = new android.widget.ImageView(context);
            TextView title = new TextView(context);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            title.setPadding(dp(8), 0, 0, 0);
            header.addView(icon, new LinearLayout.LayoutParams(dp(20), dp(20)));
            header.addView(title);
            header.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            return new TextHolder(header, title, icon);
        }
        TextView empty = new TextView(context);
        empty.setPadding(dp(16), dp(18), dp(16), dp(18));
        empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        empty.setTextColor(0x61FFFFFF);
        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        empty.setLayoutParams(params);
        return new TextHolder(empty, empty, null);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Item item = items.get(position);
        SettingsProfile forced = profilesManager.getForced();
        // Network groups are not used while a profile is forced
        boolean groupOff = item.section != UNASSIGNED && forced != null;
        int color = groupColor(item.section);
        // Read by the card background: group, card row, highlighted, first, last
        boolean card = item.type == TYPE_PROFILE || item.type == TYPE_EMPTY;
        boolean highlighted = item.type == TYPE_PROFILE && item.section == UNASSIGNED && forced != null
                && forced.getUuid().equals(item.profile.getUuid());
        holder.itemView.setTag(R.id.profile_row_info, card ? new int[] {item.section,
                highlighted ? color : 0, item.first ? 1 : 0, item.last ? 1 : 0} : null);

        if (item.type == TYPE_INTRO) {
            TextHolder h = (TextHolder) holder;
            h.title.setText(status);
            h.title.setTextColor(statusColor);
            h.title.setVisibility(status != null ? View.VISIBLE : View.GONE);
            return;
        }
        if (item.type == TYPE_HEADER) {
            TextHolder h = (TextHolder) holder;
            h.title.setText(sectionName(item.section));
            h.title.setTextColor(color);
            h.icon.setImageResource(groupIcon(item.section));
            h.icon.setColorFilter(color);
            h.itemView.setAlpha(groupOff ? 0.4f : 1f);
            return;
        }
        if (item.type == TYPE_EMPTY) {
            TextHolder h = (TextHolder) holder;
            h.title.setText(item.section == UNASSIGNED ? R.string.profiles_section_empty_unassigned
                    : R.string.profiles_section_empty_network);
            h.itemView.setAlpha(groupOff ? 0.4f : 1f);
            return;
        }

        ProfileViewHolder ph = (ProfileViewHolder) holder;
        SettingsProfile profile = item.profile;
        final int section = item.section;
        boolean selected = section == UNASSIGNED
                ? forced != null && forced.getUuid().equals(profile.getUuid())
                : profile.isDefaultForNetwork(section);

        TypedValue ripple = new TypedValue();
        if (context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)) {
            ph.itemView.setBackgroundResource(ripple.resourceId);
        }
        ph.profileName.setText(profile.getName());
        // The default of a network (or the override in use) has a star next to its name
        if (selected) {
            android.graphics.drawable.Drawable star = androidx.core.content.ContextCompat
                    .getDrawable(context, R.drawable.ic_star).mutate();
            star.setBounds(0, 0, dp(18), dp(18));
            star.setColorFilter(androidx.core.content.ContextCompat.getColor(context, R.color.profileDefaultStar),
                    android.graphics.PorterDuff.Mode.SRC_IN);
            ph.profileName.setCompoundDrawables(null, null, star, null);
        }
        else {
            ph.profileName.setCompoundDrawables(null, null, null, null);
        }
        CharSequence timestamp = DateUtils.getRelativeTimeSpanString(
                profile.getModifiedUtc(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
        StringBuilder tags = new StringBuilder();
        if (selected) {
            tags.append(context.getString(section == UNASSIGNED ? R.string.profiles_section_unassigned : R.string.profiles_default_mark));
        }
        for (int net = 0; net < 3; net++) {
            if (profile.isForNetwork(net) && net != section) {
                if (tags.length() > 0) tags.append(", ");
                tags.append(NetworkPresetPicker.getNetworkName(context, net));
            }
        }
        ph.profileTimestamp.setText(tags.length() > 0 ? timestamp + " \u00B7 " + tags : timestamp);
        ph.itemView.setAlpha(groupOff ? 0.4f : 1f);

        ph.menu.setOnClickListener(v -> showMenu(v, section, profile, selected, groupOff));

        ph.dragHandle.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN && dragStarter != null) {
                dragStarter.accept(holder);
            }
            return false;
        });

        // Tapping the row edits the profile
        ph.itemView.setOnClickListener(v -> edit(profile));
    }

    private void edit(SettingsProfile profile) {
        Intent intent = new Intent(context, EditProfileActivity.class);
        intent.putExtra("profileUuid", profile.getUuid().toString());
        context.startActivity(intent);
    }

    private void showMenu(View anchor, int section, SettingsProfile profile, boolean selected, boolean groupOff) {
        androidx.appcompat.widget.PopupMenu popup = new androidx.appcompat.widget.PopupMenu(context, anchor);
        final int idSelect = 1, idEdit = 2, idDelete = 3;
        if (section == UNASSIGNED) {
            popup.getMenu().add(0, idSelect, 0, selected ? R.string.profiles_menu_override_off : R.string.profiles_menu_override);
        }
        else {
            // The default of a network can only move to another profile, not be cleared
            popup.getMenu().add(0, idSelect, 0, R.string.profiles_menu_set_default).setEnabled(!selected && !groupOff);
        }
        popup.getMenu().add(0, idEdit, 1, R.string.profiles_menu_edit);
        popup.getMenu().add(0, idDelete, 2, R.string.profiles_menu_delete);
        popup.setOnMenuItemClickListener(menuItem -> {
            switch (menuItem.getItemId()) {
                case idSelect:
                    if (section == UNASSIGNED) {
                        profilesManager.setActive(selected ? null : profile.getUuid());
                        Toast.makeText(context, selected ? context.getString(R.string.profiles_forced_cleared)
                                : context.getString(R.string.profiles_forced_set, profile.getName()), Toast.LENGTH_SHORT).show();
                    }
                    else {
                        profilesManager.setDefaultForNetwork(section, profile.getUuid());
                        Toast.makeText(context, context.getString(R.string.profiles_default_set,
                                sectionName(section), profile.getName()), Toast.LENGTH_SHORT).show();
                    }
                    profilesManager.save(context);
                    return true;
                case idEdit:
                    edit(profile);
                    return true;
                case idDelete:
                    new AlertDialog.Builder(context)
                            .setTitle(R.string.profile_manager_delete_profile)
                            .setMessage(context.getString(R.string.profile_manager_confirm_profile_deleteion, profile.getName()))
                            .setPositiveButton(R.string.profile_manager_delete, (dialog, which) -> {
                                profilesManager.delete(profile.getUuid());
                                profilesManager.save(context);
                                Toast.makeText(context, context.getString(R.string.profile_manager_profile_deleted, profile.getName()), Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton(context.getString(R.string.cancel), null)
                            .show();
                    return true;
                default:
                    return false;
            }
        });
        popup.show();
    }

    /**
     * The card style of the settings: one rounded card per group with dividers between the rows,
     * and a full width bar behind the override in use.
     */
    public static class CardDecoration extends RecyclerView.ItemDecoration {
        private final android.graphics.Paint cardPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint dividerPaint = new android.graphics.Paint();
        private final android.graphics.Paint barPaint = new android.graphics.Paint();
        private final float radius;
        private final int dividerInset;
        private final android.graphics.RectF rect = new android.graphics.RectF();
        private final android.graphics.Path path = new android.graphics.Path();

        public CardDecoration(Context context) {
            float density = context.getResources().getDisplayMetrics().density;
            // Same values as the settings cards (dark theme)
            cardPaint.setColor(android.graphics.Color.argb(20, 255, 255, 255));
            dividerPaint.setColor(android.graphics.Color.argb(22, 255, 255, 255));
            dividerPaint.setStrokeWidth(Math.max(1, Math.round(density) / 2f));
            radius = 16 * density;
            dividerInset = Math.round(16 * density);
        }

        @Override
        public void onDraw(@NonNull android.graphics.Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
            float left = parent.getPaddingLeft();
            float right = parent.getWidth() - parent.getPaddingRight();
            java.util.Map<Integer, float[]> cards = new java.util.LinkedHashMap<>();
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                int[] info = (int[]) child.getTag(R.id.profile_row_info);
                if (info == null) continue;
                float top = child.getTop() + child.getTranslationY();
                float bottom = child.getBottom() + child.getTranslationY();
                float[] b = cards.get(info[0]);
                if (b == null) {
                    // top, bottom, first row seen, last row seen, alpha of the rows
                    b = new float[] {top, bottom, 0, 0, child.getAlpha()};
                    cards.put(info[0], b);
                }
                b[0] = Math.min(b[0], top);
                b[1] = Math.max(b[1], bottom);
                if (info[2] == 1) b[2] = 1;
                if (info[3] == 1) b[3] = 1;
            }
            for (java.util.Map.Entry<Integer, float[]> card : cards.entrySet()) {
                float[] b = card.getValue();
                // A card continuing off screen keeps going past the edge
                float top = b[2] == 1 ? b[0] : Math.min(b[0], 0) - radius;
                float bottom = b[3] == 1 ? b[1] : Math.max(b[1], parent.getHeight()) + radius;
                rect.set(left, top, right, bottom);
                path.reset();
                path.addRoundRect(rect, radius, radius, android.graphics.Path.Direction.CW);
                // Groups not in use (while an override is used) get dimmer cards like their rows
                int cardAlpha = cardPaint.getAlpha();
                int dividerAlpha = dividerPaint.getAlpha();
                cardPaint.setAlpha(Math.round(cardAlpha * b[4]));
                dividerPaint.setAlpha(Math.round(dividerAlpha * b[4]));
                c.drawPath(path, cardPaint);

                for (int i = 0; i < parent.getChildCount(); i++) {
                    View child = parent.getChildAt(i);
                    int[] info = (int[]) child.getTag(R.id.profile_row_info);
                    if (info == null || info[0] != card.getKey()) continue;
                    float rowTop = child.getTop() + child.getTranslationY();
                    float rowBottom = child.getBottom() + child.getTranslationY();
                    if (info[1] != 0) {
                        barPaint.setColor(android.graphics.Color.argb(Math.round(46 * child.getAlpha()),
                                android.graphics.Color.red(info[1]), android.graphics.Color.green(info[1]),
                                android.graphics.Color.blue(info[1])));
                        c.save();
                        c.clipPath(path);
                        c.drawRect(left, rowTop, right, rowBottom, barPaint);
                        c.restore();
                    }
                    if (info[3] == 0) {
                        c.drawLine(left + dividerInset, rowBottom, right - dividerInset, rowBottom, dividerPaint);
                    }
                }
                cardPaint.setAlpha(cardAlpha);
                dividerPaint.setAlpha(dividerAlpha);
            }
        }
    }

    static class TextHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final android.widget.ImageView icon;

        TextHolder(@NonNull View itemView, TextView title, android.widget.ImageView icon) {
            super(itemView);
            this.title = title;
            this.icon = icon;
        }
    }

    static class ProfileViewHolder extends RecyclerView.ViewHolder {
        TextView profileName;
        TextView profileTimestamp;
        ImageButton menu;
        View dragHandle;

        ProfileViewHolder(@NonNull View itemView) {
            super(itemView);
            profileName = itemView.findViewById(R.id.profileName);
            profileTimestamp = itemView.findViewById(R.id.profileTimestamp);
            menu = itemView.findViewById(R.id.profileMenu);
            dragHandle = itemView.findViewById(R.id.dragProfile);
        }
    }
}
