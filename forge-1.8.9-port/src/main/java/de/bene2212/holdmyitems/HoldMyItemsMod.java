package de.bene2212.holdmyitems;

import de.bene2212.holdmyitems.config.HoldMyItemsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;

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

    public static KeyBinding inspectKeyBinding;
    public static boolean inspectActive = false;
    public static float inspectProgress = 0.0F;
    private static int lastSlot = -1;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        HoldMyItemsConfig.init(event.getSuggestedConfigurationFile());
        MinecraftForge.EVENT_BUS.register(this);
        prevTime = getHighResTimeSeconds();
        LOGGER.info("Hold My Items Reforged (1.8.9 Forge port) initialized.");
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        inspectKeyBinding = new KeyBinding(
            "key.holdmyitems.inspect",
            Keyboard.KEY_F,
            "key.categories.holdmyitems"
        );
        ClientRegistry.registerKeyBinding(inspectKeyBinding);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) {
            inspectActive = false;
            inspectProgress = 0.0F;
            lastSlot = -1;
            return;
        }

        int currentSlot = mc.thePlayer.inventory.currentItem;
        if (currentSlot != lastSlot) {
            lastSlot = currentSlot;
            inspectActive = false;
            inspectProgress = 0.0F;
        }

        if (inspectKeyBinding != null && mc.currentScreen == null) {
            while (inspectKeyBinding.isPressed()) {
                if (!HoldMyItemsConfig.enableInspectAnimation) {
                    continue;
                }
                if (mc.thePlayer.isUsingItem()) {
                    continue;
                }
                if (!inspectActive || inspectProgress > 0.10F) {
                    inspectActive = true;
                    inspectProgress = 0.0F;
                }
            }
        }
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

        if (inspectActive) {
            if (mc.thePlayer == null || mc.thePlayer.isUsingItem() || mc.thePlayer.swingProgress > 0.0F) {
                inspectActive = false;
                inspectProgress = 0.0F;
            } else if (!mc.isGamePaused()) {
                double duration = Math.max(0.35D, HoldMyItemsConfig.inspectDuration);
                boolean holdingAtInspectPeak = inspectKeyBinding != null
                    && inspectKeyBinding.isKeyDown()
                    && inspectProgress >= 0.48F
                    && inspectProgress <= 0.56F;
                if (!holdingAtInspectPeak) {
                    inspectProgress += (float) (deltaTime / duration);
                }
                if (inspectProgress >= 1.0F) {
                    inspectActive = false;
                    inspectProgress = 0.0F;
                }
            }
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
