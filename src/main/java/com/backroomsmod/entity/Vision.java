package com.backroomsmod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public final class Vision {
    /** True if the player is looking roughly at the entity (dot of look vs. direction) with line of sight. */
    public static boolean isLookingAt(PlayerEntity player, Entity entity, double minDot, double maxDistance) {
        if (player.squaredDistanceTo(entity) > maxDistance * maxDistance) return false;
        Vec3d to = entity.getPos().add(0, entity.getHeight() * 0.6, 0).subtract(player.getEyePos());
        double len = to.length();
        if (len < 0.01) return true;
        return player.getRotationVec(1f).dotProduct(to.multiply(1 / len)) > minDot && player.canSee(entity);
    }

    private Vision() {}
}
