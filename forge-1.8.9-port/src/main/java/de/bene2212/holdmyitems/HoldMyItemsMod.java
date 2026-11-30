package de.bene2212.holdmyitems;

import de.bene2212.holdmyitems.config.HoldMyItemsConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.Sys;

@Mod(
    modid = HoldMyItemsMod.MODID,
    name = HoldMyItemsMod.NAME,
    version = HoldMyItemsMod.VERSION,
    clientSideOnly = true,
    acceptedMinecraftVersions = "[1.8.9]",
    guiFactory = "de.bene2212.holdmyitems.config.HoldMyItemsGuiFactory"
)
public class HoldMyItemsMod {

    public static final String MODID = "holdmyitems";
    public static final String NAME = "Hold My Items - Reforged (1.8.9)";
    public static final String VERSION = "2.0.0-1.8.9";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    private static double prevTime = 0.0D;
    public static double deltaTime = 0.016D;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        HoldMyItemsConfig.init(event.getSuggestedConfigurationFile());
        MinecraftForge.EVENT_BUS.register(this);
        prevTime = getHighResTimeSeconds();
        LOGGER.info("Hold My Items Reforged (1.8.9 Forge port) initialized.");
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        double currentTime = getHighResTimeSeconds();
        deltaTime = currentTime - prevTime;
        prevTime = currentTime;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.isGamePaused()) {
            deltaTime = 0.0D;
        } else {
            if (deltaTime < 0.0D) {
                deltaTime = 0.0D;
            }
            deltaTime = Math.min(0.05D, deltaTime);
        }
    }

    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (MODID.equals(event.modID)) {
            HoldMyItemsConfig.syncFromConfig();
        }
    }

    private static double getHighResTimeSeconds() {
        long res = Sys.getTimerResolution();
        if (res <= 0L) {
            return System.nanoTime() / 1_000_000_000.0D;
        }
        return (double) Sys.getTime() / (double) res;
    }
}
