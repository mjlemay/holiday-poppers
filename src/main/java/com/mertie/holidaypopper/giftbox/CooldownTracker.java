package com.mertie.holidaypopper.giftbox;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** Remembers when each player may next take a popper from a gift box. Kept in memory only. */
public final class CooldownTracker {

    private final long cooldownMillis;
    private final LongSupplier clockMillis;
    private final Map<UUID, Long> readyAtMillis = new ConcurrentHashMap<>();

    /**
     * @param cooldownMillis how long a player waits between uses
     * @param clockMillis the current time in milliseconds; injectable for tests
     */
    public CooldownTracker(long cooldownMillis, LongSupplier clockMillis) {
        this.cooldownMillis = cooldownMillis;
        this.clockMillis = clockMillis;
    }

    /**
     * Records a use if the player is off cooldown.
     *
     * @return true when the use is allowed and the cooldown has started, false when still waiting
     */
    public boolean tryUse(UUID player) {
        long now = clockMillis.getAsLong();
        boolean[] allowed = {false};
        readyAtMillis.compute(player, (key, readyAt) -> {
            if (readyAt != null && now < readyAt) {
                return readyAt;
            }
            allowed[0] = true;
            return now + cooldownMillis;
        });
        return allowed[0];
    }

    /** Milliseconds until the player may use a gift box again, or zero when ready. */
    public long remainingMillis(UUID player) {
        Long readyAt = readyAtMillis.get(player);
        if (readyAt == null) {
            return 0;
        }
        return Math.max(0, readyAt - clockMillis.getAsLong());
    }

    /** Drops the player's cooldown, for example when they disconnect. */
    public void forget(UUID player) {
        readyAtMillis.remove(player);
    }
}
