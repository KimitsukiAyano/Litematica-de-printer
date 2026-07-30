package com.deprinter.litematicadeprinter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;

import fi.dy.masa.malilib.event.InitializationHandler;

import com.deprinter.litematicadeprinter.config.Configs;

public class LitematicaDeprinter implements ClientModInitializer
{
    public static final Logger LOGGER = LoggerFactory.getLogger(Reference.MOD_NAME);

    @Override
    public void onInitializeClient()
    {
        InitializationHandler.getInstance().registerInitializationHandler(new InitHandler());
    }

    public static void debugLog(String msg, Object... args)
    {
        if (Configs.Generic.DEBUG_LOGGING.getBooleanValue())
        {
            LOGGER.info(msg, args);
        }
    }
}
