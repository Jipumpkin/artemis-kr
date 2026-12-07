package com.limelight.profiles;

import java.util.Map;
import java.util.UUID;

public class SettingsProfile {
    private UUID uuid;
    private String name;
    private long createdUtc;
    private long modifiedUtc;
    private Map<String, Object> options;

    // Per-network preset tags (bit = 1 << NetworkProfileDetector.PROFILE_*)
    private int networkMask;
    // Networks for which this profile is the default preset
    private int defaultNetworkMask;

    private transient boolean isActive;

    public SettingsProfile(UUID uuid, String name, long createdUtc, long modifiedUtc, Map<String, Object> options) {
        this.uuid = uuid;
        this.name = name;
        this.createdUtc = createdUtc;
        this.modifiedUtc = modifiedUtc;
        this.options = options;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public long getCreatedUtc() {
        return createdUtc;
    }

    public long getModifiedUtc() {
        return modifiedUtc;
    }

    public void setModifiedUtc(long modifiedUtc) {
        this.modifiedUtc = modifiedUtc;
    }

    public Map<String, Object> getOptions() {
        return options;
    }

    public void setOptions(Map<String, Object> options) {
        this.options = options;
    }

    public int getNetworkMask() {
        return networkMask;
    }

    public void setNetworkMask(int networkMask) {
        this.networkMask = networkMask;
    }

    public int getDefaultNetworkMask() {
        return defaultNetworkMask;
    }

    public void setDefaultNetworkMask(int defaultNetworkMask) {
        this.defaultNetworkMask = defaultNetworkMask;
    }

    public boolean isForNetwork(int networkProfile) {
        return (networkMask & (1 << networkProfile)) != 0;
    }

    public boolean isDefaultForNetwork(int networkProfile) {
        return (defaultNetworkMask & (1 << networkProfile)) != 0;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }
}