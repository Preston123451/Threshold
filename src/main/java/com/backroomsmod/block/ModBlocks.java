package com.backroomsmod.block;

import com.backroomsmod.BackroomsMod;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;

public final class ModBlocks {
    // Backrooms structure blocks are unbreakable (like bedrock) so the maze can't be dug through.
    public static final Block YELLOW_WALLPAPER = register("yellow_wallpaper",
            new Block(structure(MapColor.YELLOW, BlockSoundGroup.WOOD)));
    public static final Block STAINED_WALLPAPER = register("stained_wallpaper",
            new Block(structure(MapColor.YELLOW, BlockSoundGroup.WOOD)));
    public static final Block MOIST_CARPET = register("moist_carpet",
            new Block(structure(MapColor.BROWN, BlockSoundGroup.WOOL)));
    public static final Block CEILING_TILE = register("ceiling_tile",
            new Block(structure(MapColor.WHITE_GRAY, BlockSoundGroup.STONE)));
    public static final Block FLUORESCENT_LIGHT = register("fluorescent_light",
            new FluorescentLightBlock(structure(MapColor.WHITE, BlockSoundGroup.GLASS)
                    .luminance(FluorescentLightBlock::lightLevel)
                    .ticksRandomly()));

    private static AbstractBlock.Settings structure(MapColor color, BlockSoundGroup sounds) {
        return AbstractBlock.Settings.create()
                .mapColor(color)
                .sounds(sounds)
                .strength(-1.0f, 3600000.0f)
                .dropsNothing()
                .allowsSpawning((state, world, pos, type) -> false);
    }

    private static Block register(String name, Block block) {
        var id = BackroomsMod.id(name);
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return Registry.register(Registries.BLOCK, id, block);
    }

    public static void init() {}
}
