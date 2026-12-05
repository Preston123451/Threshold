package com.backroomsmod.item;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.company.CompanyItems;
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

    public static final Item DEPLOYMENT_PAGER = register("deployment_pager",
            new CompanyItems.DeploymentPager(new Item.Settings().maxCount(1)));
    public static final Item MISSION_BRIEFING = register("mission_briefing",
            new CompanyItems.MissionBriefing(new Item.Settings().maxCount(1)));
    public static final Item PAY_CHIT = register("pay_chit", new Item(new Item.Settings()));
    public static final Item DREAMCATCHER = register("dreamcatcher", new Item(new Item.Settings().maxCount(4)));
    public static final Item CALM_PILLS = register("calm_pills", new CalmPillsItem(new Item.Settings().maxCount(16)
            .food(new FoodComponent.Builder().nutrition(0).saturationModifier(0f).alwaysEdible().snack().build())));

    public static final Item PRO_FLASHLIGHT = register("pro_flashlight", new FlashlightItem(new Item.Settings()
            .maxDamage(900).component(ModComponents.FLASHLIGHT_ON, false), 22.0, 15));
    public static final Item NOCLIP_CHARGE = register("noclip_charge",
            new CompanyItems.NoclipCharge(new Item.Settings().maxCount(8)));
    public static final Item EXTRACTION_BEACON = register("extraction_beacon",
            new CompanyItems.ExtractionBeacon(new Item.Settings().maxCount(4)));
    public static final Item GOLDEN_ALMOND_WATER = register("golden_almond_water", new AlmondWaterItem(new Item.Settings()
            .maxCount(8).food(new FoodComponent.Builder().nutrition(4).saturationModifier(0.8f).alwaysEdible().build()), 100f, 1));

    public static final Item VHS_TAPE = register("vhs_tape", new VhsTapeItem(new Item.Settings().maxCount(1)));
    public static final Item WALKIE_TALKIE = register("walkie_talkie", new WalkieTalkie(new Item.Settings().maxCount(1)));
    public static final Item TRC_LOCATOR = register("trc_locator", new Item(new Item.Settings().maxCount(1)));

    public static final Item SMILER_SPAWN_EGG = egg("smiler", ModEntities.SMILER, 0x050505, 0xf4f0d8);
    public static final Item HOUND_SPAWN_EGG = egg("hound", ModEntities.HOUND, 0x2a2622, 0x8a1010);
    public static final Item LURKER_SPAWN_EGG = egg("lurker", ModEntities.LURKER, 0x6a6a6e, 0x2a2a2e);
    public static final Item PARTY_GUEST_SPAWN_EGG = egg("party_guest", ModEntities.PARTY_GUEST, 0xf2d22c, 0x1a1a1a);
    public static final Item WANDERER_SPAWN_EGG = egg("wanderer", ModEntities.WANDERER, 0x5a4632, 0xc8b48c);
    public static final Item NIGHTMARE_SPAWN_EGG = egg("nightmare", ModEntities.NIGHTMARE, 0x120a1a, 0x9a3cff);
    public static final Item PLAYER_MIMIC_SPAWN_EGG = egg("player_mimic", ModEntities.PLAYER_MIMIC, 0x3a6ea5, 0x8a8a8a);
    public static final Item CEILING_WATCHER_SPAWN_EGG = egg("ceiling_watcher", ModEntities.CEILING_WATCHER, 0x2a2a2a, 0xc8c0a8);
    public static final Item CAMERA_MAN_SPAWN_EGG = egg("camera_man", ModEntities.CAMERA_MAN, 0x6a6a70, 0xd02020);
    public static final Item FACELING_SPAWN_EGG = egg("faceling", ModEntities.FACELING, 0xd8d0c8, 0xd8d0c8);
    public static final Item CARPET_CRAWLER_SPAWN_EGG = egg("carpet_crawler", ModEntities.CARPET_CRAWLER, 0x8a7444, 0x3a2a1a);
    public static final Item FLICKER_SPAWN_EGG = egg("flicker", ModEntities.FLICKER, 0x0a0a10, 0xf0f0d0);
    public static final Item SWIMMER_SPAWN_EGG = egg("swimmer", ModEntities.SWIMMER, 0xd8e0e8, 0x2a5a8a);
    public static final Item BELLHOP_SPAWN_EGG = egg("bellhop", ModEntities.BELLHOP, 0x8a1010, 0xd8b040);
    public static final Item LIVING_MANNEQUIN_SPAWN_EGG = egg("living_mannequin", ModEntities.LIVING_MANNEQUIN, 0xe8dcc8, 0xb8a888);
    public static final Item WANDERER_MIMIC_SPAWN_EGG = egg("wanderer_mimic", ModEntities.WANDERER_MIMIC, 0x5a4632, 0x8a1010);

    private static Item egg(String name, net.minecraft.entity.EntityType<? extends net.minecraft.entity.mob.MobEntity> type,
                            int primary, int secondary) {
        return register(name + "_spawn_egg", new SpawnEggItem(type, primary, secondary, new Item.Settings()));
    }

    public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP, BackroomsMod.id("main"),
            FabricItemGroup.builder()
                    .icon(() -> new ItemStack(DEPLOYMENT_PAGER))
                    .displayName(Text.translatable("itemGroup.backrooms"))
                    .entries((ctx, entries) -> {
                        entries.add(MISSION_BRIEFING);
                        entries.add(DEPLOYMENT_PAGER);
                        entries.add(PAY_CHIT);
                        entries.add(ModBlocks.SUPPLY_TERMINAL);
                        entries.add(DREAMCATCHER);
                        entries.add(CALM_PILLS);
                        entries.add(ALMOND_WATER);
                        entries.add(FLASHLIGHT);
                        entries.add(PRO_FLASHLIGHT);
                        entries.add(NOCLIP_CHARGE);
                        entries.add(EXTRACTION_BEACON);
                        entries.add(GOLDEN_ALMOND_WATER);
                        entries.add(BATTERY);
                        entries.add(TORN_NOTE);
                        entries.add(STALKER_SPAWN_EGG);
                        entries.add(HOLLOW_SPAWN_EGG);
                        entries.add(SMILER_SPAWN_EGG);
                        entries.add(HOUND_SPAWN_EGG);
                        entries.add(LURKER_SPAWN_EGG);
                        entries.add(PARTY_GUEST_SPAWN_EGG);
                        entries.add(WANDERER_SPAWN_EGG);
                        entries.add(NIGHTMARE_SPAWN_EGG);
                        entries.add(PLAYER_MIMIC_SPAWN_EGG);
                        entries.add(WANDERER_MIMIC_SPAWN_EGG);
                        entries.add(CEILING_WATCHER_SPAWN_EGG);
                        entries.add(CAMERA_MAN_SPAWN_EGG);
                        entries.add(FACELING_SPAWN_EGG);
                        entries.add(VHS_TAPE);
                        entries.add(TRC_LOCATOR);
                        entries.add(WALKIE_TALKIE);
                        entries.add(CARPET_CRAWLER_SPAWN_EGG);
                        entries.add(FLICKER_SPAWN_EGG);
                        entries.add(SWIMMER_SPAWN_EGG);
                        entries.add(BELLHOP_SPAWN_EGG);
                        entries.add(LIVING_MANNEQUIN_SPAWN_EGG);
                        entries.add(ModBlocks.MIMIC_CRATE);
                        entries.add(ModBlocks.MIMIC_DOOR);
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
                        entries.add(ModBlocks.LOCKER);
                        entries.add(ModBlocks.CHALKBOARD);
                        entries.add(ModBlocks.ASPHALT);
                        entries.add(ModBlocks.PAINTED_ASPHALT);
                        entries.add(ModBlocks.SODIUM_LAMP);
                        entries.add(ModBlocks.HOTEL_CARPET);
                        entries.add(ModBlocks.HOTEL_WALLPAPER);
                        entries.add(ModBlocks.WARM_LAMP);
                    })
                    .build());

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, BackroomsMod.id(name), item);
    }

    public static void init() {}
}
