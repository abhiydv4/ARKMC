package com.abhiydv.arkmc.dragon.fire;

import java.util.UUID;

/** Pure distance policy for protected Fire Dragon nest territory. */
public final class FireDragonNestProtection {
    private FireDragonNestProtection() {}

    public static boolean isProtected(UUID nestWorld, double nestX, double nestY, double nestZ,
                                      double radius, UUID blockWorld, double blockX, double blockY, double blockZ) {
        if (nestWorld == null || blockWorld == null || !nestWorld.equals(blockWorld)) return false;
        if (!Double.isFinite(nestX) || !Double.isFinite(nestY) || !Double.isFinite(nestZ)
                || !Double.isFinite(blockX) || !Double.isFinite(blockY) || !Double.isFinite(blockZ)
                || !Double.isFinite(radius) || radius <= 0.0) return false;
        double dx = blockX - nestX;
        double dy = blockY - nestY;
        double dz = blockZ - nestZ;
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }
}
