package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.FurnitureBlock;
import com.backroomsmod.block.ModBlocks;
import com.backroomsmod.entity.ModEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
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
 * The Research Facility: Threshold Recovery Corp.'s own site, abandoned. Sterile white halls
 * with hazard-striped door frames, laboratories, humming server rooms, and containment wings
 * where the cells still have things in them, standing very still behind the glass.
 *
 * Halls 4 wide on a 20-block grid; 16x16 rooms between them, one door each.
 */
public class FacilityChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<FacilityChunkGenerator> CODEC = codecFor(FacilityChunkGenerator::new);
    public static final RegistryKey<LootTable> LAB_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, BackroomsMod.id("chests/facility_lab"));

    public static final int FLOOR_Y = 1;
    private static final int CEILING_Y = 7;
    private static final int GRID = 20;
    private static final long SEED = 0x464143494CL;

    private enum Room { LAB, CELLS, SERVERS, ARCHIVE }

    public FacilityChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static boolean isHall(int lx, int lz) {
        return lx <= 3 || lz <= 3;
    }

    private static Room room(int rx, int rz) {
        double v = r(rx, rz, 1);
        return v < 0.35 ? Room.LAB : v < 0.6 ? Room.CELLS : v < 0.82 ? Room.SERVERS : Room.ARCHIVE;
    }

    public static boolean isWalkable(int x, int z) {
        return isHall(Math.floorMod(x, GRID), Math.floorMod(z, GRID));
    }

    @Override
    protected int worldHeight() {
        return 16;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        BlockState air = Blocks.AIR.getDefaultState(), wallBlock = Blocks.SMOOTH_QUARTZ.getDefaultState();
        if (y == 0 || y == CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 1) return air;
        int lx = Math.floorMod(x, GRID), lz = Math.floorMod(z, GRID);
        int rx = Math.floorDiv(x, GRID), rz = Math.floorDiv(z, GRID);

        if (isHall(lx, lz)) {
            if (y == FLOOR_Y) {
                boolean stripe = (lx == 0 || lx == 3) && lz > 3 || (lz == 0 || lz == 3) && lx > 3;
                return (stripe ? Blocks.YELLOW_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE).getDefaultState();
            }
            if (y == CEILING_Y) return (lx == 1 || lx == 2) && lz % 4 == 2 || (lz == 1 || lz == 2) && lx % 4 == 2
                    ? ModBlocks.POOL_LIGHT.getDefaultState() : Blocks.WHITE_CONCRETE.getDefaultState();
            return air;
        }
        // room walls (one block thick, just inside the hall)
        int i = lx - 4, k = lz - 4; // 0..15
        boolean wall = i == 0 || i == 15 || k == 0 || k == 15;
        Room kind = room(rx, rz);
        if (wall) {
            boolean doorway = k == 0 && (i == 7 || i == 8);
            boolean frame = k == 0 && (i == 6 || i == 9);
            if (doorway && (y == 2 || y == 3)) return air;
            if (doorway && y == 4) return Blocks.BLACK_CONCRETE.getDefaultState();
            if (frame && y <= 4) return ((y % 2 == 0) ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE).getDefaultState(); // hazard stripes
            if (i == 0 && k == 8 && (y == 2 || y == 3) && r(rx, rz, 2) < 0.12) {
                return exitDoor(x, z).getDefaultState()
                        .with(ExitDoorBlock.HALF, y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            if (k == 0 && (y == 3) && i >= 2 && i <= 4 && kind == Room.LAB) return Blocks.GLASS.getDefaultState(); // window into the lab
            return wallBlock;
        }
        if (y == FLOOR_Y) return (kind == Room.SERVERS ? Blocks.GRAY_CONCRETE : Blocks.WHITE_CONCRETE).getDefaultState();
        if (y == CEILING_Y) return i % 5 == 2 && k % 5 == 2 ? ModBlocks.POOL_LIGHT.getDefaultState() : Blocks.WHITE_CONCRETE.getDefaultState();
        return switch (kind) {
            case LAB -> lab(i, y, k);
            case CELLS -> cells(i, y, k);
            case SERVERS -> servers(i, y, k);
            case ARCHIVE -> archive(i, y, k);
        };
    }

    /** Lab benches down both sides, a fume hood, and a big sealed sample tank in the middle. */
    private static BlockState lab(int i, int y, int k) {
        if ((i == 1 || i == 14) && k >= 2 && k <= 13 && y == 2) return Blocks.WHITE_CONCRETE.getDefaultState();
        if ((i == 1 || i == 14) && k >= 2 && k <= 13 && y == 3 && k % 3 == 0) return Blocks.BREWING_STAND.getDefaultState();
        double d = Math.sqrt((i - 7.5) * (i - 7.5) + (k - 8.5) * (k - 8.5));
        if (d < 2.2 && y >= 2 && y <= 5) return d < 1.4 ? Blocks.WATER.getDefaultState() : Blocks.GLASS.getDefaultState();
        if (d < 2.2 && y == 6) return Blocks.IRON_BLOCK.getDefaultState();
        if (d < 2.2 && y == 2) return Blocks.IRON_BLOCK.getDefaultState();
        return Blocks.AIR.getDefaultState();
    }

    /** Containment: a corridor with three cells behind glass and iron bars. */
    private static BlockState cells(int i, int y, int k) {
        if (k >= 8) { // cell block
            if (k == 8) {
                boolean window = (y == 3 || y == 4) && i % 5 != 0;
                return window ? Blocks.GLASS.getDefaultState() : Blocks.IRON_BLOCK.getDefaultState();
            }
            if (i % 5 == 0) return Blocks.IRON_BLOCK.getDefaultState(); // cell dividers
            if (y == 6 && i % 5 == 2 && k == 11) return Blocks.REDSTONE_LAMP.getDefaultState()
                    .with(net.minecraft.block.RedstoneLampBlock.LIT, true);
            return Blocks.AIR.getDefaultState();
        }
        if (k == 3 && y == 2 && i >= 3 && i <= 12) return Blocks.WHITE_CONCRETE.getDefaultState(); // observation desk
        return Blocks.AIR.getDefaultState();
    }

    /** Rows of server racks with blinking lights. */
    private static BlockState servers(int i, int y, int k) {
        if (k >= 2 && k <= 13 && (i == 3 || i == 4 || i == 8 || i == 9 || i == 13) && y >= 2 && y <= 5) {
            if (k == 2 || k == 13) return Blocks.IRON_BLOCK.getDefaultState();
            return (y + k) % 3 == 0 ? ModBlocks.WARNING_LAMP.getDefaultState() : Blocks.POLISHED_DEEPSLATE.getDefaultState();
        }
        return Blocks.AIR.getDefaultState();
    }

    /** Shelves of files and one long desk. */
    private static BlockState archive(int i, int y, int k) {
        if (k % 3 == 0 && k >= 3 && k <= 12 && i >= 2 && i <= 13 && i != 7 && i != 8 && y <= 4) {
            return y == 2 || y == 4 ? Blocks.BOOKSHELF.getDefaultState() : Blocks.CHISELED_BOOKSHELF.getDefaultState();
        }
        return Blocks.AIR.getDefaultState();
    }

    @Override
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {
        for (int rx = Math.floorDiv(startX, GRID); rx <= Math.floorDiv(startX + 15, GRID); rx++) {
            for (int rz = Math.floorDiv(startZ, GRID); rz <= Math.floorDiv(startZ + 15, GRID); rz++) {
                int ox = rx * GRID + 4, oz = rz * GRID + 4;
                Room kind = room(rx, rz);
                if (kind == Room.CELLS) { // something left in each cell
                    for (int c = 0; c < 3; c++) {
                        BlockPos pos = new BlockPos(ox + c * 5 + 2, FLOOR_Y + 1, oz + 11);
                        if (!inChunk(pos, startX, startZ) || random.nextFloat() > 0.6f) continue;
                        var type = new net.minecraft.entity.EntityType<?>[]{ModEntities.STALKER, ModEntities.LURKER, ModEntities.FACELING}[random.nextInt(3)];
                        if (type.create(world.toServerWorld()) instanceof MobEntity mob) {
                            mob.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180f, 0f);
                            mob.initialize(world, world.getLocalDifficulty(pos), SpawnReason.STRUCTURE, null);
                            mob.setPersistent();
                            world.spawnEntity(mob);
                        }
                    }
                } else if (kind == Room.LAB || kind == Room.ARCHIVE) {
                    BlockPos pos = new BlockPos(ox + 13, FLOOR_Y + 1, oz + 13);
                    if (inChunk(pos, startX, startZ)) {
                        placeContainer(world, pos, kind == Room.LAB ? supplyCrate(random) : ModBlocks.FILING_CABINET,
                                Direction.WEST, LAB_LOOT, random);
                    }
                    BlockPos chair = new BlockPos(ox + 7, FLOOR_Y + 1, oz + 3);
                    if (kind == Room.ARCHIVE && inChunk(chair, startX, startZ)) {
                        world.setBlockState(chair, ModBlocks.OFFICE_CHAIR.getDefaultState().with(FurnitureBlock.FACING, Direction.SOUTH), 2);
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
        return "Backrooms: Research Facility — " + room(Math.floorDiv(pos.getX(), GRID), Math.floorDiv(pos.getZ(), GRID));
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
