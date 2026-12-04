package com.backroomsmod.entity;

import com.backroomsmod.item.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.World;

/**
 * The Wanderer: a hooded survivor who's been down here a long time. Friendly. Trades
 * supplies for the junk you pick up along the way.
 */
public class WandererEntity extends WanderingTraderEntity {
    public WandererEntity(EntityType<? extends WanderingTraderEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected void fillRecipes() {
        TradeOfferList offers = getOffers();
        offers.add(new TradeOffer(new TradedItem(ModItems.TORN_NOTE, 2), new ItemStack(ModItems.ALMOND_WATER), 12, 1, 0.05f));
        offers.add(new TradeOffer(new TradedItem(Items.IRON_NUGGET, 6), new ItemStack(ModItems.BATTERY), 12, 1, 0.05f));
        offers.add(new TradeOffer(new TradedItem(Items.PAPER, 8), new ItemStack(ModItems.BATTERY), 12, 1, 0.05f));
        offers.add(new TradeOffer(new TradedItem(Items.BREAD, 2), new ItemStack(ModItems.ALMOND_WATER), 12, 1, 0.05f));
        offers.add(new TradeOffer(new TradedItem(ModItems.ALMOND_WATER, 3), new ItemStack(ModItems.FLASHLIGHT), 3, 1, 0.05f));
        offers.add(new TradeOffer(new TradedItem(ModItems.PAY_CHIT, 3), new ItemStack(ModItems.DREAMCATCHER), 3, 1, 0.05f));
    }
}
