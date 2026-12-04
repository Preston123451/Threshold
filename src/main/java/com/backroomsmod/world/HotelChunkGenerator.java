package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.FurnitureBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.block.enums.DoorHinge;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Hotel Vacancy: endless carpeted hotel corridors lit by warm lamps. Rows of identical rooms,
 * every one dark, beds still made. Some doors open onto rooms. Some open onto other levels.
 *
 * Every 10 blocks along z: a 3-wide corridor (lz 0-2), then a row of rooms (lz 3-9): front
 * wall at lz 3 with doors, rooms at lz 4-8, back wall at lz 9. Rooms are 5 wide (walls every 6 x).
 */
public class HotelChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<HotelChunkGenerator> CODEC = codecFor(HotelChunkGenerator::new);
    public static final RegistryKey<LootTable> ROOM_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, BackroomsMod.id("chests/hotel_room"));

    public static final int FLOOR_Y = 1;
    public static final int CEILING_Y = 6;
    private static final long SEED = 0x484F54454CL;

    public HotelChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static boolean isCorridor(int x, int z) {
        int lz = Math.floorMod(z, 10);
        return lz <= 2 || Math.floorMod(x, 30) <= 2; // plus a cross corridor every 30 x
    }

    private static boolean isWall(int x, int z) {
        if (isCorridor(x, z)) return false;
        int lz = Math.floorMod(z, 10), lx = Math.floorMod(x, 6);
        return lz == 3 || lz == 9 || lx == 0;
    }

    private static int roomX(int x) {
        return Math.floorDiv(x, 6);
    }

    private static int roomRow(int z) {
        return Math.floorDiv(z, 10);
    }

    /** Door kind for the room behind this front-wall block: 0 none, 1 hotel door, 2 exit door. */
    private static int door(int x, int z) {
        if (Math.floorMod(z, 10) != 3 || Math.floorMod(x, 6) != 3 || isCorridor(x, z)) return 0;
        double v = r(roomX(x), roomRow(z), 1);
        return v < 0.12 ? 2 : v < 0.85 ? 1 : 0;
    }

    public static boolean isWalkable(int x, int z) {
        return isCorridor(x, z);
    }

    @Override
    protected int worldHeight() {
        return 16;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        if (y == 0 || y == CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 1) return Blocks.AIR.getDefaultState();
        if (y == CEILING_Y) {
            boolean lamp = Math.floorMod(z, 10) == 1 && Math.floorMod(x, 7) == 3
                    && r(Math.floorDiv(x, 7), roomRow(z), 2) < 0.8;
            return (lamp ? ModBlocks.WARM_LAMP : ModBlocks.CEILING_TILE).getDefaultState();
        }
        if (y == FLOOR_Y) return ModBlocks.HOTEL_CARPET.getDefaultState();
        if (isWall(x, z)) {
            int door = door(x, z);
            if (door > 0 && (y == 2 || y == 3)) {
                DoubleBlockHalf half = y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER;
                if (door == 2) return ModBlocks.EXIT_DOOR.getDefaultState().with(ExitDoorBlock.HALF, half);
                return Blocks.DARK_OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                        .with(DoorBlock.HALF, half).with(DoorBlock.HINGE, DoorHinge.LEFT);
            }
            return ModBlocks.HOTEL_WALLPAPER.getDefaultState();
        }
        return Blocks.AIR.getDefaultState();
    }

    @Override
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {
        // Room interiors: x 1-5 of each 6, z 4-8 of each 10. Decorate rooms whose bed spot is in this chunk.
        for (int rx = Math.floorDiv(startX, 6); rx <= Math.floorDiv(startX + 15, 6); rx++) {
            for (int row = Math.floorDiv(startZ, 10); row <= Math.floorDiv(startZ + 15, 10); row++) {
                int ox = rx * 6, oz = row * 10;
                if (isCorridor(ox + 1, oz + 5) || isCorridor(ox + 5, oz + 5)) continue;
                BlockPos head = new BlockPos(ox + 2, FLOOR_Y + 1, oz + 8);
                BlockPos foot = head.north();
                if (!inChunk(head, startX, startZ) || !inChunk(foot, startX, startZ)) continue;
                if (random.nextFloat() < 0.75f) { // bed against the back wall, head to the south
                    BlockState bed = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.SOUTH);
                    world.setBlockState(foot, bed.with(BedBlock.PART, BedPart.FOOT), 2);
                    world.setBlockState(head, bed.with(BedBlock.PART, BedPart.HEAD), 2);
                }
                BlockPos side = new BlockPos(ox + 4, FLOOR_Y + 1, oz + 8);
                if (inChunk(side, startX, startZ)) {
                    float v = random.nextFloat();
                    if (v < 0.25f) {
                        placeContainer(world, side, ModBlocks.SUPPLY_CRATE, Direction.NORTH, ROOM_LOOT, random);
                    } else if (v < 0.6f) {
                        world.setBlockState(side, ModBlocks.OFFICE_DESK.getDefaultState().with(FurnitureBlock.FACING, Direction.NORTH), 2);
                        world.setBlockState(side.up(), Blocks.LANTERN.getDefaultState(), 2);
                    } else if (v < 0.8f) {
                        world.setBlockState(side, ModBlocks.OFFICE_CHAIR.getDefaultState()
                                .with(FurnitureBlock.FACING, Direction.Type.HORIZONTAL.random(random)), 2);
                    }
                }
            }
        }
    }

    private static boolean inChunk(BlockPos pos, int startX, int startZ) {
        return pos.getX() >= startX && pos.getX() < startX + 16 && pos.getZ() >= startZ && pos.getZ() < startZ + 16;
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms: Hotel Vacancy";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
