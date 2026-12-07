package com.limelight.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import com.limelight.Game;
import com.limelight.R;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvApp;
import com.limelight.preferences.PreferenceConfiguration;
import com.limelight.profiles.ProfilesManager;
import com.limelight.profiles.SettingsProfile;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Detects the network (LAN / WAN / mobile data) and lets the user pick one of the settings
 * profiles tagged for that network before a stream starts.
 */
public class NetworkPresetPicker {
    private static final String LAST_PRESET_PREFS = "NetworkPresetLast";
    private static final int AUTO_SELECT_SECONDS = 5;
    // Above this round-trip time the lowest-bitrate preset is recommended on WAN / mobile data
    private static final int POOR_RTT_MS = 80;

    public interface StartCallback {
        void start(Bundle gameExtras);
    }

    public static boolean isEnabled(Context context) {
        // A forced profile is used on every network instead of the presets
        return PreferenceManager.getDefaultSharedPreferences(context)
                .getBoolean(PreferenceConfiguration.NETWORK_PRESETS_PREF_STRING, false)
                && ProfilesManager.getInstance().getForced() == null;
    }

    private static boolean isPickerEnabled(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context)
                .getBoolean(PreferenceConfiguration.NETWORK_PRESET_PICKER_PREF_STRING, true);
    }

    public static String getNetworkName(Context context, int networkProfile) {
        switch (networkProfile) {
            case NetworkProfileDetector.PROFILE_LOCAL:
                return context.getString(R.string.network_profile_local);
            case NetworkProfileDetector.PROFILE_METERED:
                return context.getString(R.string.network_profile_metered);
            default:
                return context.getString(R.string.network_profile_remote);
        }
    }

    /**
     * Effective stream settings of a preset (the main settings with the preset applied).
     */
    public static PreferenceConfiguration readPresetConfig(Context context, SettingsProfile preset) {
        return PreferenceConfiguration.readPreferences(context,
                ProfilesManager.getInstance().getOverlayingSharedPreferences(context, preset));
    }

    /**
     * Short description such as "20 Mbps · 720p · 60 FPS".
     */
    public static String describe(Context context, SettingsProfile preset) {
        PreferenceConfiguration config = readPresetConfig(context, preset);
        return context.getString(R.string.network_preset_description,
                config.bitrate / 1000f, config.height, Math.round(config.fps));
    }

    public static void pick(final Activity parent, final NvApp app, final ComputerDetails computer,
                            final StartCallback callback) {
        final String host = computer.activeAddress.address;
        final int port = computer.activeAddress.port;
        new Thread(() -> {
            final int network = NetworkProfileDetector.detect(parent, host);
            final int rtt = network != NetworkProfileDetector.PROFILE_LOCAL ? measureRtt(host, port) : -1;
            parent.runOnUiThread(() -> {
                if (parent.isFinishing()) {
                    return;
                }
                choose(parent, app, computer, network, rtt, callback);
            });
        }).start();
    }

    /**
     * Median TCP connect time to the host in ms, or -1 if it can't be measured.
     */
    private static int measureRtt(String host, int port) {
        try {
            String name = host.startsWith("[") && host.endsWith("]") ? host.substring(1, host.length() - 1) : host;
            InetAddress address = InetAddress.getByName(name);
            long[] samples = new long[3];
            for (int i = 0; i < samples.length; i++) {
                try (Socket socket = new Socket()) {
                    long start = System.nanoTime();
                    socket.connect(new InetSocketAddress(address, port), 1500);
                    samples[i] = (System.nanoTime() - start) / 1000000;
                }
            }
            Arrays.sort(samples);
            return (int) samples[1];
        } catch (Exception e) {
            return -1;
        }
    }

    private static void choose(final Activity parent, NvApp app, final ComputerDetails computer,
                               final int network, int rtt, final StartCallback callback) {
        ProfilesManager mgr = ProfilesManager.getInstance();
        final List<SettingsProfile> presets = mgr.getPresetsForNetwork(network);
        final SettingsProfile def = mgr.getDefaultPresetForNetwork(network);

        // Resuming a running app on the same network: keep the previous preset so the
        // host's (virtual) display mode doesn't change underneath the running app.
        boolean resuming = computer.runningGameId != 0 && computer.runningGameId == app.getAppId();
        if (resuming && computer.uuid != null) {
            String last = parent.getSharedPreferences(LAST_PRESET_PREFS, 0).getString(computer.uuid, null);
            if (last != null) {
                String[] parts = last.split("\\|", -1);
                if (parts.length == 2 && String.valueOf(network).equals(parts[1])) {
                    SettingsProfile lastPreset = parseProfile(parts[0]);
                    if (lastPreset != null || parts[0].isEmpty()) {
                        if (lastPreset != null) {
                            Toast.makeText(parent, parent.getString(R.string.network_preset_resume_kept,
                                    lastPreset.getName()), Toast.LENGTH_SHORT).show();
                        }
                        start(parent, computer, network, lastPreset, callback);
                        return;
                    }
                }
                else if (presets.size() > 1) {
                    Toast.makeText(parent, R.string.network_preset_resume_warning, Toast.LENGTH_LONG).show();
                }
            }
        }

        if (presets.isEmpty()) {
            // No presets for this network: use the regular settings
            start(parent, computer, network, null, callback);
            return;
        }
        if (presets.size() == 1 || !isPickerEnabled(parent)) {
            start(parent, computer, network, def != null ? def : presets.get(0), callback);
            return;
        }

        // On a slow connection, recommend the lowest-bitrate preset
        SettingsProfile recommended = null;
        if (rtt > POOR_RTT_MS) {
            int lowest = Integer.MAX_VALUE;
            for (SettingsProfile p : presets) {
                int bitrate = readPresetConfig(parent, p).bitrate;
                if (bitrate < lowest) {
                    lowest = bitrate;
                    recommended = p;
                }
            }
        }
        final SettingsProfile target = recommended != null ? recommended : def;
        final int targetLabel = recommended != null && recommended != def ?
                R.string.network_preset_connect_recommended : R.string.network_preset_connect_default;

        // Build the list: presets for this network, then "no preset"
        final int count = presets.size();
        String[] names = new String[count + 1];
        for (int i = 0; i < count; i++) {
            SettingsProfile p = presets.get(i);
            StringBuilder sb = new StringBuilder();
            if (p == def) sb.append("⭐ ");
            sb.append(p.getName());
            if (p == recommended && recommended != def) {
                sb.append(" (").append(parent.getString(R.string.network_preset_recommended)).append(")");
            }
            sb.append("\n").append(describe(parent, p));
            names[i] = sb.toString();
        }
        names[count] = parent.getString(R.string.network_preset_none);

        String title = parent.getString(R.string.network_preset_picker_title, getNetworkName(parent, network));
        if (rtt >= 0) {
            title += " · " + parent.getString(R.string.network_preset_rtt, rtt);
        }

        final Handler handler = new Handler(Looper.getMainLooper());
        final boolean[] started = {false};

        AlertDialog.Builder builder = new AlertDialog.Builder(parent)
                .setTitle(title)
                .setItems(names, (dialog, which) -> {
                    if (started[0]) return;
                    started[0] = true;
                    handler.removeCallbacksAndMessages(null);
                    start(parent, computer, network, which < count ? presets.get(which) : null, callback);
                })
                .setNegativeButton(R.string.cancel, null);
        if (target != null) {
            builder.setPositiveButton(parent.getString(targetLabel, AUTO_SELECT_SECONDS),
                    (dialog, which) -> {
                        if (started[0]) return;
                        started[0] = true;
                        handler.removeCallbacksAndMessages(null);
                        start(parent, computer, network, target, callback);
                    });
        }

        final AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(d -> handler.removeCallbacksAndMessages(null));
        dialog.show();

        if (target != null) {
            final int[] remaining = {AUTO_SELECT_SECONDS};
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (started[0] || !dialog.isShowing()) {
                        return;
                    }
                    remaining[0]--;
                    Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                    if (remaining[0] <= 0) {
                        started[0] = true;
                        dialog.dismiss();
                        start(parent, computer, network, target, callback);
                        return;
                    }
                    if (positive != null) {
                        positive.setText(parent.getString(targetLabel, remaining[0]));
                    }
                    handler.postDelayed(this, 1000);
                }
            }, 1000);
        }
    }

    private static SettingsProfile parseProfile(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        try {
            return ProfilesManager.getInstance().getProfile(UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Remembers the preset used for a host, so resuming keeps the same display mode.
     */
    public static void saveLastPreset(Context context, String pcUuid, SettingsProfile preset, int network) {
        if (pcUuid == null) {
            return;
        }
        String presetId = preset != null ? preset.getUuid().toString() : "";
        SharedPreferences.Editor editor = context.getSharedPreferences(LAST_PRESET_PREFS, 0).edit();
        editor.putString(pcUuid, presetId + "|" + network).apply();
    }

    private static void start(Activity parent, ComputerDetails computer, int network,
                              SettingsProfile preset, StartCallback callback) {
        saveLastPreset(parent, computer.uuid, preset, network);

        Bundle extras = new Bundle();
        extras.putInt(Game.EXTRA_NETWORK_PROFILE, network);
        if (preset != null) {
            extras.putString(Game.EXTRA_NETWORK_PRESET, preset.getUuid().toString());
        }
        callback.start(extras);
    }
}
