package com.gregtechceu.gtceu.common.item.tool.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

public final class OreProximity {

    private static final int RADIUS = 6;

    private OreProximity() {}

    /** Zero outside the sphere, increasing from a faint signal at its edge to one at an ore's center. */
    public static double strength(Level level, Vec3 origin) {
        BlockPos min = BlockPos.containing(origin.subtract(RADIUS, RADIUS, RADIUS));
        BlockPos max = BlockPos.containing(origin.add(RADIUS, RADIUS, RADIUS));
        double nearest = Double.POSITIVE_INFINITY;
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            double distance = pos.distToCenterSqr(origin);
            if (distance < nearest && distance <= RADIUS * RADIUS && level.hasChunkAt(pos) &&
                    level.getBlockState(pos).is(Tags.Blocks.ORES)) nearest = distance;
        }
        return Double.isFinite(nearest) ? 1 - 0.9 * Math.sqrt(nearest) / RADIUS : 0;
    }
}
