package ru.antag0nis1.peakbans.core;

import java.util.UUID;

public class Punishment {
    
    private final int id;
    private final UUID targetUuid;
    private final PunishmentType type;
    private final String reason;
    private final UUID adminUuid;
    private final long timestamp;
    private final long expires;
    private boolean active;

    public Punishment(int id, UUID targetUuid, PunishmentType type, String reason, UUID adminUuid, long timestamp, long expires, boolean active) {
        this.id = id;
        this.targetUuid = targetUuid;
        this.type = type;
        this.reason = reason;
        this.adminUuid = adminUuid;
        this.timestamp = timestamp;
        this.expires = expires;
        this.active = active;
    }

    public int getId() {
        return id;
    }

    public UUID getTargetUuid() {
        return targetUuid;
    }

    public PunishmentType getType() {
        return type;
    }

    public String getReason() {
        return reason;
    }

    public UUID getAdminUuid() {
        return adminUuid;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public long getExpires() {
        return expires;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean hasExpired() {
        return expires != -1 && System.currentTimeMillis() >= expires;
    }
}
