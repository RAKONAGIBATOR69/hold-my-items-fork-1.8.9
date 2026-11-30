package de.bene2212.holdmyitems.config;

import de.bene2212.holdmyitems.HoldMyItemsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.fml.client.IModGuiFactory;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.IConfigElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class HoldMyItemsGuiFactory implements IModGuiFactory {

    @Override
    public void initialize(Minecraft minecraftInstance) {
    }

    @Override
    public Class<? extends GuiScreen> mainConfigGuiClass() {
        return HoldMyItemsConfigScreen.class;
    }

    @Override
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
        return null;
    }

    @Override
    public RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement element) {
        return null;
    }

    public static class HoldMyItemsConfigScreen extends GuiConfig {
        public HoldMyItemsConfigScreen(GuiScreen parentScreen) {
            super(
                parentScreen,
                getConfigElements(),
                HoldMyItemsMod.MODID,
                false,
                false,
                GuiConfig.getAbridgedConfigPath(HoldMyItemsConfig.config.toString())
            );
        }

        private static List<IConfigElement> getConfigElements() {
            List<IConfigElement> list = new ArrayList<IConfigElement>();
            for (String category : HoldMyItemsConfig.config.getCategoryNames()) {
                list.add(new ConfigElement(HoldMyItemsConfig.config.getCategory(category)));
            }
            return list;
        }
    }
}
