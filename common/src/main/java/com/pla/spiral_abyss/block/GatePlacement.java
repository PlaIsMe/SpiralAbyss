package com.pla.spiral_abyss.block;

import com.pla.spiral_abyss.init.BlockInit;
import com.pla.spiral_abyss.world.AbyssPortalFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Compares a placement with the same ring layout used for activation. */
final class GatePlacement {
    private GatePlacement() {}

    static BlockState align(BlockPlaceContext context, BlockState manual) {
        if (context.getPlayer() == null || context.isSecondaryUseActive()) return manual;
        BlockPos pos = context.getClickedPos();
        // Looking at an empty building site from the front lays the first rail across the opening.
        BlockState fallback = manual.getBlock() instanceof AbyssGateSlabBlock
                ? manual.setValue(AbyssGateSlabBlock.AXIS, context.getHorizontalDirection().getClockWise().getAxis()) : manual;
        BlockState best = fallback;
        int bestScore = 0;
        for (Direction normal : new Direction[]{Direction.SOUTH, Direction.EAST}) {
            double side = normal.getAxis() == Direction.Axis.Z
                    ? context.getPlayer().getZ() - (pos.getZ() + 0.5) : context.getPlayer().getX() - (pos.getX() + 0.5);
            Direction front = side < 0 || side == 0 && context.getHorizontalDirection() == normal ? normal.getOpposite() : normal;
            var layout = new AbyssPortalFrame(BlockPos.ZERO, front);
            for (int y = 0; y <= AbyssPortalFrame.TOP; y++) {
                for (int x = -AbyssPortalFrame.RADIUS; x <= AbyssPortalFrame.RADIUS; x++) {
                    BlockState target = piece(layout, x, y);
                    if (target == null || !target.is(manual.getBlock())) continue;
                    var frame = new AbyssPortalFrame(pos.subtract(layout.at(x, y)), front);
                    int score = matchNeighbors(context.getLevel(), frame, x, y);
                    if (score == 0) continue;
                    // Prefer the player's placement when the surrounding layouts match equally well.
                    score = score * 3 + orientationMatches(fallback, target);
                    if (score > bestScore) {
                        bestScore = score;
                        best = target;
                    } else if (score == bestScore && !best.equals(target)) {
                        best = fallback;
                    }
                }
            }
        }
        if (manual.hasProperty(BlockStateProperties.WATERLOGGED))
            best = best.setValue(BlockStateProperties.WATERLOGGED, manual.getValue(BlockStateProperties.WATERLOGGED));
        return best;
    }

    private static BlockState piece(AbyssPortalFrame frame, int x, int y) {
        if (x == 0 && y == AbyssPortalFrame.TOP)
            return BlockInit.ABYSS_GATE_ACTIVATE_BLOCK.get().defaultBlockState()
                    .setValue(AbyssGateActivationBlock.FACING, frame.front());
        return frame.expectedFrameState(x, y);
    }

    private static int matchNeighbors(Level level, AbyssPortalFrame frame, int placedX, int placedY) {
        int pieces = 0;
        int orientation = 0;
        boolean nearby = false;
        for (int y = 0; y <= AbyssPortalFrame.TOP; y++) {
            for (int x = -AbyssPortalFrame.RADIUS; x <= AbyssPortalFrame.RADIUS; x++) {
                if (x == placedX && y == placedY) continue;
                BlockState expected = piece(frame, x, y);
                if (expected == null) continue;
                BlockPos pos = frame.at(x, y);
                if (!level.hasChunkAt(pos)) continue;
                BlockState actual = level.getBlockState(pos);
                if (!actual.is(expected.getBlock()) || actual.hasProperty(SlabBlock.TYPE)
                        && actual.getValue(SlabBlock.TYPE) == SlabType.DOUBLE) continue;
                pieces++;
                orientation += orientationMatches(actual, expected);
                // Curves meet slab ends diagonally. Both rail ends can also precede their center piece.
                nearby |= Math.abs(x - placedX) <= 1 && Math.abs(y - placedY) <= 1
                        || y == placedY && Math.abs(x - placedX) == 2;
            }
        }
        // Each of the other thirteen pieces can match at most two orientation properties.
        return nearby ? pieces * 32 + orientation : 0;
    }

    private static int orientationMatches(BlockState actual, BlockState expected) {
        if (actual.getBlock() instanceof AbyssGateSlabBlock)
            return (actual.getValue(AbyssGateSlabBlock.AXIS) == expected.getValue(AbyssGateSlabBlock.AXIS) ? 1 : 0)
                    + (actual.getValue(SlabBlock.TYPE) == expected.getValue(SlabBlock.TYPE) ? 1 : 0);
        var facing = HorizontalDirectionalBlock.FACING;
        if (actual.getBlock() instanceof AbyssGateActivationBlock)
            return actual.getValue(facing).getAxis() == expected.getValue(facing).getAxis() ? 1 : 0;
        int match = actual.getValue(facing) == expected.getValue(facing) ? 1 : 0;
        if (actual.getBlock() instanceof AbyssGateCurveBlock
                && actual.getValue(AbyssGateCurveBlock.HALF) == expected.getValue(AbyssGateCurveBlock.HALF)) match++;
        return match;
    }
}
