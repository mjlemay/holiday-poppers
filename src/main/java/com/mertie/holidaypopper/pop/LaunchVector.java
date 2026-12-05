package com.mertie.holidaypopper.pop;

import org.joml.Vector3d;

import java.util.Random;

/** Computes the velocity given to the player a pop launches. */
public final class LaunchVector {

    public static final double HORIZONTAL_SPEED = 18.0;
    public static final double VERTICAL_SPEED = 14.0;
    private static final double SAME_SPOT_DISTANCE = 1e-3;

    private LaunchVector() {
    }

    public static Vector3d compute(Vector3d otherPosition, Vector3d launchedPosition, Random random) {
        double directionX = launchedPosition.x - otherPosition.x;
        double directionZ = launchedPosition.z - otherPosition.z;
        double horizontalDistance = Math.sqrt(directionX * directionX + directionZ * directionZ);
        if (horizontalDistance < SAME_SPOT_DISTANCE) {
            double angle = random.nextDouble() * Math.PI * 2;
            directionX = Math.cos(angle);
            directionZ = Math.sin(angle);
            horizontalDistance = 1.0;
        }
        return new Vector3d(
            directionX / horizontalDistance * HORIZONTAL_SPEED,
            VERTICAL_SPEED,
            directionZ / horizontalDistance * HORIZONTAL_SPEED);
    }
}
