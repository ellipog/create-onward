package com.zurrtum.create.catnip.math;

/**
 * Clamping that accepts a minimum above the maximum, which Math.clamp throws on. The maximum wins unless the value is
 * below the minimum. Callers rely on this, for example to clamp an index into an empty list.
 */
public final class Clamp {
    private Clamp() {
    }

    public static int clamp(int value, int min, int max) {
        return value < min ? min : Math.min(value, max);
    }

    public static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }
}
