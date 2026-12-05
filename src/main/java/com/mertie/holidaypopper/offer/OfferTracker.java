package com.mertie.holidaypopper.offer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class OfferTracker {
    public enum Transition { NONE, STARTED, ENDED }
    private enum State { OFFERING, SPENT }
    private final Map<UUID, State> states = new ConcurrentHashMap<>();

    // Watch for a popper bewing held out by the player
    public Transition observe(UUID player, boolean holding) {
        if (holding) {
            return states.putIfAbsent(player, State.OFFERING) == null ? Transition.STARTED : Transition.NONE;
        }
        return states.remove(player) == State.OFFERING ? Transition.ENDED : Transition.NONE;
    }

    public boolean isOffering(UUID player) {
        return states.get(player) == State.OFFERING;
    }

    // Marks the player's live offer as popped
    public boolean consume(UUID player) {
        return states.replace(player, State.OFFERING, State.SPENT);
    }

    // disconnects the player and forgets their offer state
    public void forget(UUID player) {
        states.remove(player);
    }
}