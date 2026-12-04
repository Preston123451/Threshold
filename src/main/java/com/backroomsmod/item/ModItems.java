package com.backroomsmod.item;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.block.ModBlocks;
import com.backroomsmod.entity.ModEntities;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

public final class ModItems {
    public static final Item ALMOND_WATER = register("almond_water", new AlmondWaterItem(new Item.Settings()
            .maxCount(16)
            .recipeRemainder(Items.GLASS_BOTTLE)
            .food(new FoodComponent.Builder().nutrition(2).saturationModifier(0.4f).alwaysEdible().build())));

    /** Battery life = durability: 300 seconds (5 minutes) of light per charge. */
    public static final Item FLASHLIGHT = register("flashlight", new FlashlightItem(new Item.Settings()
            .maxDamage(300)
            .component(ModComponents.FLASHLIGHT_ON, false)));

    public static final Item BATTERY = register("battery", new BatteryItem(new Item.Settings().maxCount(16)));

    public static final Item TORN_NOTE = register("torn_note", new TornNoteItem(new Item.Settings().maxCount(16)));

    public static final Item STALKER_SPAWN_EGG = register("stalker_spawn_egg",
            new SpawnEggItem(ModEntities.STALKER, 0x0d0d0d, 0xe8e2c8, new Item.Settings()));

    public static final Item HOLLOW_SPAWN_EGG = register("hollow_spawn_egg",
            new SpawnEggItem(ModEntities.HOLLOW, 0xd8d4cc, 0x8a1010, new Item.Settings()));

    public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP, BackroomsMod.id("main"),
            FabricItemGroup.builder()
                    .icon(() -> new ItemStack(ALMOND_WATER))
                    .displayName(Text.translatable("itemGroup.backrooms"))
                    .entries((ctx, entries) -> {
                        entries.add(ALMOND_WATER);
                        entries.add(FLASHLIGHT);
                        entries.add(BATTERY);
                        entries.add(TORN_NOTE);
                        entries.add(STALKER_SPAWN_EGG);
                        entries.add(HOLLOW_SPAWN_EGG);
                        entries.add(ModBlocks.SUPPLY_CRATE);
                        entries.add(ModBlocks.FILING_CABINET);
                        entries.add(ModBlocks.OFFICE_DESK);
                        entries.add(ModBlocks.OFFICE_CHAIR);
                        entries.add(ModBlocks.CRT_MONITOR);
                        entries.add(ModBlocks.YELLOW_WALLPAPER);
                        entries.add(ModBlocks.STAINED_WALLPAPER);
                        entries.add(ModBlocks.MOIST_CARPET);
                        entries.add(ModBlocks.OFFICE_CARPET);
                        entries.add(ModBlocks.CEILING_TILE);
                        entries.add(ModBlocks.FLUORESCENT_LIGHT);
                        entries.add(ModBlocks.EXIT_DOOR);
                        entries.add(ModBlocks.CONCRETE_FLOOR);
                        entries.add(ModBlocks.CONCRETE_WALL);
                        entries.add(ModBlocks.PIPE_WALL);
                        entries.add(ModBlocks.METAL_GRATE);
                        entries.add(ModBlocks.WARNING_LAMP);
                        entries.add(ModBlocks.STEAM_VENT);
                        entries.add(ModBlocks.POOL_TILE);
                        entries.add(ModBlocks.POOL_LIGHT);
                        entries.add(ModBlocks.EMERGENCY_LIGHT);
                    })
                    .build());

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, BackroomsMod.id(name), item);
    }

    public static void init() {}
}
