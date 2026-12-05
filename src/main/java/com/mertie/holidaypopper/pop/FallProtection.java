package com.mertie.holidaypopper.pop;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

// Tracks which players are protected from fall damage after being launched by a pop
public final class FallProtection {
    public static final long MAXIMUM_MILLIS = 10_000;
    public static final long LANDING_TAIL_MILLIS = 500;
    public static final long TAKEOFF_LIMIT_MILLIS = 1_000;

    private static final long NOT_LANDED = -1;

    private record Flight(long launchedAtMillis, boolean airborne, long landedAtMillis) {
    }

    private final LongSupplier clockMillis;
    private final Map<UUID, Flight> flights = new ConcurrentHashMap<>();

    public FallProtection(LongSupplier clockMillis) {
        this.clockMillis = clockMillis;
    }

    public void protect(UUID player) {
        flights.put(player, new Flight(clockMillis.getAsLong(), false, NOT_LANDED));
    }

    public void observe(UUID player, boolean onGround) {
        long now = clockMillis.getAsLong();
        flights.computeIfPresent(player, (key, flight) -> {
            if (flight.landedAtMillis() != NOT_LANDED) {
                return flight;
            }
            if (!onGround) {
                return new Flight(flight.launchedAtMillis(), true, NOT_LANDED);
            }
            if (flight.airborne()) {
                return new Flight(flight.launchedAtMillis(), true, now);
            }
            return flight;
        });
    }

    public boolean isProtected(UUID player) {
        Flight flight = flights.get(player);
        if (flight == null) {
            return false;
        }
        long now = clockMillis.getAsLong();
        boolean pastTimeLimit = now - flight.launchedAtMillis() >= MAXIMUM_MILLIS;
        boolean pastLandingTail = flight.landedAtMillis() != NOT_LANDED
            && now - flight.landedAtMillis() >= LANDING_TAIL_MILLIS;
        boolean neverTookOff = !flight.airborne() && now - flight.launchedAtMillis() >= TAKEOFF_LIMIT_MILLIS;
        if (pastTimeLimit || pastLandingTail || neverTookOff) {
            flights.remove(player);
            return false;
        }
        return true;
    }

    public void forget(UUID player) {
        flights.remove(player);
    }
}
