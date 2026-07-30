package com.deprinter.litematicadeprinter.deprinter;

import java.util.List;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import fi.dy.masa.malilib.interfaces.IClientTickHandler;
import fi.dy.masa.malilib.interfaces.IRenderer;
import fi.dy.masa.malilib.render.RenderUtils;
import fi.dy.masa.malilib.util.data.Color4f;

import com.deprinter.litematicadeprinter.LitematicaDeprinter;
import com.deprinter.litematicadeprinter.config.Configs;
import com.deprinter.litematicadeprinter.config.DestroyMode;

/**
 * The core deprinter loop. Runs once per client tick and, when enabled, breaks one schematic-extra
 * block at a time in a fully vanilla-faithful way:
 *
 * <ol>
 *     <li>The real player rotation is aimed at the target and sent to the server.</li>
 *     <li>A vanilla raycast from the eyes enforces reach and line-of-sight (no digging through walls,
 *         no over-reach) using the player's own {@code getBlockInteractionRange()}.</li>
 *     <li>Breaking is driven by {@code ClientPlayerInteractionManager.updateBlockBreakingProgress},
 *         which applies the vanilla mining-speed formula, the break cooldown, creative instant-break
 *         vs. survival timing, and the correct START/STOP destroy packets and hand swing.</li>
 * </ol>
 *
 * No shortcuts (no packet spoofing, no instant survival breaking, no wall-bypass) are used.
 */
public class DeprinterHandler implements IClientTickHandler, IRenderer
{
    private static final DeprinterHandler INSTANCE = new DeprinterHandler();

    private static final Color4f TARGET_COLOR = new Color4f(1.0F, 0.1F, 0.1F, 1.0F);

    /** How long (ticks) a stuck/unreachable position is skipped before being reconsidered. */
    private static final long SKIP_TICKS = 40L;
    /** Recompute the candidate list at most this often (ticks) while a target is being mined. */
    private static final int RESCAN_INTERVAL = 5;
    /** Absolute safety cap on how long we stay on one target before giving up on it. */
    private static final int MAX_TICKS_PER_TARGET = 400;

    private BlockPos currentTarget = null;
    private int ticksOnTarget = 0;
    private long tickCounter = 0L;
    private long lastNewTargetTick = Long.MIN_VALUE;
    private long lastScanTick = Long.MIN_VALUE;
    private List<BlockPos> cachedTargets = null;

    // Positions temporarily skipped (unreachable / occluded / stuck) -> tick when they expire.
    private final Long2LongOpenHashMap skipped = new Long2LongOpenHashMap();

    public static DeprinterHandler getInstance()
    {
        return INSTANCE;
    }

    @Override
    public void onClientTick(MinecraftClient mc)
    {
        this.tickCounter++;

        ClientPlayerEntity player = mc.player;
        ClientWorld world = mc.world;

        if (player == null || world == null || mc.interactionManager == null)
        {
            this.stop(mc);
            return;
        }

        if (Configs.Generic.DEPRINTER_ENABLED.getBooleanValue() == false)
        {
            this.stop(mc);
            return;
        }

        // Like vanilla, do not mine while a screen (inventory, chat, GUI) is open.
        if (mc.currentScreen != null)
        {
            this.cancelBreaking(mc);
            return;
        }

        double reach = player.getBlockInteractionRange();
        double scanRange = Math.min(Configs.Generic.SCAN_RANGE.getDoubleValue(), reach);

        // Refresh the candidate list periodically (and whenever we have no target).
        if (this.cachedTargets == null || this.currentTarget == null
                || this.tickCounter - this.lastScanTick >= RESCAN_INTERVAL)
        {
            this.cachedTargets = TargetFinder.findTargets(mc, getMode(), scanRange);
            this.lastScanTick = this.tickCounter;
        }

        // Keep mining the current target if it is still valid; otherwise pick the next one.
        if (this.currentTarget != null && this.isStillValidTarget(mc, this.currentTarget) == false)
        {
            this.clearTarget();
        }

        if (this.currentTarget == null)
        {
            if (this.canEngageNewTarget())
            {
                this.currentTarget = this.pickNextTarget(mc, player, world, reach);

                if (this.currentTarget != null)
                {
                    this.lastNewTargetTick = this.tickCounter;
                    this.ticksOnTarget = 0;

                    if (Configs.Generic.AUTO_SWITCH_TOOL.getBooleanValue())
                    {
                        switchToToolForBlock(player, world.getBlockState(this.currentTarget));
                    }
                }
            }

            if (this.currentTarget == null)
            {
                this.cancelBreaking(mc);
                return;
            }
        }

        this.mineTarget(mc, player, world, reach);
    }

    private void mineTarget(MinecraftClient mc, ClientPlayerEntity player, ClientWorld world, double reach)
    {
        BlockPos pos = this.currentTarget;
        Vec3d eye = player.getEyePos();
        Vec3d targetCenter = Vec3d.ofCenter(pos);

        // 1) Aim the real player view at the target and let the vanilla movement packet send it.
        if (Configs.Generic.SEND_REAL_ROTATION.getBooleanValue())
        {
            aimAt(player, eye, targetCenter);
        }

        // 2) Enforce reach + line-of-sight with a vanilla raycast from the eyes.
        BlockHitResult hit = raycast(world, player, eye, targetCenter, reach);

        if (hit.getType() != HitResult.Type.BLOCK || hit.getBlockPos().equals(pos) == false)
        {
            // Occluded (wall in the way) or out of reach -> skip this one for a while.
            this.skip(pos);
            this.clearTarget();
            this.cancelBreaking(mc);
            return;
        }

        // 3) Drive vanilla block breaking (handles timing, cooldown, packets, creative instant-break).
        boolean progressed = mc.interactionManager.updateBlockBreakingProgress(pos, hit.getSide());

        if (progressed)
        {
            player.swingHand(Hand.MAIN_HAND);
        }

        this.ticksOnTarget++;

        // Target destroyed?
        if (world.getBlockState(pos).isAir() || this.isStillValidTarget(mc, pos) == false)
        {
            LitematicaDeprinter.debugLog("Deprinter: broke block at {}", pos);
            this.clearTarget();
        }
        else if (this.ticksOnTarget > MAX_TICKS_PER_TARGET)
        {
            // Server refused the break (protection / adventure mode / etc.) -> give up on it.
            LitematicaDeprinter.debugLog("Deprinter: giving up on stuck block at {}", pos);
            this.skip(pos);
            this.clearTarget();
            this.cancelBreaking(mc);
        }
    }

    @Nullable
    private BlockPos pickNextTarget(MinecraftClient mc, ClientPlayerEntity player, ClientWorld world, double reach)
    {
        if (this.cachedTargets == null)
        {
            return null;
        }

        Vec3d eye = player.getEyePos();

        if (Configs.Generic.TOOL_PRIORITY_ORDER.getBooleanValue())
        {
            // Tool-priority order: pick the nearest reachable/visible block from the highest-priority
            // non-empty tool group. Re-evaluating from the top each time a new target is chosen means
            // a higher-priority block that comes back into reach (e.g. after moving) is picked up again.
            for (ToolCategory category : ToolCategory.values())
            {
                BlockPos pos = this.findReachableTarget(mc, world, player, eye, reach, category);

                if (pos != null)
                {
                    return pos;
                }
            }

            return null;
        }

        // Nearest-first, no tool grouping.
        return this.findReachableTarget(mc, world, player, eye, reach, null);
    }

    /**
     * Returns the nearest valid, reachable, visible target (cachedTargets is nearest-first). When
     * {@code category} is non-null, only blocks classified into that tool group are considered.
     */
    @Nullable
    private BlockPos findReachableTarget(MinecraftClient mc, ClientWorld world, ClientPlayerEntity player,
            Vec3d eye, double reach, @Nullable ToolCategory category)
    {
        for (BlockPos pos : this.cachedTargets)
        {
            if (this.isSkipped(pos) || this.isStillValidTarget(mc, pos) == false)
            {
                continue;
            }

            if (category != null && ToolCategory.classify(world.getBlockState(pos)) != category)
            {
                continue;
            }

            BlockHitResult hit = raycast(world, player, eye, Vec3d.ofCenter(pos), reach);

            if (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos))
            {
                return pos;
            }
        }

        return null;
    }

    /** Re-check that a position is still something we want to (and can) break. */
    private boolean isStillValidTarget(MinecraftClient mc, BlockPos pos)
    {
        ClientWorld world = mc.world;

        if (world == null)
        {
            return false;
        }

        BlockState worldState = world.getBlockState(pos);

        if (worldState.isAir() || worldState.getHardness(world, pos) < 0.0F)
        {
            return false;
        }

        if (getMode() == DestroyMode.ALL)
        {
            return true;
        }

        WorldSchematic schematicWorld = SchematicWorldHandler.getSchematicWorld();

        if (schematicWorld == null)
        {
            return false;
        }

        return worldState != schematicWorld.getBlockState(pos);
    }

    private boolean canEngageNewTarget()
    {
        int attemptsPerSecond = Configs.Generic.MINING_ATTEMPTS_PER_SECOND.getIntegerValue();
        long minInterval = Math.max(1L, 20L / Math.max(1, attemptsPerSecond));
        return this.tickCounter - this.lastNewTargetTick >= minInterval;
    }

    // ------------------------------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------------------------------

    private static DestroyMode getMode()
    {
        Object value = Configs.Generic.DESTROY_MODE.getOptionListValue();
        return value instanceof DestroyMode mode ? mode : DestroyMode.EXTRAS;
    }

    private static void aimAt(ClientPlayerEntity player, Vec3d eye, Vec3d target)
    {
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) -(MathHelper.atan2(dy, horizontal) * (180.0 / Math.PI));

        player.setYaw(yaw);
        player.setPitch(MathHelper.clamp(pitch, -90.0F, 90.0F));
        player.setHeadYaw(yaw);
    }

    private static BlockHitResult raycast(ClientWorld world, ClientPlayerEntity player, Vec3d eye, Vec3d target, double reach)
    {
        Vec3d dir = target.subtract(eye);
        double len = dir.length();

        if (len < 1.0e-6)
        {
            // Standing inside the target block; nudge slightly downward to get a valid ray.
            dir = new Vec3d(0.0, -1.0, 0.0);
            len = 1.0;
        }

        Vec3d end = eye.add(dir.multiply(reach / len));

        return world.raycast(new RaycastContext(eye, end,
                RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, player));
    }

    /**
     * Switch to the correct tool for the given block from the hotbar only (never the rest of the
     * inventory). The tool class is chosen by {@link ToolCategory}; among matching tools the fastest
     * is selected. If no matching tool is in the hotbar, the held item is left as-is and the block is
     * mined with hand / an unsuitable tool at the normal vanilla speed (never instant in survival).
     * For the HAND group the player is switched to an empty slot when one is available.
     */
    private static void switchToToolForBlock(ClientPlayerEntity player, BlockState state)
    {
        ToolCategory category = ToolCategory.classify(state);
        int currentSlot = player.getInventory().getSelectedSlot();

        if (category == ToolCategory.HAND)
        {
            int empty = findEmptyHotbarSlot(player);

            if (empty >= 0 && empty != currentSlot)
            {
                player.getInventory().setSelectedSlot(empty);
            }

            return;
        }

        int bestSlot = -1;
        float bestSpeed = 0.0F;

        for (int slot = 0; slot < 9; ++slot)
        {
            ItemStack stack = player.getInventory().getStack(slot);

            if (ToolCategory.ofStack(stack) == category)
            {
                float speed = stack.getMiningSpeedMultiplier(state);

                if (bestSlot < 0 || speed > bestSpeed)
                {
                    bestSlot = slot;
                    bestSpeed = speed;
                }
            }
        }

        if (bestSlot >= 0 && bestSlot != currentSlot)
        {
            player.getInventory().setSelectedSlot(bestSlot);
        }
    }

    /** The current slot if it is empty, otherwise the first empty hotbar slot, or -1 if none. */
    private static int findEmptyHotbarSlot(ClientPlayerEntity player)
    {
        int currentSlot = player.getInventory().getSelectedSlot();

        if (player.getInventory().getStack(currentSlot).isEmpty())
        {
            return currentSlot;
        }

        for (int slot = 0; slot < 9; ++slot)
        {
            if (player.getInventory().getStack(slot).isEmpty())
            {
                return slot;
            }
        }

        return -1;
    }

    private void skip(BlockPos pos)
    {
        this.skipped.put(pos.asLong(), this.tickCounter + SKIP_TICKS);
    }

    private boolean isSkipped(BlockPos pos)
    {
        long key = pos.asLong();

        if (this.skipped.containsKey(key))
        {
            if (this.tickCounter < this.skipped.get(key))
            {
                return true;
            }

            this.skipped.remove(key);
        }

        return false;
    }

    private void clearTarget()
    {
        this.currentTarget = null;
        this.ticksOnTarget = 0;
    }

    private void cancelBreaking(MinecraftClient mc)
    {
        if (mc.interactionManager != null)
        {
            mc.interactionManager.cancelBlockBreaking();
        }
    }

    /** Full reset (mod disabled / no world). */
    private void stop(MinecraftClient mc)
    {
        if (this.currentTarget != null)
        {
            this.cancelBreaking(mc);
        }

        this.clearTarget();
        this.cachedTargets = null;
    }

    // ------------------------------------------------------------------------------------------
    // Target visualization
    // ------------------------------------------------------------------------------------------

    @Override
    public void onRenderWorldLast(Matrix4f matrix4f, Matrix4f projMatrix)
    {
        MinecraftClient mc = MinecraftClient.getInstance();
        BlockPos pos = this.currentTarget;

        if (pos == null || mc.player == null
                || Configs.Generic.DEPRINTER_ENABLED.getBooleanValue() == false
                || Configs.Generic.RENDER_TARGET.getBooleanValue() == false)
        {
            return;
        }

        // MaLiLib's renderBlockOutline is self-contained (sets up its own shader / blend / matrix),
        // and is safe to call from the world-last render phase.
        RenderUtils.renderBlockOutline(pos, 0.002F, 2.0F, TARGET_COLOR);
    }
}
