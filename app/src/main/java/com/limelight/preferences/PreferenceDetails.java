package com.limelight.preferences;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.preference.PreferenceViewHolder;
import androidx.recyclerview.widget.RecyclerView;

import com.limelight.R;

import java.util.HashMap;
import java.util.Map;

/**
 * Longer explanations for settings that need more than a summary line. Settings listed here get
 * an info icon in the settings list; tapping it shows the explanation in a dialog.
 */
public class PreferenceDetails {
    private static final String INFO_ICON_TAG = "preference_info_icon";
    private static final String HOST_ICON_TAG = "preference_host_icon";
    private static final Map<String, Integer> DETAILS = new HashMap<>();
    // Settings the host app (Vibepollo / Apollo) can also set; its value wins over the client's
    private static final Map<String, Integer> HOST_SETTINGS = new HashMap<>();

    public static final int PROFILE_STATE_MAIN = 0;
    public static final int PROFILE_STATE_OWN = 1;
    public static final int PROFILE_STATE_PINNED = 2;

    /**
     * Tells the profile editor's rows whether they use the main settings or the profile's own value.
     */
    public interface ProfileStateResolver {
        int stateOf(String key);

        /** Makes the profile follow the main settings for this setting again. */
        void remove(String key);
    }

    private static final String REMOVE_ICON_TAG = "preference_remove_icon";

    private static Object profileStateOwner;
    private static ProfileStateResolver profileStateResolver;

    public static void setProfileStateResolver(Object owner, ProfileStateResolver resolver) {
        profileStateOwner = owner;
        profileStateResolver = resolver;
    }

    public static void clearProfileStateResolver(Object owner) {
        if (profileStateOwner == owner) {
            profileStateOwner = null;
            profileStateResolver = null;
        }
    }

    static {
        // Video
        DETAILS.put("list_resolution", R.string.detail_resolution);
        DETAILS.put("edit_diy_w_h", R.string.detail_custom_resolution);
        DETAILS.put("list_fps", R.string.detail_fps);
        DETAILS.put("custom_refresh_rate", R.string.detail_custom_refresh_rate);
        DETAILS.put("seekbar_bitrate_kbps", R.string.detail_bitrate);
        DETAILS.put("checkbox_network_bitrate_presets", R.string.detail_network_presets);
        DETAILS.put("seekbar_metered_bitrate_kbps", R.string.detail_metered_bitrate);
        DETAILS.put("checkbox_auto_bitrate", R.string.detail_auto_bitrate);
        DETAILS.put("frame_pacing", R.string.detail_frame_pacing);
        DETAILS.put("pref_low_latency_frame_balance", R.string.detail_lfr);
        DETAILS.put("checkbox_ultra_low_latency", R.string.detail_ultra_low_latency);
        DETAILS.put("checkbox_use_virtual_display", R.string.detail_virtual_display);
        DETAILS.put("seekbar_resolution_scale_factor", R.string.detail_resolution_scale);
        DETAILS.put("list_video_scale_mode", R.string.detail_video_scale_mode);
        DETAILS.put("checkbox_enforce_display_mode", R.string.detail_enforce_display_mode);
        DETAILS.put("checkbox_enable_hdr", R.string.detail_hdr);
        DETAILS.put("checkbox_enable_fullexdisplay", R.string.detail_full_external_display);
        DETAILS.put("checkbox_enable_audiofx", R.string.detail_audiofx);
        // Controller
        DETAILS.put("checkbox_usb_driver", R.string.detail_usb_driver);
        DETAILS.put("checkbox_usb_bind_all", R.string.detail_usb_bind_all);
        DETAILS.put("checkbox_gamepad_touchpad_as_mouse", R.string.detail_gamepad_touchpad_as_mouse);
        DETAILS.put("checkbox_gamepad_motion_sensors", R.string.detail_gamepad_motion_sensors);
        DETAILS.put("list_device_motion", R.string.detail_device_motion);
        DETAILS.put("list_device_vibration", R.string.detail_device_vibration);
        // Input
        DETAILS.put("mouse_mode_list", R.string.detail_touch_mode);
        DETAILS.put("checkbox_absolute_mouse_mode", R.string.detail_absolute_mouse_mode);
        DETAILS.put("checkbox_smart_clipboard_sync", R.string.detail_smart_clipboard);
        DETAILS.put("seekbar_trackpad_sensitivity_x", R.string.detail_sensitivity);
        DETAILS.put("checkbox_enable_touch_sensitivity", R.string.detail_sensitivity);
        DETAILS.put("seekbar_touchpad_sensitivity_opacity", R.string.detail_sensitivity);
        // Advanced
        DETAILS.put("video_format", R.string.detail_video_format);
        DETAILS.put("checkbox_unlock_fps", R.string.detail_unlock_fps);
        DETAILS.put("checkbox_reduce_refresh_rate", R.string.detail_reduce_refresh_rate);
        DETAILS.put("checkbox_full_range", R.string.detail_full_range);
        DETAILS.put("checkbox_prevent_packet_loss", R.string.detail_prevent_packet_loss);
        DETAILS.put("checkbox_enable_sops", R.string.detail_sops);

        HOST_SETTINGS.put("list_resolution", R.string.host_setting_resolution);
        HOST_SETTINGS.put("edit_diy_w_h", R.string.host_setting_resolution);
        HOST_SETTINGS.put("seekbar_resolution_scale_factor", R.string.host_setting_resolution);
        HOST_SETTINGS.put("list_fps", R.string.host_setting_fps);
        HOST_SETTINGS.put("custom_refresh_rate", R.string.host_setting_fps);
        HOST_SETTINGS.put("seekbar_bitrate_kbps", R.string.host_setting_bitrate);
        HOST_SETTINGS.put("checkbox_auto_bitrate", R.string.host_setting_bitrate);
        HOST_SETTINGS.put("checkbox_use_virtual_display", R.string.host_setting_virtual_display);
        HOST_SETTINGS.put("checkbox_enable_hdr", R.string.host_setting_hdr);
        HOST_SETTINGS.put("list_audio_config", R.string.host_setting_audio);
        HOST_SETTINGS.put("checkbox_host_audio", R.string.host_setting_audio);
        HOST_SETTINGS.put("video_format", R.string.host_setting_codec);
        HOST_SETTINGS.put("checkbox_smart_clipboard_sync", R.string.host_setting_clipboard);
        HOST_SETTINGS.put("checkbox_gamepad_motion_sensors", R.string.host_setting_gamepad);
        HOST_SETTINGS.put("checkbox_gamepad_touchpad_as_mouse", R.string.host_setting_gamepad);
    }

    public static void showHostSetting(Context context, Preference preference) {
        Integer detail = HOST_SETTINGS.get(preference.getKey());
        if (detail == null) {
            return;
        }
        new AlertDialog.Builder(context)
                .setTitle(R.string.host_setting_title)
                .setMessage(context.getString(R.string.host_setting_message, preference.getTitle(), context.getString(detail)))
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    public static boolean hasDetail(Preference preference) {
        return preference.getKey() != null && DETAILS.containsKey(preference.getKey());
    }

    public static void showDetail(Context context, Preference preference) {
        Integer detail = DETAILS.get(preference.getKey());
        if (detail == null) {
            return;
        }
        new AlertDialog.Builder(context)
                .setTitle(preference.getTitle())
                .setMessage(detail)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    /**
     * Settings list adapter that adds the info icon to rows with a detailed explanation.
     */
    @SuppressLint("RestrictedApi")
    public static RecyclerView.Adapter<PreferenceViewHolder> createAdapter(PreferenceGroup group) {
        return new PreferenceGroupAdapter(group) {
            @Override
            public void onBindViewHolder(@NonNull PreferenceViewHolder holder, int position) {
                super.onBindViewHolder(holder, position);
                Preference preference = getItem(position);
                // Lets the card background find the row's category even while it animates away
                holder.itemView.setTag(R.id.settings_row_preference, preference);
                bindInfoIcon(holder.itemView, preference);
                bindHostIcon(holder.itemView, preference);
                bindRemoveIcon(holder.itemView, preference);
                bindCurrentValue(holder, preference);
                bindProfileState(holder, preference);
                dimSummary(holder, preference);
            }
        };
    }

    private static void bindInfoIcon(View itemView, Preference preference) {
        if (!(itemView instanceof LinearLayout) || preference == null || preference instanceof PreferenceCategory) {
            return;
        }
        LinearLayout row = (LinearLayout) itemView;
        ImageView icon = row.findViewWithTag(INFO_ICON_TAG);

        if (!hasDetail(preference)) {
            if (icon != null) {
                icon.setVisibility(View.GONE);
            }
            return;
        }

        if (icon == null) {
            Context context = row.getContext();
            int size = dp(context, 40);
            int padding = dp(context, 8);
            icon = new ImageView(context);
            icon.setTag(INFO_ICON_TAG);
            icon.setImageResource(R.drawable.ic_preference_info);
            icon.setPadding(padding, padding, padding, padding);
            icon.setContentDescription(context.getString(R.string.preference_info_description));
            TypedValue background = new TypedValue();
            if (context.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, background, true)) {
                icon.setBackgroundResource(background.resourceId);
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.gravity = Gravity.CENTER_VERTICAL;

            // Put it before the checkbox / widget so the widget stays at the end of the row
            int index = row.getChildCount();
            View widgetFrame = row.findViewById(android.R.id.widget_frame);
            if (widgetFrame != null && widgetFrame.getParent() == row) {
                index = row.indexOfChild(widgetFrame);
            }
            row.addView(icon, index, params);
        }

        icon.setVisibility(View.VISIBLE);
        final Preference target = preference;
        icon.setOnClickListener(v -> showDetail(v.getContext(), target));
    }

    /**
     * Desktop icon for settings the host app may override, left of the info icon.
     */
    private static void bindHostIcon(View itemView, Preference preference) {
        if (!(itemView instanceof LinearLayout) || preference == null || preference instanceof PreferenceCategory) {
            return;
        }
        LinearLayout row = (LinearLayout) itemView;
        ImageView icon = row.findViewWithTag(HOST_ICON_TAG);

        if (preference.getKey() == null || !HOST_SETTINGS.containsKey(preference.getKey())) {
            if (icon != null) {
                icon.setVisibility(View.GONE);
            }
            return;
        }

        if (icon == null) {
            Context context = row.getContext();
            int size = dp(context, 40);
            int padding = dp(context, 9);
            icon = new ImageView(context);
            icon.setTag(HOST_ICON_TAG);
            icon.setImageResource(R.drawable.ic_preference_host);
            icon.setPadding(padding, padding, padding, padding);
            icon.setContentDescription(context.getString(R.string.host_setting_title));
            TypedValue background = new TypedValue();
            if (context.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, background, true)) {
                icon.setBackgroundResource(background.resourceId);
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.gravity = Gravity.CENTER_VERTICAL;

            // Left of the info icon, or of the checkbox / widget when there is none
            int index = row.getChildCount();
            View info = row.findViewWithTag(INFO_ICON_TAG);
            View widgetFrame = row.findViewById(android.R.id.widget_frame);
            if (info != null && info.getParent() == row) {
                index = row.indexOfChild(info);
            } else if (widgetFrame != null && widgetFrame.getParent() == row) {
                index = row.indexOfChild(widgetFrame);
            }
            row.addView(icon, index, params);
        }

        icon.setVisibility(View.VISIBLE);
        final Preference target = preference;
        icon.setOnClickListener(v -> showHostSetting(v.getContext(), target));
    }

    /**
     * In the profile editor, says under each setting whether it follows the main settings
     * or has a value of its own in the profile.
     */
    private static void bindProfileState(PreferenceViewHolder holder, Preference preference) {
        ProfileStateResolver resolver = profileStateResolver;
        if (resolver == null || preference == null || preference.getKey() == null
                || preference.getPreferenceDataStore() == null || !holdsValue(preference)) {
            return;
        }
        View view = holder.findViewById(android.R.id.summary);
        if (!(view instanceof TextView)) {
            return;
        }
        TextView summary = (TextView) view;
        Context context = summary.getContext();
        int state = resolver.stateOf(preference.getKey());
        String line;
        int color;
        if (state == PROFILE_STATE_PINNED) {
            line = context.getString(R.string.profile_state_pinned);
            color = SettingsStyler.getAccentColor(context);
        } else if (state == PROFILE_STATE_OWN) {
            line = context.getString(R.string.profile_state_own);
            color = SettingsStyler.getAccentColor(context);
        } else {
            line = context.getString(R.string.profile_state_main);
            color = (summary.getCurrentTextColor() & 0x00FFFFFF) | 0x8C000000;
        }
        CharSequence current = summary.getText();
        android.text.SpannableStringBuilder text = new android.text.SpannableStringBuilder();
        if (current != null && current.length() > 0) {
            text.append(current).append('\n');
        }
        int start = text.length();
        text.append(line);
        text.setSpan(new android.text.style.ForegroundColorSpan(color),
                start, text.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new android.text.style.RelativeSizeSpan(0.9f),
                start, text.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        summary.setText(text);
        summary.setVisibility(View.VISIBLE);
        summary.setMaxLines(Integer.MAX_VALUE);
    }

    /**
     * In the profile editor, a button that takes a setting added to the profile out of it.
     */
    private static void bindRemoveIcon(View itemView, Preference preference) {
        if (!(itemView instanceof LinearLayout) || preference == null || preference instanceof PreferenceCategory) {
            return;
        }
        LinearLayout row = (LinearLayout) itemView;
        ImageView icon = row.findViewWithTag(REMOVE_ICON_TAG);
        final ProfileStateResolver resolver = profileStateResolver;
        boolean removable = resolver != null && preference.getKey() != null
                && preference.getPreferenceDataStore() != null && holdsValue(preference)
                && resolver.stateOf(preference.getKey()) == PROFILE_STATE_OWN;
        if (!removable) {
            if (icon != null) {
                icon.setVisibility(View.GONE);
            }
            return;
        }
        if (icon == null) {
            Context context = row.getContext();
            int size = dp(context, 40);
            int padding = dp(context, 9);
            icon = new ImageView(context);
            icon.setTag(REMOVE_ICON_TAG);
            icon.setImageResource(R.drawable.ic_preference_remove);
            icon.setPadding(padding, padding, padding, padding);
            icon.setContentDescription(context.getString(R.string.profile_remove_setting));
            TypedValue background = new TypedValue();
            if (context.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, background, true)) {
                icon.setBackgroundResource(background.resourceId);
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.gravity = Gravity.CENTER_VERTICAL;
            // Left of the host and info icons, or of the checkbox / widget
            int index = row.getChildCount();
            View host = row.findViewWithTag(HOST_ICON_TAG);
            View info = row.findViewWithTag(INFO_ICON_TAG);
            View widgetFrame = row.findViewById(android.R.id.widget_frame);
            if (host != null && host.getParent() == row) {
                index = row.indexOfChild(host);
            } else if (info != null && info.getParent() == row) {
                index = row.indexOfChild(info);
            } else if (widgetFrame != null && widgetFrame.getParent() == row) {
                index = row.indexOfChild(widgetFrame);
            }
            row.addView(icon, index, params);
        }
        icon.setVisibility(View.VISIBLE);
        final String key = preference.getKey();
        final CharSequence title = preference.getTitle();
        icon.setOnClickListener(v -> new AlertDialog.Builder(v.getContext())
                .setTitle(R.string.profile_remove_setting)
                .setMessage(v.getContext().getString(R.string.profile_remove_setting_message, title))
                .setPositiveButton(R.string.profile_remove_setting_confirm, (d, w) -> {
                    ProfileStateResolver current = profileStateResolver;
                    if (current != null) current.remove(key);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show());
    }

    public static boolean holdsValue(Preference preference) {
        return preference instanceof androidx.preference.TwoStatePreference
                || preference instanceof ListPreference
                || preference instanceof androidx.preference.EditTextPreference
                || preference instanceof SeekBarPreference
                || PreferenceConfiguration.CUSTOM_RESOLUTION_PREF_STRING.equals(preference.getKey());
    }

    /**
     * Shows the current value of list and slider settings under their summary.
     */
    private static void bindCurrentValue(PreferenceViewHolder holder, Preference preference) {
        if (preference == null) {
            return;
        }
        CharSequence value = null;
        if (preference instanceof ListPreference) {
            value = ((ListPreference) preference).getEntry();
        }
        else if (preference instanceof SeekBarPreference) {
            value = ((SeekBarPreference) preference).getDisplayValue();
            // 0 means a quarter of the main bitrate: show the bitrate actually used
            if (PreferenceConfiguration.METERED_BITRATE_PREF_STRING.equals(preference.getKey())
                    && preference.getSharedPreferences() != null
                    && preference.getSharedPreferences().getInt(preference.getKey(), 0) == 0) {
                int kbps = PreferenceConfiguration.readPreferences(preference.getContext(),
                        preference.getSharedPreferences()).meteredBitrate;
                value = preference.getContext().getString(R.string.metered_bitrate_quarter,
                        String.format(java.util.Locale.US, "%.1f Mbps", kbps / 1000f));
            }
        }
        else if (PreferenceConfiguration.CUSTOM_RESOLUTION_PREF_STRING.equals(preference.getKey())) {
            String text = preference.getPreferenceDataStore() != null
                    ? preference.getPreferenceDataStore().getString(preference.getKey(), null)
                    : preference.getSharedPreferences() != null
                    ? preference.getSharedPreferences().getString(preference.getKey(), null) : null;
            value = text != null && !text.trim().isEmpty() ? text : null;
        }
        else if (preference.getKey() != null && preference.getKey().startsWith(PreferenceConfiguration.NETWORK_PRESET_ASSIGN_PREFIX)
                && com.limelight.profiles.ProfilesManager.getInstance().getForced() != null) {
            value = preference.getContext().getString(R.string.network_preset_assign_forced,
                    com.limelight.profiles.ProfilesManager.getInstance().getForced().getName());
        }
        else if (preference.getKey() != null && preference.getKey().startsWith(PreferenceConfiguration.NETWORK_PRESET_ASSIGN_PREFIX)) {
            int network = preference.getKey().charAt(preference.getKey().length() - 1) - '0';
            value = PreferenceConfiguration.describeNetworkPresets(preference.getContext(), network);
        }
        else if (preference.peekExtras() != null && preference.peekExtras().getString("current_value") != null) {
            value = preference.peekExtras().getString("current_value");
        }
        else if (NETWORK_HOME_WIFI_KEY.equals(preference.getKey())) {
            String text = ((androidx.preference.EditTextPreference) preference).getText();
            value = text != null && !text.trim().isEmpty() ? text : null;
        }
        if (value == null) {
            return;
        }
        View view = holder.findViewById(android.R.id.summary);
        if (!(view instanceof TextView)) {
            return;
        }
        TextView summary = (TextView) view;
        // Taken over by the network presets: say so, and show the value as the fallback only
        boolean presetControlled = !preference.isEnabled()
                && java.util.Arrays.asList(PreferenceConfiguration.NETWORK_PRESET_CONTROLLED_PREFS).contains(preference.getKey());
        Context context = summary.getContext();
        String line = context.getString(
                presetControlled ? R.string.preference_value_preset_override : R.string.preference_current_value, value);
        com.limelight.profiles.SettingsProfile forced = com.limelight.profiles.ProfilesManager.getInstance().getForced();
        boolean forcedLine = false;
        if (forced != null && preference.getPreferenceDataStore() == null
                && PreferenceConfiguration.METERED_BITRATE_PREF_STRING.equals(preference.getKey())) {
            line = context.getString(R.string.preference_value_metered_forced, forced.getName(), value);
            forcedLine = true;
        }
        else if (forced != null && preference.getKey() != null
                && preference.getKey().startsWith(PreferenceConfiguration.NETWORK_PRESET_ASSIGN_PREFIX)) {
            line = value.toString();
            forcedLine = true;
        }
        // Mobile data bitrate with network presets on (main settings only, not the profile editor)
        else if (PreferenceConfiguration.METERED_BITRATE_PREF_STRING.equals(preference.getKey())
                && preference.getPreferenceDataStore() == null && preference.getSharedPreferences() != null
                && preference.getSharedPreferences().getBoolean(PreferenceConfiguration.NETWORK_PRESETS_PREF_STRING, false)) {
            java.util.List<String> names = PreferenceConfiguration.getMeteredPresetNames();
            line = names.isEmpty()
                    ? context.getString(R.string.preference_value_metered_no_preset, value)
                    : context.getString(R.string.preference_value_metered_preset, android.text.TextUtils.join(", ", names), value);
        }
        CharSequence current = summary.getText();
        android.text.SpannableStringBuilder text = new android.text.SpannableStringBuilder();
        if (current != null && current.length() > 0) {
            text.append(current).append('\n');
        }
        int start = text.length();
        text.append(line);
        // The current value stands out in the accent color (not when the setting doesn't apply)
        if (!presetControlled && !forcedLine) text.setSpan(new android.text.style.ForegroundColorSpan(SettingsStyler.getAccentColor(summary.getContext())),
                start, text.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                start, text.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        summary.setText(text);
        summary.setVisibility(View.VISIBLE);
        summary.setMaxLines(Integer.MAX_VALUE);
    }

    private static final String NETWORK_HOME_WIFI_KEY = "edit_home_wifi_ssids";

    /**
     * Summaries a bit dimmer than titles, keeping the disabled look of dependent settings.
     */
    private static void dimSummary(PreferenceViewHolder holder, Preference preference) {
        View view = holder.findViewById(android.R.id.summary);
        if (!(view instanceof TextView) || preference == null || preference instanceof PreferenceCategory) {
            return;
        }
        TextView summary = (TextView) view;
        int base = summary.getTextColors().getDefaultColor();
        int enabled = (base & 0x00FFFFFF) | 0xB3000000;
        int disabled = (base & 0x00FFFFFF) | 0x61000000;
        summary.setTextColor(new android.content.res.ColorStateList(
                new int[][] {new int[] {-android.R.attr.state_enabled}, new int[] {}},
                new int[] {disabled, enabled}));
    }

    private static int dp(Context context, int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }
}
