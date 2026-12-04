package com.backroomsmod.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

import java.util.EnumMap;
import java.util.Map;

/**
 * A rotatable decorative block with a custom shape. Shapes are given in pixels for the
 * north-facing model and rotated for the other directions.
 */
public class FurnitureBlock extends Block {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    /** @param boxes each box is {minX, minY, minZ, maxX, maxY, maxZ} in pixels, model facing north. */
    public FurnitureBlock(Settings settings, double[]... boxes) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
        for (Direction dir : Direction.Type.HORIZONTAL) {
            VoxelShape shape = VoxelShapes.empty();
            for (double[] b : boxes) shape = VoxelShapes.union(shape, rotated(b, dir));
            shapes.put(dir, shape);
        }
    }

    private static VoxelShape rotated(double[] b, Direction dir) {
        double x1 = b[0], z1 = b[2], x2 = b[3], z2 = b[5];
        double[] r = switch (dir) {
            case EAST -> new double[]{16 - z2, x1, 16 - z1, x2};
            case SOUTH -> new double[]{16 - x2, 16 - z2, 16 - x1, 16 - z1};
            case WEST -> new double[]{z1, 16 - x2, z2, 16 - x1};
            default -> new double[]{x1, z1, x2, z2};
        };
        // r = {minX, minZ, maxX, maxZ}
        return Block.createCuboidShape(r[0], b[1], r[1], r[2], b[4], r[3]);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shapes.get(state.get(FACING));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
