package com.deprinter.litematicadeprinter.deprinter;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacementManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacementManager.PlacementPart;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import fi.dy.masa.malilib.util.IntBoundingBox;

import com.deprinter.litematicadeprinter.config.DestroyMode;

/**
 * Computes the set of blocks the deprinter should break, by comparing the real client world with
 * Litematica's schematic world inside the enabled placement sub-regions.
 *
 * <p>This mirrors the classification done by Litematica's {@code SchematicVerifier}:</p>
 * <ul>
 *     <li>{@link DestroyMode#EXTRAS}: break blocks the schematic does not want there, i.e. the
 *         verifier's EXTRA (schematic air, world solid) plus WRONG_BLOCK and WRONG_STATE. This is
 *         simply "the world block is non-air and differs from the schematic block".</li>
 *     <li>{@link DestroyMode#ALL}: break every (breakable) block inside the sub-regions.</li>
 * </ul>
 *
 * <p>The result is limited to a small cube around the player and sorted nearest-first. The actual
 * reach / line-of-sight enforcement happens later via a vanilla raycast in {@link DeprinterHandler}.</p>
 */
public class TargetFinder
{
    /** Small slack added to the scan cube so blocks whose center is just past reach are still considered. */
    private static final double SCAN_SLACK = 1.0;

    public static List<BlockPos> findTargets(MinecraftClient mc, DestroyMode mode, double scanRange)
    {
        ClientPlayerEntity player = mc.player;
        ClientWorld world = mc.world;
        WorldSchematic schematicWorld = SchematicWorldHandler.getSchematicWorld();

        List<BlockPos> out = new ArrayList<>();

        if (player == null || world == null || schematicWorld == null)
        {
            return out;
        }

        SchematicPlacementManager spm = DataManager.getSchematicPlacementManager();
        Vec3d eye = player.getEyePos();

        int rInt = (int) Math.ceil(scanRange + SCAN_SLACK);
        BlockPos center = player.getBlockPos();
        double maxDistSq = (scanRange + SCAN_SLACK) * (scanRange + SCAN_SLACK);

        int loMinX = center.getX() - rInt, loMaxX = center.getX() + rInt;
        int loMinY = center.getY() - rInt, loMaxY = center.getY() + rInt;
        int loMinZ = center.getZ() - rInt, loMaxZ = center.getZ() + rInt;

        int minCX = loMinX >> 4, maxCX = loMaxX >> 4;
        int minCZ = loMinZ >> 4, maxCZ = loMaxZ >> 4;

        LongOpenHashSet seen = new LongOpenHashSet();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int cx = minCX; cx <= maxCX; ++cx)
        {
            for (int cz = minCZ; cz <= maxCZ; ++cz)
            {
                // Only consider chunks whose schematic data is actually loaded, otherwise a missing
                // schematic chunk would read as "air" and we could wrongly treat real blocks as extra.
                if (schematicWorld.getChunkManager().isChunkLoaded(cx, cz) == false)
                {
                    continue;
                }

                List<PlacementPart> parts = spm.getPlacementPartsInChunk(cx, cz);

                for (PlacementPart part : parts)
                {
                    if (part.getPlacement().isEnabled() == false)
                    {
                        continue;
                    }

                    IntBoundingBox box = part.getBox();

                    int x1 = Math.max(box.minX(), loMinX);
                    int y1 = Math.max(box.minY(), loMinY);
                    int z1 = Math.max(box.minZ(), loMinZ);
                    int x2 = Math.min(box.maxX(), loMaxX);
                    int y2 = Math.min(box.maxY(), loMaxY);
                    int z2 = Math.min(box.maxZ(), loMaxZ);

                    for (int y = y1; y <= y2; ++y)
                    {
                        for (int z = z1; z <= z2; ++z)
                        {
                            for (int x = x1; x <= x2; ++x)
                            {
                                long key = BlockPos.asLong(x, y, z);

                                if (seen.add(key) == false)
                                {
                                    continue;
                                }

                                double dx = (x + 0.5) - eye.x;
                                double dy = (y + 0.5) - eye.y;
                                double dz = (z + 0.5) - eye.z;

                                if (dx * dx + dy * dy + dz * dz > maxDistSq)
                                {
                                    continue;
                                }

                                pos.set(x, y, z);
                                BlockState worldState = world.getBlockState(pos);

                                if (isBreakable(worldState, world, pos) == false)
                                {
                                    continue;
                                }

                                if (mode == DestroyMode.ALL)
                                {
                                    out.add(pos.toImmutable());
                                }
                                else if (shouldRemoveAsExtra(schematicWorld.getBlockState(pos), worldState))
                                {
                                    out.add(pos.toImmutable());
                                }
                            }
                        }
                    }
                }
            }
        }

        out.sort((a, b) -> Double.compare(distSq(a, eye), distSq(b, eye)));

        return out;
    }

    /**
     * EXTRA + WRONG_BLOCK + WRONG_STATE: the world has a (non-air) block that is not what the
     * schematic wants at this position. BlockStates are interned, so reference inequality is exact.
     */
    private static boolean shouldRemoveAsExtra(BlockState schematicState, BlockState worldState)
    {
        return worldState.isAir() == false && worldState != schematicState;
    }

    private static boolean isBreakable(BlockState state, ClientWorld world, BlockPos pos)
    {
        if (state.isAir())
        {
            return false;
        }

        // Fluids cannot be mined by hand/tool in the vanilla sense.
        if (state.getBlock() instanceof FluidBlock)
        {
            return false;
        }

        // Unbreakable blocks (bedrock, barrier, etc.) report a negative hardness.
        return state.getHardness(world, pos) >= 0.0F;
    }

    private static double distSq(BlockPos pos, Vec3d eye)
    {
        double dx = (pos.getX() + 0.5) - eye.x;
        double dy = (pos.getY() + 0.5) - eye.y;
        double dz = (pos.getZ() + 0.5) - eye.z;
        return dx * dx + dy * dy + dz * dz;
    }
}
