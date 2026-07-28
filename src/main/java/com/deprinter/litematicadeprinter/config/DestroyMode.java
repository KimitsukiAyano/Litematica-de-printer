package com.deprinter.litematicadeprinter.config;

import com.google.common.collect.ImmutableList;
import fi.dy.masa.malilib.config.IConfigOptionListEntry;
import fi.dy.masa.malilib.util.StringUtils;

/**
 * The two block-selection strategies for the deprinter.
 *
 * <p>{@link #EXTRAS} is the true inverse of Litematica Printer: it removes only the blocks that
 * the schematic does <em>not</em> want there (extra blocks, plus wrong block / wrong state), so
 * that running Printer afterwards can complete the build. This is the default.</p>
 *
 * <p>{@link #ALL} removes every block inside the placement's sub-regions, for demolition.</p>
 */
public enum DestroyMode implements IConfigOptionListEntry
{
    EXTRAS ("extras", "litematica_deprinter.label.destroy_mode.extras"),
    ALL    ("all",    "litematica_deprinter.label.destroy_mode.all");

    public static final ImmutableList<DestroyMode> VALUES = ImmutableList.copyOf(values());

    private final String configString;
    private final String translationKey;

    DestroyMode(String configString, String translationKey)
    {
        this.configString = configString;
        this.translationKey = translationKey;
    }

    @Override
    public String getStringValue()
    {
        return this.configString;
    }

    @Override
    public String getDisplayName()
    {
        return StringUtils.translate(this.translationKey);
    }

    @Override
    public IConfigOptionListEntry cycle(boolean forward)
    {
        int id = this.ordinal();

        if (forward)
        {
            if (++id >= values().length)
            {
                id = 0;
            }
        }
        else
        {
            if (--id < 0)
            {
                id = values().length - 1;
            }
        }

        return values()[id % values().length];
    }

    @Override
    public DestroyMode fromString(String name)
    {
        return fromStringStatic(name);
    }

    public static DestroyMode fromStringStatic(String name)
    {
        for (DestroyMode val : VALUES)
        {
            if (val.configString.equalsIgnoreCase(name))
            {
                return val;
            }
        }

        return DestroyMode.EXTRAS;
    }
}
