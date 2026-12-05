package com.backroomsmod.block;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.SimpleMerchant;
import net.minecraft.village.TradeOfferList;
import net.minecraft.world.World;

import java.util.OptionalInt;

/** TRC Supply Terminal: spend the pay chits you earn on deployments. */
public class SupplyTerminalBlock extends FurnitureBlock {
    public SupplyTerminalBlock(Settings settings) {
        super(settings, new double[]{1, 0, 1, 15, 16, 15});
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient) {
            SimpleMerchant merchant = new SimpleMerchant(player);
            int rank = player instanceof net.minecraft.server.network.ServerPlayerEntity sp ? com.backroomsmod.company.Ranks.rank(sp) : 0;
            TradeOfferList list = com.backroomsmod.company.Ranks.offers(rank);
            merchant.setOffersFromServer(list);
            OptionalInt syncId = player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (id, inventory, p) -> new MerchantScreenHandler(id, inventory, merchant),
                    Text.translatable("container.backrooms.supply_terminal",
                            Text.translatable(com.backroomsmod.company.Ranks.titleKey(rank)))));
            if (syncId.isPresent()) {
                player.sendTradeOffers(syncId.getAsInt(), list, 0, 0, false, false);
            }
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), SoundCategory.BLOCKS, 0.6f, 1.6f);
        }
        return ActionResult.success(world.isClient);
    }
}
