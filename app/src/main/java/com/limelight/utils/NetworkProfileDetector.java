package com.limelight.utils;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.IpPrefix;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;

import androidx.preference.PreferenceManager;

import com.limelight.LimeLog;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Classifies the current connection to the host as LAN, WAN or mobile data so that
 * per-network stream presets (bitrate / FPS) can be chosen before the stream starts.
 */
public class NetworkProfileDetector {
    public static final int PROFILE_LOCAL = 0;   // LAN
    public static final int PROFILE_REMOTE = 1;  // WAN / VPN (not metered)
    public static final int PROFILE_METERED = 2; // Mobile data / metered network

    private static final long DNS_TIMEOUT_MS = 2000;

    public static final String HOME_WIFI_PREF_STRING = "edit_home_wifi_ssids";

    /**
     * SSID of the connected Wi-Fi network, or null if unknown. Reading the SSID requires
     * the location permission (and location services) on Android 8.1+.
     */
    @SuppressWarnings("deprecation")
    public static String getCurrentSsid(Context context) {
        try {
            WifiManager wifiMgr = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiMgr == null) {
                return null;
            }
            WifiInfo info = wifiMgr.getConnectionInfo();
            if (info == null) {
                return null;
            }
            String ssid = info.getSSID();
            if (ssid == null) {
                return null;
            }
            if (ssid.length() >= 2 && ssid.startsWith("\"") && ssid.endsWith("\"")) {
                ssid = ssid.substring(1, ssid.length() - 1);
            }
            if (ssid.isEmpty() || ssid.equals(WifiManager.UNKNOWN_SSID) || ssid.equals("<unknown ssid>")) {
                return null;
            }
            return ssid;
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean isOnHomeWifi(Context context) {
        String list = PreferenceManager.getDefaultSharedPreferences(context).getString(HOME_WIFI_PREF_STRING, "");
        if (list == null || list.trim().isEmpty()) {
            return false;
        }
        String ssid = getCurrentSsid(context);
        if (ssid == null) {
            return false;
        }
        for (String entry : list.split("[,\n]")) {
            if (entry.trim().equals(ssid)) {
                return true;
            }
        }
        return false;
    }

    public static int detect(Context context, String host) {
        ConnectivityManager connMgr = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        Network activeNetwork = null;
        NetworkCapabilities netCaps = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            activeNetwork = connMgr.getActiveNetwork();
            if (activeNetwork != null) {
                netCaps = connMgr.getNetworkCapabilities(activeNetwork);
            }
        }

        // Mobile data (or any metered network) always uses the metered preset
        if (connMgr.isActiveNetworkMetered() ||
                (netCaps != null && netCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))) {
            return PROFILE_METERED;
        }

        // Registered home Wi-Fi is always LAN, even with a VPN (e.g. Tailscale) running
        if (isOnHomeWifi(context)) {
            return PROFILE_LOCAL;
        }

        // VPNs are treated as remote connections (same as NvConnection)
        if (NetHelper.isActiveNetworkVpn(context)) {
            return PROFILE_REMOTE;
        }

        InetAddress address = resolve(host);
        if (address == null) {
            // Unknown address: assume WAN to be safe
            return PROFILE_REMOTE;
        }

        if (activeNetwork != null) {
            LinkProperties linkProperties = connMgr.getLinkProperties(activeNetwork);
            if (linkProperties != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    IpPrefix nat64Prefix = linkProperties.getNat64Prefix();
                    if (nat64Prefix != null && nat64Prefix.contains(address)) {
                        return PROFILE_REMOTE;
                    }
                }

                for (RouteInfo route : linkProperties.getRoutes()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && route.getType() != RouteInfo.RTN_UNICAST) {
                        continue;
                    }
                    if (route.matches(address)) {
                        boolean onLink;
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            onLink = !route.hasGateway();
                        }
                        else {
                            InetAddress gateway = route.getGateway();
                            onLink = gateway == null || gateway.isAnyLocalAddress();
                        }
                        if (onLink) {
                            return PROFILE_LOCAL;
                        }
                        break;
                    }
                }
            }
        }

        return isPrivateAddress(address) ? PROFILE_LOCAL : PROFILE_REMOTE;
    }

    private static InetAddress resolve(final String host) {
        if (host == null || host.isEmpty()) {
            return null;
        }

        // Strip IPv6 brackets if present
        final String name = host.startsWith("[") && host.endsWith("]") ?
                host.substring(1, host.length() - 1) : host;

        // DNS lookups are not allowed on the main thread, so do it on a worker with a timeout
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<InetAddress> future = executor.submit(new Callable<InetAddress>() {
                @Override
                public InetAddress call() throws Exception {
                    return InetAddress.getByName(name);
                }
            });
            return future.get(DNS_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            LimeLog.warning("Network profile: unable to resolve " + name + ": " + e);
            return null;
        } finally {
            executor.shutdownNow();
        }
    }

    private static boolean isPrivateAddress(InetAddress address) {
        if (address.isSiteLocalAddress() || address.isLinkLocalAddress() || address.isLoopbackAddress()) {
            return true;
        }
        // IPv6 Unique Local Addresses (fc00::/7)
        return address instanceof Inet6Address && (address.getAddress()[0] & 0xFE) == 0xFC;
    }
}
