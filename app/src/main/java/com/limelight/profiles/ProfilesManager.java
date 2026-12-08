package com.limelight.profiles;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.SharedPreferences.OnSharedPreferenceChangeListener;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.limelight.LimeLog;
import com.limelight.preferences.PreferenceConfiguration;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ProfilesManager {
    private static final String PROFILES_DIR = "profiles";
    private static final String PROFILES_FILE = "profiles.json";

    static ProfilesManager instance;

    private final Map<UUID, SettingsProfile> profiles = new LinkedHashMap<>();
    private UUID activeProfileId;
    // Per-stream override of the active profile (network presets). Not persisted.
    private boolean sessionOverride;
    private UUID sessionProfileId;
    private final List<ProfileChangeListener> listeners = new ArrayList<>();
    private Context appContext; // Application context for auto-save

    private ProfilesManager() {}

    public static synchronized ProfilesManager getInstance() {
        if (instance == null) {
            instance = new ProfilesManager();
        }
        return instance;
    }

    public boolean load(Context context) {
        LimeLog.info("ArtemisProfile: Loading profile...");
        if (context == null) {
            return false;
        }

        try {
            this.appContext = context.getApplicationContext();
        } catch (Exception e) {
            // If getApplicationContext() fails (e.g., during app startup), use the context directly
            this.appContext = context;
        }

        // Additional safety check
        if (this.appContext == null) {
            return false;
        }

        try {
            File dir = new File(this.appContext.getFilesDir(), PROFILES_DIR);
            if (!dir.exists() && !dir.mkdirs()) {
                return false;
            }
            File file = new File(dir, PROFILES_FILE);
            if (!file.exists()) {
                // We don't want to warn user about profile not exist
                return true;
            }
            boolean migrated = false;
            try (Reader reader = new FileReader(file)) {
                Gson gson = new Gson();
                Type type = new TypeToken<ProfilesData>(){}.getType();
                ProfilesData data = gson.fromJson(reader, type);
                if (data != null && data.profiles != null) {
                    profiles.clear();
                    for (SettingsProfile p : data.profiles) {
                        profiles.put(p.getUuid(), p);
                    }
                    activeProfileId = data.activeProfileId;
                    normalize();
                    migrated = pinCoreSettings(this.appContext);
                }
            } catch (IOException e) {
                LimeLog.warning("ArtemisProfile: Failed to load profiles from file:" + e);
                e.printStackTrace();
                return false;
            }
            if (migrated) {
                save(this.appContext);
            }
        } catch (Exception e) {
            LimeLog.warning("ArtemisProfile: Failed to load profiles:" + e);
            e.printStackTrace();
            return false;
        }

        return true;
    }

    public boolean save(Context context) {
        if (context == null) {
            return false;
        }

        try {
            File dir = new File(context.getFilesDir(), PROFILES_DIR);
            if (!dir.exists() && !dir.mkdirs()) {
                return false;
            }
            File file = new File(dir, PROFILES_FILE);
            try (Writer writer = new FileWriter(file)) {
                Gson gson = new Gson();
                ProfilesData data = new ProfilesData();
                data.profiles = new ArrayList<>(profiles.values());
                data.activeProfileId = activeProfileId;
                gson.toJson(data, writer);
            } catch (IOException e) {
                LimeLog.warning("ArtemisProfile: Failed to save profiles to file:" + e);
                e.printStackTrace();
                return false;
            }
        } catch (Exception e) {
            LimeLog.warning("ArtemisProfile: Failed to save profiles:" + e);
            e.printStackTrace();
            return false;
        }

        return true;
    }

    public List<SettingsProfile> getProfiles() {
        return new ArrayList<>(profiles.values());
    }

    public void add(SettingsProfile profile) {
        profiles.put(profile.getUuid(), profile);
        normalize();
        notifyListeners();
        saveIfPossible();
    }

    public void update(SettingsProfile profile) {
        profiles.put(profile.getUuid(), profile);
        normalize();
        notifyListeners();
        saveIfPossible();
    }

    public void delete(UUID uuid) {
        profiles.remove(uuid);
        if (uuid.equals(activeProfileId)) {
            activeProfileId = null;
        }
        normalize();
        notifyListeners();
        saveIfPossible();
    }

    public void setActive(UUID uuid) {
        activeProfileId = uuid;
        notifyListeners();
        saveIfPossible();
    }

    /**
     * Moves a profile in the list (the order of the profile list and of the network preset
     * picker). Not saved until saveOrder(), so a drag can move it step by step.
     */
    public void move(int from, int to) {
        List<SettingsProfile> list = getProfiles();
        if (from < 0 || from >= list.size() || to < 0 || to >= list.size()) {
            return;
        }
        list.add(to, list.remove(from));
        profiles.clear();
        for (SettingsProfile p : list) {
            profiles.put(p.getUuid(), p);
        }
    }

    public void saveOrder(Context context) {
        save(context);
        notifyListeners();
    }

    /**
     * Sets which profiles are the presets of a network, and its default preset (or null).
     */
    public void setPresetsForNetwork(int networkProfile, Set<UUID> presets, UUID defaultPreset) {
        int bit = 1 << networkProfile;
        for (SettingsProfile p : profiles.values()) {
            boolean use = presets.contains(p.getUuid());
            boolean def = use && p.getUuid().equals(defaultPreset);
            p.setNetworkMask(use ? p.getNetworkMask() | bit : p.getNetworkMask() & ~bit);
            p.setDefaultNetworkMask(def ? p.getDefaultNetworkMask() | bit : p.getDefaultNetworkMask() & ~bit);
        }
        normalize();
        notifyListeners();
        saveIfPossible();
    }

    public SettingsProfile getProfile(UUID uuid) {
        return uuid == null ? null : profiles.get(uuid);
    }

    /**
     * Profiles tagged for the given network, in list order.
     */
    public List<SettingsProfile> getPresetsForNetwork(int networkProfile) {
        List<SettingsProfile> result = new ArrayList<>();
        for (SettingsProfile p : profiles.values()) {
            if (p.isForNetwork(networkProfile)) {
                result.add(p);
            }
        }
        return result;
    }

    public SettingsProfile getDefaultPresetForNetwork(int networkProfile) {
        for (SettingsProfile p : profiles.values()) {
            if (p.isForNetwork(networkProfile) && p.isDefaultForNetwork(networkProfile)) {
                return p;
            }
        }
        return null;
    }

    /**
     * Updates the network tags of a profile. A network can only have one default preset,
     * so the default bits are removed from every other profile.
     */
    public void setNetworkTags(SettingsProfile profile, int networkMask, int defaultMask) {
        defaultMask &= networkMask;
        for (SettingsProfile p : profiles.values()) {
            if (!p.getUuid().equals(profile.getUuid())) {
                p.setDefaultNetworkMask(p.getDefaultNetworkMask() & ~defaultMask);
            }
        }
        profile.setNetworkMask(networkMask);
        profile.setDefaultNetworkMask(defaultMask);
        normalize();
    }

    /**
     * Makes the given profile the default preset of a network.
     */
    public void setDefaultForNetwork(int networkProfile, UUID uuid) {
        int bit = 1 << networkProfile;
        for (SettingsProfile p : profiles.values()) {
            boolean def = p.getUuid().equals(uuid) && p.isForNetwork(networkProfile);
            p.setDefaultNetworkMask(def ? p.getDefaultNetworkMask() | bit : p.getDefaultNetworkMask() & ~bit);
        }
        normalize();
        notifyListeners();
        saveIfPossible();
    }

    /**
     * The profile used whatever the network ("not assigned" profile chosen in the profile list),
     * or null. Network presets are not used while there is one.
     */
    public SettingsProfile getForced() {
        SettingsProfile active = getActive();
        return active != null && active.getNetworkMask() == 0 ? active : null;
    }

    /**
     * Keeps the rules of the profile list: every network that has profiles has exactly one
     * default (the first one in the list if none was chosen), and only a profile that is not
     * assigned to a network can be the forced profile.
     */
    private void normalize() {
        for (int network = 0; network < 3; network++) {
            int bit = 1 << network;
            SettingsProfile first = null;
            boolean hasDefault = false;
            for (SettingsProfile p : profiles.values()) {
                if (!p.isForNetwork(network)) {
                    p.setDefaultNetworkMask(p.getDefaultNetworkMask() & ~bit);
                    continue;
                }
                if (first == null) first = p;
                if (p.isDefaultForNetwork(network)) {
                    if (hasDefault) {
                        p.setDefaultNetworkMask(p.getDefaultNetworkMask() & ~bit);
                    }
                    hasDefault = true;
                }
            }
            if (!hasDefault && first != null) {
                first.setDefaultNetworkMask(first.getDefaultNetworkMask() | bit);
            }
        }
        SettingsProfile active = getActive();
        if (active != null && active.getNetworkMask() != 0) {
            activeProfileId = null;
        }
    }

    /**
     * Use the given profile for the current stream instead of the active profile.
     */
    public void setSessionProfile(UUID uuid) {
        sessionOverride = true;
        sessionProfileId = uuid;
    }

    /**
     * Saves a setting changed during a stream (e.g. a remembered mouse mode). It goes to the main
     * settings, and also to the profile in use when that profile has its own value for it, since
     * the profile's value would otherwise keep hiding the new one.
     */
    public void rememberSetting(Context context, String key, String value) {
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
                .edit().putString(key, value).apply();
        SettingsProfile profile = sessionOverride ? profiles.get(sessionProfileId) : getActive();
        if (profile != null && profile.getOptions() != null && profile.getOptions().containsKey(key)) {
            profile.getOptions().put(key, value);
            save(context);
        }
    }

    /**
     * Resolution, frame rate and bitrate are part of every profile.
     */
    public static final String[] PINNED_KEYS = {
            "list_resolution",
            "edit_diy_w_h",
            "list_fps",
            "custom_refresh_rate",
            "seekbar_bitrate_kbps",
    };

    /**
     * Values saved while streaming (zoom / pan); they belong to the main settings only.
     */
    public static final String[] RUNTIME_STATE_KEYS = {
            "number_zoom_scale",
            "number_pan_offset_x",
            "number_pan_offset_y",
    };

    /**
     * The app language is set in the main settings only.
     */
    public static final String LANGUAGE_PREF = "list_languages";

    /**
     * Debug switch of the settings screens, also kept out of profiles.
     */
    public static final String UI_DEBUG_LOG_PREF = "checkbox_ui_debug_log";

    /**
     * Whether the power button of a PC card asks first. Main settings only.
     */
    public static final String CONFIRM_PC_POWER_PREF = "checkbox_confirm_pc_power";

    /**
     * Profiles saved before resolution, frame rate and bitrate were always stored take the
     * main settings' values for them, so they no longer change along with the main settings.
     */
    private boolean pinCoreSettings(Context context) {
        Map<String, ?> main = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context).getAll();
        boolean changed = false;
        for (SettingsProfile profile : profiles.values()) {
            Map<String, Object> options = profile.getOptions();
            if (options == null) {
                options = new java.util.HashMap<>();
                profile.setOptions(options);
            }
            for (String key : PINNED_KEYS) {
                if (!options.containsKey(key) && main.get(key) != null) {
                    options.put(key, main.get(key));
                    changed = true;
                }
            }
            for (String key : RUNTIME_STATE_KEYS) {
                if (options.remove(key) != null) {
                    changed = true;
                }
            }
            if (options.remove(LANGUAGE_PREF) != null) {
                changed = true;
            }
            if (options.remove(UI_DEBUG_LOG_PREF) != null) {
                changed = true;
            }
            if (options.remove(CONFIRM_PC_POWER_PREF) != null) {
                changed = true;
            }
        }
        return changed;
    }

    public void clearSessionProfile(UUID uuid) {
        if (sessionOverride && (uuid == null ? sessionProfileId == null : uuid.equals(sessionProfileId))) {
            sessionOverride = false;
            sessionProfileId = null;
        }
    }

    public SettingsProfile getActive() {
        return activeProfileId == null ? null : profiles.get(activeProfileId);
    }

    @NonNull
    public String getActiveName() {
        SettingsProfile active = getActive();
        return active == null ? "" : active.getName();
    }

    public void addListener(ProfileChangeListener listener) {
        listeners.add(listener);
    }

    public void removeListener(ProfileChangeListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        for (ProfileChangeListener listener : listeners) {
            listener.onProfilesChanged();
        }
    }

    private static class ProfilesData {
        List<SettingsProfile> profiles;
        UUID activeProfileId;
    }

    public interface ProfileChangeListener {
        void onProfilesChanged();
    }

    /**
     * Returns a SharedPreferences that overlays the active profile's options on top of the real prefs.
     */
    public SharedPreferences getOverlayingSharedPreferences(Context context) {
        SharedPreferences base = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);
        SettingsProfile active = sessionOverride ? profiles.get(sessionProfileId) : getActive();
        if (active == null || active.getOptions() == null) {
            return base;
        }
        return new OverlaySharedPreferences(base, active.getOptions());
    }

    /**
     * Returns a SharedPreferences that overlays the given profile's options on top of the real prefs.
     */
    public SharedPreferences getOverlayingSharedPreferences(Context context, SettingsProfile profile) {
        SharedPreferences base = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);
        if (profile == null || profile.getOptions() == null) {
            return base;
        }
        return new OverlaySharedPreferences(base, profile.getOptions());
    }

    /**
     * Wraps a SharedPreferences to override and shadow values from a profile's options map.
     */
    private static class OverlaySharedPreferences implements SharedPreferences {
        private final SharedPreferences base;
        private final Map<String, Object> patch;
        OverlaySharedPreferences(SharedPreferences base, Map<String, Object> patch) {
            this.base = base;
            this.patch = patch;
        }
        @Override public Map<String, ?> getAll() {
            Map<String, Object> combined = new LinkedHashMap<>(base.getAll());
            combined.putAll(patch);
            return combined;
        }
        @Override public String getString(String key, String defValue) {
            Object v = patch.get(key);
            if (v != null) return String.valueOf(v);
            return base.getString(key, defValue);
        }
        @Override public int getInt(String key, int defValue) {
            Object v = patch.get(key);
            if (v instanceof Number) return ((Number) v).intValue();
            return base.getInt(key, defValue);
        }
        @Override public long getLong(String key, long defValue) {
            Object v = patch.get(key);
            if (v instanceof Number) return ((Number) v).longValue();
            return base.getLong(key, defValue);
        }
        @Override public float getFloat(String key, float defValue) {
            Object v = patch.get(key);
            if (v instanceof Number) return ((Number) v).floatValue();
            return base.getFloat(key, defValue);
        }
        @Override public boolean getBoolean(String key, boolean defValue) {
            Object v = patch.get(key);
            if (v instanceof Boolean) return (Boolean) v;
            return base.getBoolean(key, defValue);
        }
        @Override public Set<String> getStringSet(String key, Set<String> defValues) {
            Object v = patch.get(key);
            if (v instanceof java.util.Collection) {
                // Profiles read from JSON hold sets as lists
                Set<String> set = new java.util.HashSet<>();
                for (Object o : (java.util.Collection<?>) v) set.add(String.valueOf(o));
                return set;
            }
            return base.getStringSet(key, defValues);
        }
        @Override public boolean contains(String key) {
            return patch.containsKey(key) || base.contains(key);
        }
        @Override public Editor edit() { return base.edit(); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
            base.registerOnSharedPreferenceChangeListener(listener);
        }
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
            base.unregisterOnSharedPreferenceChangeListener(listener);
        }
    }

    private boolean saveIfPossible() {
        if (appContext != null) {
            return save(appContext);
        }
        return false;
    }
}