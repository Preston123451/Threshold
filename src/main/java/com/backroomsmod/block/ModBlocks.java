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
