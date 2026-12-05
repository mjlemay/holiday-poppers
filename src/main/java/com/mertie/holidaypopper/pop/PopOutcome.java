package com.mertie.holidaypopper.pop;

import java.util.Random;

/** Decides which of the two players a pop launches. */
public final class PopOutcome {

    public enum Launched {
        OFFERING_PLAYER,
        POPPING_PLAYER
    }

    private PopOutcome() {
    }

    public static Launched pick(Random random) {
        return random.nextBoolean() ? Launched.OFFERING_PLAYER : Launched.POPPING_PLAYER;
    }
}
