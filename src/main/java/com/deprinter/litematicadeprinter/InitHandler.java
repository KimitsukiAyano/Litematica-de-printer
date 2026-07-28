package com.deprinter.litematicadeprinter;

import net.minecraft.client.MinecraftClient;

import fi.dy.masa.malilib.config.ConfigManager;
import fi.dy.masa.malilib.event.InputEventHandler;
import fi.dy.masa.malilib.event.RenderEventHandler;
import fi.dy.masa.malilib.event.TickHandler;
import fi.dy.masa.malilib.interfaces.IInitializationHandler;

import com.deprinter.litematicadeprinter.config.Configs;
import com.deprinter.litematicadeprinter.deprinter.DeprinterHandler;
import com.deprinter.litematicadeprinter.event.InputHandler;
import com.deprinter.litematicadeprinter.event.KeyCallbacks;

public class InitHandler implements IInitializationHandler
{
    @Override
    public void registerModHandlers()
    {
        ConfigManager.getInstance().registerConfigHandler(Reference.MOD_ID, new Configs());

        InputEventHandler.getKeybindManager().registerKeybindProvider(InputHandler.getInstance());

        TickHandler.getInstance().registerClientTickHandler(DeprinterHandler.getInstance());
        RenderEventHandler.getInstance().registerWorldLastRenderer(DeprinterHandler.getInstance());

        KeyCallbacks.init(MinecraftClient.getInstance());

        LitematicaDeprinter.LOGGER.info("Litematica Deprinter initialized (handlers registered)");
    }
}
