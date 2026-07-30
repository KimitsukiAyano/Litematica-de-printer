package com.deprinter.litematicadeprinter.config;

import java.io.File;

import com.google.common.collect.ImmutableList;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fi.dy.masa.malilib.config.ConfigUtils;
import fi.dy.masa.malilib.config.IConfigBase;
import fi.dy.masa.malilib.config.IConfigHandler;
import fi.dy.masa.malilib.config.options.ConfigBoolean;
import fi.dy.masa.malilib.config.options.ConfigDouble;
import fi.dy.masa.malilib.config.options.ConfigInteger;
import fi.dy.masa.malilib.config.options.ConfigOptionList;
import fi.dy.masa.malilib.util.FileUtils;
import fi.dy.masa.malilib.util.JsonUtils;

import com.deprinter.litematicadeprinter.Reference;

public class Configs implements IConfigHandler
{
    private static final String CONFIG_FILE_NAME = Reference.MOD_ID + ".json";

    public static class Generic
    {
        public static final ConfigBoolean DEPRINTER_ENABLED = new ConfigBoolean(
                "deprinterEnabled", false,
                "litematica_deprinter.config.generic.comment.deprinterEnabled")
                .translatedName("litematica_deprinter.config.generic.name.deprinterEnabled");

        public static final ConfigOptionList DESTROY_MODE = new ConfigOptionList(
                "destroyMode", DestroyMode.EXTRAS,
                "litematica_deprinter.config.generic.comment.destroyMode")
                .translatedName("litematica_deprinter.config.generic.name.destroyMode");

        // Blocks per second the deprinter is allowed to *start* mining. Vanilla mining timing is
        // still fully respected per block; this only throttles how often a new block is engaged.
        public static final ConfigInteger MINING_ATTEMPTS_PER_SECOND = new ConfigInteger(
                "miningAttemptsPerSecond", 10, 1, 20, true,
                "litematica_deprinter.config.generic.comment.miningAttemptsPerSecond")
                .translatedName("litematica_deprinter.config.generic.name.miningAttemptsPerSecond");

        // How far from the player (blocks) to scan for target blocks. Clamped to the player's
        // vanilla block-interaction range at mining time, so this can never exceed a fair reach.
        public static final ConfigDouble SCAN_RANGE = new ConfigDouble(
                "scanRange", 4.5, 1.0, 6.0, true,
                "litematica_deprinter.config.generic.comment.scanRange")
                .translatedName("litematica_deprinter.config.generic.name.scanRange");

        // Rotate the real player view (and send it to the server) toward the target block.
        // Leaving this on is what keeps the mod fair; it is not recommended to turn it off.
        public static final ConfigBoolean SEND_REAL_ROTATION = new ConfigBoolean(
                "sendRealRotation", true,
                "litematica_deprinter.config.generic.comment.sendRealRotation")
                .translatedName("litematica_deprinter.config.generic.name.sendRealRotation");

        // Switch to the correct tool (by vanilla tool class) already present in the hotbar before
        // mining each block. Never pulls items from the rest of the inventory.
        public static final ConfigBoolean AUTO_SWITCH_TOOL = new ConfigBoolean(
                "autoSwitchTool", true,
                "litematica_deprinter.config.generic.comment.autoSwitchTool")
                .translatedName("litematica_deprinter.config.generic.name.autoSwitchTool");

        // ON  : break blocks grouped by tool priority (pickaxe > shears > axe > shovel > hoe > hand),
        //       nearest/visible first within each group.
        // OFF : break nearest/visible first, switching to the correct tool per block.
        public static final ConfigBoolean TOOL_PRIORITY_ORDER = new ConfigBoolean(
                "toolPriorityOrder", true,
                "litematica_deprinter.config.generic.comment.toolPriorityOrder")
                .translatedName("litematica_deprinter.config.generic.name.toolPriorityOrder");

        // When the toggle hotkey is pressed, switch the camera to third person while the deprinter
        // is on (and back to the previous view when turned off).
        public static final ConfigBoolean THIRD_PERSON_ON_TOGGLE = new ConfigBoolean(
                "thirdPersonOnToggle", true,
                "litematica_deprinter.config.generic.comment.thirdPersonOnToggle")
                .translatedName("litematica_deprinter.config.generic.name.thirdPersonOnToggle");

        // Render a box around the block currently being targeted.
        public static final ConfigBoolean RENDER_TARGET = new ConfigBoolean(
                "renderTarget", true,
                "litematica_deprinter.config.generic.comment.renderTarget")
                .translatedName("litematica_deprinter.config.generic.name.renderTarget");

        public static final ConfigBoolean DEBUG_LOGGING = new ConfigBoolean(
                "debugLogging", false,
                "litematica_deprinter.config.generic.comment.debugLogging")
                .translatedName("litematica_deprinter.config.generic.name.debugLogging");

        public static final ImmutableList<IConfigBase> OPTIONS = ImmutableList.of(
                DEPRINTER_ENABLED,
                DESTROY_MODE,
                MINING_ATTEMPTS_PER_SECOND,
                SCAN_RANGE,
                SEND_REAL_ROTATION,
                AUTO_SWITCH_TOOL,
                TOOL_PRIORITY_ORDER,
                THIRD_PERSON_ON_TOGGLE,
                RENDER_TARGET,
                DEBUG_LOGGING
        );
    }

    public static void loadFromFile()
    {
        File configFile = new File(FileUtils.getConfigDirectoryAsPath().toFile(), CONFIG_FILE_NAME);

        if (configFile.exists() && configFile.isFile() && configFile.canRead())
        {
            JsonElement element = JsonUtils.parseJsonFile(configFile);

            if (element != null && element.isJsonObject())
            {
                JsonObject root = element.getAsJsonObject();

                ConfigUtils.readConfigBase(root, "Generic", Generic.OPTIONS);
                ConfigUtils.readConfigBase(root, "Hotkeys", Hotkeys.HOTKEY_LIST);
            }
        }
    }

    public static void saveToFile()
    {
        File dir = FileUtils.getConfigDirectoryAsPath().toFile();

        if ((dir.exists() && dir.isDirectory()) || dir.mkdirs())
        {
            JsonObject root = new JsonObject();

            ConfigUtils.writeConfigBase(root, "Generic", Generic.OPTIONS);
            ConfigUtils.writeConfigBase(root, "Hotkeys", Hotkeys.HOTKEY_LIST);

            JsonUtils.writeJsonToFile(root, new File(dir, CONFIG_FILE_NAME));
        }
    }

    @Override
    public void load()
    {
        loadFromFile();
    }

    @Override
    public void save()
    {
        saveToFile();
    }
}
