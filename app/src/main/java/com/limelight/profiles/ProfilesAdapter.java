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

    private static class Item {
        final int type;
        final int section;
        final SettingsProfile profile;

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

    public void rebuild() {
        items.clear();
        List<SettingsProfile> all = profilesManager.getProfiles();
        for (int section : SECTIONS) {
            items.add(new Item(TYPE_HEADER, section, null));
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
        items.add(to, items.remove(from));
        notifyItemMoved(from, to);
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

    /**
     * Card in the color of the group, with the touch ripple on top.
     */
    private android.graphics.drawable.Drawable cardBackground(int color) {
        android.graphics.drawable.GradientDrawable card = new android.graphics.drawable.GradientDrawable();
        card.setCornerRadius(dp(12));
        card.setColor(android.graphics.Color.argb(26, android.graphics.Color.red(color),
                android.graphics.Color.green(color), android.graphics.Color.blue(color)));
        card.setStroke(Math.max(1, dp(1)), android.graphics.Color.argb(60, android.graphics.Color.red(color),
                android.graphics.Color.green(color), android.graphics.Color.blue(color)));
        android.graphics.drawable.GradientDrawable mask = new android.graphics.drawable.GradientDrawable();
        mask.setCornerRadius(dp(12));
        mask.setColor(0xFFFFFFFF);
        return new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x33FFFFFF), card, mask);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_PROFILE) {
            View view = LayoutInflater.from(context).inflate(R.layout.row_profile, parent, false);
            RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = dp(4);
            params.bottomMargin = dp(4);
            view.setLayoutParams(params);
            return new ProfileViewHolder(view);
        }
        if (viewType == TYPE_HEADER) {
            LinearLayout header = new LinearLayout(context);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(android.view.Gravity.CENTER_VERTICAL);
            header.setPadding(dp(8), dp(20), dp(8), dp(6));
            android.widget.ImageView icon = new android.widget.ImageView(context);
            TextView title = new TextView(context);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            title.setPadding(dp(10), 0, 0, 0);
            header.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));
            header.addView(title);
            header.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            return new TextHolder(header, title, icon);
        }
        TextView empty = new TextView(context);
        empty.setPadding(dp(16), dp(14), dp(16), dp(14));
        empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        empty.setTextColor(0x66FFFFFF);
        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(4);
        params.bottomMargin = dp(4);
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
            android.graphics.drawable.GradientDrawable card = new android.graphics.drawable.GradientDrawable();
            card.setCornerRadius(dp(12));
            card.setStroke(Math.max(1, dp(1)), android.graphics.Color.argb(50, android.graphics.Color.red(color),
                    android.graphics.Color.green(color), android.graphics.Color.blue(color)));
            h.itemView.setBackground(card);
            h.itemView.setAlpha(groupOff ? 0.4f : 1f);
            return;
        }

        ProfileViewHolder ph = (ProfileViewHolder) holder;
        SettingsProfile profile = item.profile;
        final int section = item.section;
        boolean selected = section == UNASSIGNED
                ? forced != null && forced.getUuid().equals(profile.getUuid())
                : profile.isDefaultForNetwork(section);

        ph.itemView.setBackground(cardBackground(color));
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
