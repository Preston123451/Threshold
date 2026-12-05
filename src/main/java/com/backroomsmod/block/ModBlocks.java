package com.backroomsmod.block;

import com.backroomsmod.BackroomsMod;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;

public final class ModBlocks {
    // --- Structure: unbreakable (like bedrock) so the maze can't be dug through ----------------
    public static final Block YELLOW_WALLPAPER = register("yellow_wallpaper",
            new Block(structure(MapColor.YELLOW, BlockSoundGroup.WOOD)));
    public static final Block STAINED_WALLPAPER = register("stained_wallpaper",
            new Block(structure(MapColor.YELLOW, BlockSoundGroup.WOOD)));
    public static final Block MOIST_CARPET = register("moist_carpet",
            new Block(structure(MapColor.BROWN, BlockSoundGroup.WOOL)));
    public static final Block OFFICE_CARPET = register("office_carpet",
            new Block(structure(MapColor.GRAY, BlockSoundGroup.WOOL)));
    public static final Block CEILING_TILE = register("ceiling_tile",
            new Block(structure(MapColor.WHITE_GRAY, BlockSoundGroup.STONE)));
    public static final Block FLUORESCENT_LIGHT = register("fluorescent_light",
            new FluorescentLightBlock(structure(MapColor.WHITE, BlockSoundGroup.GLASS)
                    .luminance(FluorescentLightBlock::lightLevel)
                    .ticksRandomly()));

    // --- Level 1: warehouse ---
    public static final Block CONCRETE_FLOOR = register("damp_concrete",
            new Block(structure(MapColor.STONE_GRAY, BlockSoundGroup.STONE)));
    public static final Block CONCRETE_WALL = register("concrete_wall",
            new Block(structure(MapColor.GRAY, BlockSoundGroup.STONE)));

    // --- Level 2: pipe tunnels ---
    public static final Block PIPE_WALL = register("pipe_wall",
            new Block(structure(MapColor.TERRACOTTA_BROWN, BlockSoundGroup.METAL)));
    public static final Block METAL_GRATE = register("metal_grate",
            new Block(structure(MapColor.IRON_GRAY, BlockSoundGroup.METAL)));
    public static final Block WARNING_LAMP = register("warning_lamp",
            new Block(structure(MapColor.ORANGE, BlockSoundGroup.GLASS).luminance(s -> 9)));
    public static final Block STEAM_VENT = register("steam_vent",
            new SteamVentBlock(structure(MapColor.IRON_GRAY, BlockSoundGroup.METAL)));

    // --- The Poolrooms ---
    public static final Block POOL_TILE = register("pool_tile",
            new Block(structure(MapColor.WHITE, BlockSoundGroup.STONE)));
    public static final Block POOL_LIGHT = register("pool_light",
            new Block(structure(MapColor.WHITE, BlockSoundGroup.GLASS).luminance(s -> 15)));

    // --- Level ! ---
    public static final Block EMERGENCY_LIGHT = register("emergency_light",
            new Block(structure(MapColor.RED, BlockSoundGroup.GLASS).luminance(s -> 11)));

    // --- Parking Deep ---
    public static final Block ASPHALT = register("asphalt", new Block(structure(MapColor.BLACK, BlockSoundGroup.STONE)));
    public static final Block PAINTED_ASPHALT = register("painted_asphalt", new Block(structure(MapColor.BLACK, BlockSoundGroup.STONE)));
    public static final Block SODIUM_LAMP = register("sodium_lamp",
            new Block(structure(MapColor.ORANGE, BlockSoundGroup.GLASS).luminance(s -> 12)));

    // --- Hotel Vacancy ---
    public static final Block HOTEL_CARPET = register("hotel_carpet", new Block(structure(MapColor.DARK_RED, BlockSoundGroup.WOOL)));
    public static final Block HOTEL_WALLPAPER = register("hotel_wallpaper", new Block(structure(MapColor.DARK_RED, BlockSoundGroup.WOOD)));
    public static final Block WARM_LAMP = register("warm_lamp",
            new Block(structure(MapColor.YELLOW, BlockSoundGroup.GLASS).luminance(s -> 11)));

    // --- Company ---
    public static final Block SUPPLY_TERMINAL = register("supply_terminal",
            new SupplyTerminalBlock(AbstractBlock.Settings.create().mapColor(MapColor.IRON_GRAY)
                    .strength(3.0f).sounds(BlockSoundGroup.METAL).luminance(s -> 5)));

    // --- Blue Hour / THE THRESHOLD ---
    public static final Block LOCKER = register("locker", new Block(structure(MapColor.BLUE, BlockSoundGroup.METAL)));
    public static final Block CHALKBOARD = register("chalkboard", new Block(structure(MapColor.GREEN, BlockSoundGroup.WOOD)));
    public static final Block THRESHOLD_PORTAL = register("threshold_portal",
            new ThresholdPortalBlock(AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(-1.0f, 3600000.0f)
                    .dropsNothing().noCollision().nonOpaque().luminance(s -> 15).sounds(BlockSoundGroup.AMETHYST_BLOCK)));

    // --- Mimics ---
    public static final Block MIMIC_CRATE = register("mimic_crate",
            new MimicBlocks.MimicCrate(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN)
                    .strength(2.5f).sounds(BlockSoundGroup.WOOD).dropsNothing()));
    public static final Block MIMIC_DOOR = register("mimic_door",
            new MimicBlocks.MimicDoor(structure(MapColor.IRON_GRAY, BlockSoundGroup.METAL)
                    .luminance(s -> s.get(ExitDoorBlock.HALF) == net.minecraft.block.enums.DoubleBlockHalf.UPPER ? 6 : 0)));

    // --- Between levels ---
    public static final Block EXIT_DOOR = register("exit_door",
            new ExitDoorBlock(structure(MapColor.IRON_GRAY, BlockSoundGroup.METAL)
                    .luminance(s -> s.get(ExitDoorBlock.HALF) == net.minecraft.block.enums.DoubleBlockHalf.UPPER ? 6 : 0)));

    // --- Furniture: breakable, drops itself ---------------------------------------------------
    public static final Block OFFICE_CHAIR = register("office_chair",
            new OfficeChairBlock(furniture(MapColor.BLACK, BlockSoundGroup.WOOL)));
    public static final Block OFFICE_DESK = register("office_desk",
            new FurnitureBlock(furniture(MapColor.OAK_TAN, BlockSoundGroup.WOOD),
                    new double[]{0, 14, 0, 16, 16, 16},
                    new double[]{0, 0, 1, 1.5, 14, 15},
                    new double[]{14.5, 0, 1, 16, 14, 15},
                    new double[]{1.5, 4, 14, 14.5, 14, 15}));
    public static final Block CRT_MONITOR = register("crt_monitor",
            new FurnitureBlock(furniture(MapColor.PALE_YELLOW, BlockSoundGroup.METAL).luminance(s -> 4),
                    new double[]{2, 0, 4, 14, 11, 15},
                    new double[]{4, 1, 15, 12, 9, 16}));

    // --- Containers ---------------------------------------------------------------------------
    public static final Block SUPPLY_CRATE = register("supply_crate",
            new StorageBlock(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN)
                    .instrument(NoteBlockInstrument.BASS).strength(2.5f).sounds(BlockSoundGroup.WOOD)));
    public static final Block FILING_CABINET = register("filing_cabinet",
            new StorageBlock(AbstractBlock.Settings.create().mapColor(MapColor.GRAY)
                    .strength(3.0f).requiresTool().sounds(BlockSoundGroup.METAL)));

    public static final BlockEntityType<StorageBlockEntity> STORAGE_ENTITY = Registry.register(
            Registries.BLOCK_ENTITY_TYPE, BackroomsMod.id("storage"),
            BlockEntityType.Builder.create(StorageBlockEntity::new, SUPPLY_CRATE, FILING_CABINET).build(null));

    private static AbstractBlock.Settings structure(MapColor color, BlockSoundGroup sounds) {
        return AbstractBlock.Settings.create()
                .mapColor(color)
                .sounds(sounds)
                .strength(-1.0f, 3600000.0f)
                .dropsNothing()
                .allowsSpawning((state, world, pos, type) -> false);
    }

    private static AbstractBlock.Settings furniture(MapColor color, BlockSoundGroup sounds) {
        return AbstractBlock.Settings.create().mapColor(color).sounds(sounds).strength(1.5f).nonOpaque();
    }

    private static Block register(String name, Block block) {
        var id = BackroomsMod.id(name);
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return Registry.register(Registries.BLOCK, id, block);
    }

    public static void init() {}
}
