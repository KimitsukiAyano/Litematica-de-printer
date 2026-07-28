package com.deprinter.litematicadeprinter.gui;

import java.util.List;
import java.util.Objects;

import fi.dy.masa.malilib.config.IConfigBase;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.GuiConfigsBase;
import fi.dy.masa.malilib.gui.button.ButtonBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.util.StringUtils;

import com.deprinter.litematicadeprinter.Reference;
import com.deprinter.litematicadeprinter.config.Configs;
import com.deprinter.litematicadeprinter.config.Hotkeys;

public class GuiConfigs extends GuiConfigsBase
{
    private static ConfigGuiTab tab = ConfigGuiTab.GENERIC;

    public GuiConfigs()
    {
        super(10, 50, Reference.MOD_ID, null, "litematica_deprinter.gui.title.configs", Reference.MOD_VERSION);
    }

    @Override
    public void initGui()
    {
        super.initGui();
        this.clearOptions();

        int x = 10;
        int y = 26;

        x += this.createButton(x, y, ConfigGuiTab.GENERIC);
        x += this.createButton(x, y, ConfigGuiTab.HOTKEYS);
    }

    private int createButton(int x, int y, ConfigGuiTab tabIn)
    {
        ButtonGeneric button = new ButtonGeneric(x, y, -1, 20, StringUtils.translate(tabIn.getTranslationKey()));
        button.setEnabled(GuiConfigs.tab != tabIn);
        this.addButton(button, new ButtonListener(tabIn, this));

        return button.getWidth() + 2;
    }

    @Override
    protected boolean useKeybindSearch()
    {
        return GuiConfigs.tab == ConfigGuiTab.HOTKEYS;
    }

    @Override
    public List<ConfigOptionWrapper> getConfigs()
    {
        List<? extends IConfigBase> configs = switch (GuiConfigs.tab) {
            case GENERIC -> Configs.Generic.OPTIONS;
            case HOTKEYS -> Hotkeys.HOTKEY_LIST;
        };

        return ConfigOptionWrapper.createFor(configs);
    }

    public enum ConfigGuiTab
    {
        GENERIC ("litematica_deprinter.gui.button.config_gui.generic"),
        HOTKEYS ("litematica_deprinter.gui.button.config_gui.hotkeys");

        private final String translationKey;

        ConfigGuiTab(String translationKey)
        {
            this.translationKey = translationKey;
        }

        public String getTranslationKey()
        {
            return this.translationKey;
        }
    }

    private record ButtonListener(ConfigGuiTab tab, GuiConfigs parent) implements IButtonActionListener
    {
        @Override
        public void actionPerformedWithButton(ButtonBase button, int mouseButton)
        {
            GuiConfigs.tab = this.tab;
            this.parent.reCreateListWidget();
            Objects.requireNonNull(this.parent.getListWidget()).resetScrollbarPosition();
            this.parent.initGui();
            GuiBase.openGui(this.parent);
        }
    }
}
