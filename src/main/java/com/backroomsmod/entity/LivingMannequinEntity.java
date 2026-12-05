package com.backroomsmod.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Living Mannequin: one of the mall's mannequins. Smooth, faceless, perfectly still while you
 * watch. A little closer every time you look back. No footsteps — ever.
 */
public class LivingMannequinEntity extends StalkerEntity {
    public LivingMannequinEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createMannequinAttributes() {
        return StalkerEntity.createAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    public boolean isInvulnerableTo(net.minecraft.entity.damage.DamageSource source) {
        return false; // unlike the Stalker, a mannequin can be broken
    }

    @Override
    public float sanityDrain() {
        return 0.5f;
    }
}
