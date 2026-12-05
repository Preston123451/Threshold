package com.backroomsmod.world;

import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Closing Time: a dead shopping mall, two storeys tall. Concourses run both ways with an open
 * void down their middle, glass railings on the upper walkway, fake skylights glowing overhead,
 * escalators between floors, fountains at the junctions and kiosks under the void. Dark
 * storefronts line every concourse; mannequins still stand in the windows.
 *
 * Grid: concourses along x at z%48 in 0..9 and along z at x%40 in 0..9. Stores fill the
 * blocks between (10 wide, 12 deep, both floors); the middle of each block is back-of-house.
 */
public class MallChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<MallChunkGenerator> CODEC = codecFor(MallChunkGenerator::new);

    public static final int FLOOR_Y = 1;
    private static final int UPPER_Y = 9;   // upper floor slab (walk on y=10)
    private static final int CEILING_Y = 17;
    private static final int PX = 40, PZ = 48;
    private static final long SEED = 0x4D414C4CL;

    private static final Block[] STORE_COLORS = {Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.PURPLE_CONCRETE,
            Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.PINK_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.YELLOW_CONCRETE};

    public MallChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static boolean concourseX(int lz) { return lz <= 9; }
    private static boolean concourseZ(int lx) { return lx <= 9; }

    /** Open-to-below void in the upper floor, and the skylight above it. */
    private static boolean isVoid(int lx, int lz) {
        if (concourseX(lz) && lz >= 3 && lz <= 6) return true;
        return concourseZ(lx) && lx >= 3 && lx <= 6 && ((lz >= 12 && lz <= 31) || (lz >= 34 && lz <= 46));
    }

    private static boolean isEscalator(int lx, int lz) {
        return concourseZ(lx) && !concourseX(lz) && lx >= 4 && lx <= 5 && lz >= 24 && lz <= 31;
    }

    public static boolean isWalkable(int x, int z) {
        int lx = Math.floorMod(x, PX), lz = Math.floorMod(z, PZ);
        boolean junction = concourseX(lz) && concourseZ(lx);
        boolean kiosk = concourseX(lz) && lz >= 4 && lz <= 5 && ((lx >= 16 && lx <= 19) || (lx >= 28 && lx <= 31));
        return (concourseX(lz) || concourseZ(lx)) && !junction && !kiosk && !isEscalator(lx, lz);
    }

    @Override
    protected int worldHeight() {
        return 32;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        BlockState air = Blocks.AIR.getDefaultState();
        if (y == 0 || y == CEILING_Y + 2) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 2) return air;
        int lx = Math.floorMod(x, PX), lz = Math.floorMod(z, PZ);
        boolean concourse = concourseX(lz) || concourseZ(lx);

        if (y == CEILING_Y + 1) { // above the ceiling: lanterns behind the skylight glass
            return isVoid(lx, lz) && (x + z) % 2 == 0 ? Blocks.SEA_LANTERN.getDefaultState() : Blocks.WHITE_CONCRETE.getDefaultState();
        }
        if (y == CEILING_Y) {
            if (isVoid(lx, lz)) return Blocks.WHITE_STAINED_GLASS.getDefaultState();
            return concourse && (lx + lz) % 5 == 0 ? ModBlocks.WARM_LAMP.getDefaultState() : Blocks.SMOOTH_STONE.getDefaultState();
        }
        return concourse ? concourseState(lx, y, lz, x, z) : storeState(lx, y, lz, x, z);
    }

    private static BlockState concourseState(int lx, int y, int lz, int x, int z) {
        BlockState air = Blocks.AIR.getDefaultState();
        if (y == FLOOR_Y) {
            // fountain basin at each junction
            if (concourseX(lz) && concourseZ(lx) && dist(lx, lz, 4.5, 4.5) < 2.6) return Blocks.WATER.getDefaultState();
            return ((lx / 2 + lz / 2) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.LIGHT_GRAY_CONCRETE).getDefaultState();
        }
        if (concourseX(lz) && concourseZ(lx)) { // junction: fountain
            double d = dist(lx, lz, 4.5, 4.5);
            if (d < 0.8 && y <= FLOOR_Y + 3) return Blocks.SMOOTH_QUARTZ.getDefaultState();
            if (d < 0.8 && y == FLOOR_Y + 4) return Blocks.WATER.getDefaultState();
            if (d >= 2.6 && d < 3.5 && y == FLOOR_Y + 1) return Blocks.SMOOTH_QUARTZ_SLAB.getDefaultState();
        }
        if (isEscalator(lx, lz)) { // escalator up to the walkway, rising toward +z
            int step = FLOOR_Y + 1 + (lz - 24);
            if (y < step) return Blocks.POLISHED_ANDESITE.getDefaultState();
            if (y == step) return Blocks.POLISHED_ANDESITE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.SOUTH);
            return air;
        }
        if (concourseX(lz) && lz >= 4 && lz <= 5 && ((lx >= 16 && lx <= 19) || (lx >= 28 && lx <= 31))) { // kiosks
            if (y <= FLOOR_Y + 2 && (lx == 16 || lx == 19 || lx == 28 || lx == 31 || y == FLOOR_Y + 2)) {
                return Blocks.WHITE_CONCRETE.getDefaultState();
            }
            if (y == FLOOR_Y + 4) return STORE_COLORS[(int) (r(x / 12, z, 1) * STORE_COLORS.length)].getDefaultState();
            return air;
        }
        boolean voidHere = isVoid(lx, lz);
        if (y == UPPER_Y) return voidHere ? air : ((lx + lz) % 6 == 0 ? ModBlocks.WARM_LAMP : Blocks.SMOOTH_QUARTZ).getDefaultState();
        if (y == UPPER_Y + 1 && !voidHere) { // glass railing along the void
            boolean edge = isVoid(lx + 1, lz) || isVoid(lx - 1, lz) || isVoid(lx, lz + 1) || isVoid(lx, lz - 1);
            boolean landing = concourseZ(lx) && (lz == 32 || lz == 33) || isEscalator(lx, lz - 1);
            if (edge && !landing) return Blocks.WHITE_STAINED_GLASS.getDefaultState();
        }
        return air;
    }

    private static double dist(double a, double b, double ca, double cb) {
        return Math.sqrt((a - ca) * (a - ca) + (b - cb) * (b - cb));
    }

    /** Store blocks: lz 10..21 face the concourse to the north, lz 36..47 face south; middle is back-of-house. */
    private static BlockState storeState(int lx, int y, int lz, int x, int z) {
        BlockState air = Blocks.AIR.getDefaultState(), wall = Blocks.WHITE_CONCRETE.getDefaultState();
        boolean northRow = lz <= 21, southRow = lz >= 36;
        if (!northRow && !southRow) return wall; // back-of-house
        if (y == UPPER_Y) return Blocks.POLISHED_ANDESITE.getDefaultState();
        if (y == FLOOR_Y) return Blocks.POLISHED_ANDESITE.getDefaultState();
        int slx = (lx - 10) % 10;
        int storeId = (lx - 10) / 10;
        boolean upper = y > UPPER_Y;
        int base = upper ? UPPER_Y : FLOOR_Y;
        int ux = Math.floorDiv(x, PX) * 3 + storeId, uz = Math.floorDiv(z, PZ) * 4 + (northRow ? 0 : 1) + (upper ? 2 : 0);
        boolean front = northRow ? lz == 10 : lz == 47;
        boolean back = northRow ? lz == 21 : lz == 36;
        if (slx == 0 || back) {
            if (slx == 0 && lx == 10 && (y == base + 1 || y == base + 2) && lz % 12 == 5 && r(ux, uz, 3) < 0.15) {
                return exitDoor(x, z).getDefaultState()
                        .with(ExitDoorBlock.HALF, y == base + 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            return wall;
        }
        if (front) {
            int h = y - base;
            if (h >= 6) return STORE_COLORS[(int) (r(ux, uz, 2) * STORE_COLORS.length)].getDefaultState(); // sign band
            if (h == 5 && slx >= 4 && slx <= 6) return Blocks.WHITE_CONCRETE.getDefaultState();                  // logo
            if (slx >= 4 && slx <= 6 && h <= 3) return air;                                                      // entrance
            return Blocks.GLASS.getDefaultState();
        }
        // inside: dark, a few lights still working
        if (y == UPPER_Y - 1 || y == CEILING_Y - 1) {
            return slx == 5 && Math.floorMod(lz, 4) == 0 && r(ux, uz, 4) < 0.35 ? ModBlocks.WARM_LAMP.getDefaultState() : air;
        }
        return air;
    }

    @Override
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = startX + dx, z = startZ + dz;
                int lx = Math.floorMod(x, PX), lz = Math.floorMod(z, PZ);
                if (concourseX(lz) || concourseZ(lx)) continue;
                int slx = (lx - 10) % 10;
                if (slx == 0) continue;
                for (int base : new int[]{FLOOR_Y, UPPER_Y}) {
                    // mannequins in the window, facing out
                    boolean window = (lz == 12 || lz == 45) && (slx == 2 || slx == 8);
                    if (window && random.nextFloat() < 0.7f) {
                        ArmorStandEntity stand = EntityType.ARMOR_STAND.create(world.toServerWorld());
                        if (stand != null) {
                            stand.refreshPositionAndAngles(x + 0.5, base + 1, z + 0.5, lz == 12 ? 180f : 0f, 0f);
                            stand.equipStack(EquipmentSlot.CHEST, new ItemStack(random.nextBoolean() ? Items.LEATHER_CHESTPLATE : Items.CHAINMAIL_CHESTPLATE));
                            if (random.nextBoolean()) stand.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
                            world.spawnEntity(stand);
                        }
                    }
                    // stock along the back wall
                    boolean shelf = (lz == 20 || lz == 37) && slx % 2 == 1;
                    if (shelf && random.nextFloat() < 0.5f) {
                        placeContainer(world, new BlockPos(x, base + 1, z), random.nextFloat() < 0.1f ? supplyCrate(random)
                                : ModBlocks.SUPPLY_CRATE, Direction.NORTH, random.nextFloat() < 0.25f ? HotelChunkGenerator.ROOM_LOOT : null, random);
                    }
                }
            }
        }
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms: Closing Time (dead mall)";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
