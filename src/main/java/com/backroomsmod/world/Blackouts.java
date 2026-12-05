package com.backroomsmod.world;

import com.backroomsmod.block.FluorescentLightBlock;
import com.backroomsmod.block.ModBlocks;
import com.backroomsmod.entity.ModEntities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

/**
 * Blackouts: every so often the power dies around a player. Every fluorescent light nearby
 * goes dark for 10-20 seconds — and something that likes the dark comes to look.
 */
public final class Blackouts {
    private static final EnumSet<BackroomsLevel> LIT = EnumSet.of(BackroomsLevel.LEVEL0, BackroomsLevel.LEVEL1,
            BackroomsLevel.HOTEL, BackroomsLevel.SCHOOL, BackroomsLevel.MALL, BackroomsLevel.OFFICE);

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(Blackouts::tick);
    }

    private static void tick(ServerWorld world) {
        if (world.getTime() % 1200 != 600) return;
        BackroomsLevel level = BackroomsLevel.of(world);
        if (level == null || !LIT.contains(level) || !world.getGameRules().getBoolean(ThresholdRules.BLACKOUTS)) return;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || player.isCreative()) continue;
            if (world.random.nextFloat() > (ThresholdRules.hardcore(world) ? 0.35f : 0.2f)) continue;
            blackout(world, player);
        }
    }

    public static void blackout(ServerWorld world, ServerPlayerEntity player) {
        BlockPos center = player.getBlockPos();
        int top = world.getTopY();
        for (BlockPos pos : BlockPos.iterate(center.add(-20, 0, -20).withY(0), center.add(20, 0, 20).withY(Math.min(top - 1, 20)))) {
            BlockState state = world.getBlockState(pos);
            if (state.isOf(ModBlocks.FLUORESCENT_LIGHT) && state.get(FluorescentLightBlock.LIT) && !state.get(FluorescentLightBlock.BROKEN)) {
                world.setBlockState(pos, state.with(FluorescentLightBlock.LIT, false), 3);
                world.scheduleBlockTick(pos.toImmutable(), ModBlocks.FLUORESCENT_LIGHT, 200 + world.random.nextInt(200));
            }
        }
        world.playSound(null, center, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.AMBIENT, 1.5f, 0.5f);
        player.sendMessage(Text.translatable("message.threshold.blackout").formatted(Formatting.DARK_GRAY, Formatting.ITALIC), true);
        if (world.random.nextBoolean()) {
            var smiler = (world.random.nextBoolean() ? ModEntities.SMILER : ModEntities.FLICKER).create(world);
            if (smiler != null) {
                Vec3d behind = player.getPos().subtract(player.getRotationVec(1f).multiply(1, 0, 1).normalize().multiply(12));
                smiler.refreshPositionAndAngles(behind.x, player.getEyeY(), behind.z, 0f, 0f);
                world.spawnEntity(smiler);
            }
        }
    }

    private Blackouts() {}
}
