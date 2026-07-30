package com.deprinter.litematicadeprinter.deprinter;

import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ShearsItem;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;

/**
 * Classifies blocks (and hotbar tools) into the fixed tool-priority groups used by the deprinter's
 * auto-tool breaking order. Declaration order == priority: earlier is higher priority.
 *
 * <p>A block is classified by the highest-priority tool that applies to it, based on vanilla block
 * tags and vanilla shears mechanics:</p>
 * <ol>
 *     <li>PICKAXE — {@code minecraft:mineable/pickaxe}</li>
 *     <li>SHEARS  — blocks vanilla shears are effective on (leaves, wool, cobweb, vines, glow lichen, …)</li>
 *     <li>AXE     — {@code minecraft:mineable/axe}</li>
 *     <li>SHOVEL  — {@code minecraft:mineable/shovel}</li>
 *     <li>HOE     — {@code minecraft:mineable/hoe}</li>
 *     <li>HAND    — everything else (broken by hand, usually instantly)</li>
 * </ol>
 *
 * <p>Example: leaves are in both {@code mineable/hoe} and the shears set, so they classify as SHEARS
 * (higher priority).</p>
 */
public enum ToolCategory
{
    PICKAXE,
    SHEARS,
    AXE,
    SHOVEL,
    HOE,
    HAND;

    /** A plain shears stack, reused to query vanilla shears effectiveness without allocating. */
    private static final ItemStack SHEARS_STACK = new ItemStack(Items.SHEARS);

    /**
     * Classify a block into its tool group. Checks are in priority order and the first match wins,
     * which implements the "highest-priority tool" tie-break rule.
     */
    public static ToolCategory classify(BlockState state)
    {
        if (state.isIn(BlockTags.PICKAXE_MINEABLE))
        {
            return PICKAXE;
        }
        if (isShearsEffective(state))
        {
            return SHEARS;
        }
        if (state.isIn(BlockTags.AXE_MINEABLE))
        {
            return AXE;
        }
        if (state.isIn(BlockTags.SHOVEL_MINEABLE))
        {
            return SHOVEL;
        }
        if (state.isIn(BlockTags.HOE_MINEABLE))
        {
            return HOE;
        }
        return HAND;
    }

    /**
     * Vanilla shears mechanics: shears are the effective tool for a block when a plain pair of shears
     * mines it faster than the default speed (this reads the shears tool data component, so it stays
     * correct for whatever the current version defines as shearable).
     */
    private static boolean isShearsEffective(BlockState state)
    {
        return SHEARS_STACK.getMiningSpeedMultiplier(state) > 1.0F;
    }

    /**
     * The tool group a hotbar stack belongs to, or {@code null} if it is empty or not one of the
     * recognized tools. Used when picking which hotbar slot to switch to.
     */
    public static ToolCategory ofStack(ItemStack stack)
    {
        if (stack.isEmpty())
        {
            return null;
        }
        if (stack.getItem() instanceof ShearsItem)
        {
            return SHEARS;
        }
        if (stack.isIn(ItemTags.PICKAXES))
        {
            return PICKAXE;
        }
        if (stack.isIn(ItemTags.AXES))
        {
            return AXE;
        }
        if (stack.isIn(ItemTags.SHOVELS))
        {
            return SHOVEL;
        }
        if (stack.isIn(ItemTags.HOES))
        {
            return HOE;
        }
        return null;
    }
}
