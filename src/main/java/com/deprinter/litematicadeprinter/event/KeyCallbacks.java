package com.deprinter.litematicadeprinter.event;

import net.minecraft.client.MinecraftClient;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.hotkeys.IHotkeyCallback;
import fi.dy.masa.malilib.hotkeys.IKeybind;
import fi.dy.masa.malilib.hotkeys.KeyAction;
import fi.dy.masa.malilib.hotkeys.KeyCallbackToggleBooleanConfigWithMessage;

import com.deprinter.litematicadeprinter.config.Configs;
import com.deprinter.litematicadeprinter.config.Hotkeys;
import com.deprinter.litematicadeprinter.gui.GuiConfigs;

public class KeyCallbacks
{
    public static void init(MinecraftClient mc)
    {
        Hotkeys.DEPRINTER_TOGGLE.getKeybind().setCallback(
                new KeyCallbackToggleBooleanConfigWithMessage(Configs.Generic.DEPRINTER_ENABLED));

        Hotkeys.OPEN_GUI_CONFIGS.getKeybind().setCallback(new OpenGuiCallback());
    }

    private static class OpenGuiCallback implements IHotkeyCallback
    {
        @Override
        public boolean onKeyAction(KeyAction action, IKeybind key)
        {
            GuiBase.openGui(new GuiConfigs());
            return true;
        }
    }
}
