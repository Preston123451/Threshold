package com.backroomsmod.block;

import com.backroomsmod.block.FurnitureBlock;
import com.backroomsmod.item.ModItems;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.SimpleMerchant;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.World;

import java.util.OptionalInt;

/** TRC Supply Terminal: spend the pay chits you earn on deployments. */
public class SupplyTerminalBlock extends FurnitureBlock {
    public SupplyTerminalBlock(Settings settings) {
        super(settings, new double[]{1, 0, 1, 15, 16, 15});
    }

    private static TradeOfferList offers() {
        TradeOfferList list = new TradeOfferList();
        list.add(offer(1, new ItemStack(ModItems.ALMOND_WATER, 2)));
        list.add(offer(1, new ItemStack(ModItems.BATTERY, 2)));
        list.add(offer(4, new ItemStack(ModItems.FLASHLIGHT)));
        list.add(offer(5, new ItemStack(ModItems.DREAMCATCHER)));
        list.add(offer(3, new ItemStack(ModItems.CALM_PILLS, 2)));
        list.add(offer(8, new ItemStack(net.minecraft.item.Items.IRON_SWORD)));
        list.add(offer(2, new ItemStack(net.minecraft.item.Items.COOKED_BEEF, 6)));
        return list;
    }

    private static TradeOffer offer(int chits, ItemStack sell) {
        return new TradeOffer(new TradedItem(ModItems.PAY_CHIT, chits), sell, 99999, 0, 0f);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient) {
            SimpleMerchant merchant = new SimpleMerchant(player);
            TradeOfferList list = offers();
            merchant.setOffersFromServer(list);
            OptionalInt syncId = player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (id, inventory, p) -> new MerchantScreenHandler(id, inventory, merchant),
                    Text.translatable("container.backrooms.supply_terminal")));
            if (syncId.isPresent()) {
                player.sendTradeOffers(syncId.getAsInt(), list, 0, 0, false, false);
            }
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), SoundCategory.BLOCKS, 0.6f, 1.6f);
        }
        return ActionResult.success(world.isClient);
    }
}
