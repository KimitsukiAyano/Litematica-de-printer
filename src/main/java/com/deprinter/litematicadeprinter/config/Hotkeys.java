package com.deprinter.litematicadeprinter.config;

import java.util.List;

import com.google.common.collect.ImmutableList;

import fi.dy.masa.malilib.config.options.ConfigHotkey;

public class Hotkeys
{
    // Namespaced away from Litematica Printer's hotkeys to avoid conflicts.
    // Default: unbound for the toggle so it can never clash out of the box; open-config on "D, C".
    public static final ConfigHotkey DEPRINTER_TOGGLE = new ConfigHotkey(
            "deprinterToggle", "",
            "litematica_deprinter.config.hotkeys.comment.deprinterToggle")
            .translatedName("litematica_deprinter.config.hotkeys.name.deprinterToggle");

    public static final ConfigHotkey OPEN_GUI_CONFIGS = new ConfigHotkey(
            "openConfigGui", "D,C",
            "litematica_deprinter.config.hotkeys.comment.openConfigGui")
            .translatedName("litematica_deprinter.config.hotkeys.name.openConfigGui");

    public static final List<ConfigHotkey> HOTKEY_LIST = ImmutableList.of(
            DEPRINTER_TOGGLE,
            OPEN_GUI_CONFIGS
    );
}
