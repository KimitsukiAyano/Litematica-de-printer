package com.deprinter.litematicadeprinter.event;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.hotkeys.IHotkeyCallback;
import fi.dy.masa.malilib.hotkeys.IKeybind;
import fi.dy.masa.malilib.hotkeys.KeyAction;
import fi.dy.masa.malilib.util.InfoUtils;

import com.deprinter.litematicadeprinter.config.Configs;
import com.deprinter.litematicadeprinter.config.Hotkeys;
import com.deprinter.litematicadeprinter.gui.GuiConfigs;

public class KeyCallbacks
{
    public static void init(MinecraftClient mc)
    {
        Hotkeys.DEPRINTER_TOGGLE.getKeybind().setCallback(new ToggleDeprinterCallback(mc));
        Hotkeys.OPEN_GUI_CONFIGS.getKeybind().setCallback(new OpenGuiCallback());
    }

    /**
     * Toggles the deprinter on/off, prints a status message, and (optionally) switches the camera to
     * third person while it is on, restoring the previous view when it is turned off.
     */
    private static class ToggleDeprinterCallback implements IHotkeyCallback
    {
        private final MinecraftClient mc;
        private Perspective savedPerspective = Perspective.FIRST_PERSON;

        private ToggleDeprinterCallback(MinecraftClient mc)
        {
            this.mc = mc;
        }

        @Override
        public boolean onKeyAction(KeyAction action, IKeybind key)
        {
            boolean enabled = Configs.Generic.DEPRINTER_ENABLED.getBooleanValue() == false;
            Configs.Generic.DEPRINTER_ENABLED.setBooleanValue(enabled);

            InfoUtils.printActionbarMessage(enabled
                    ? "litematica_deprinter.message.toggled_on"
                    : "litematica_deprinter.message.toggled_off");

            if (Configs.Generic.THIRD_PERSON_ON_TOGGLE.getBooleanValue() && this.mc.options != null)
            {
                if (enabled)
                {
                    this.savedPerspective = this.mc.options.getPerspective();
                    this.mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
                }
                else
                {
                    this.mc.options.setPerspective(this.savedPerspective);
                }
            }

            return true;
        }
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
