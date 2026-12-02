package de.bene2212.holdmyitems;

import de.bene2212.holdmyitems.animation.AnimationDefinition;
import de.bene2212.holdmyitems.animation.AnimationStorage;
import de.bene2212.holdmyitems.animation.AnimationTrigger;
import de.bene2212.holdmyitems.config.GuiAnimationEditor;
import de.bene2212.holdmyitems.config.HoldMyItemsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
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
    public static final String VERSION = "2.0.2-1.8.9";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    private static double prevTime = 0.0D;
    public static double deltaTime = 0.016D;

    public static KeyBinding inspectKeyBinding;
    public static KeyBinding editorKeyBinding;

    public static boolean inspectActive = false;
    public static float inspectProgress = 0.0F;
    public static AnimationDefinition activeInspectDef = null;
    private static int lastSlot = -1;

    // Live preview state controlled by GuiAnimationEditor
    public static boolean editorPreviewActive = false;
    public static boolean editorPreviewPlaying = false;
    public static float editorPreviewProgress = 0.0F;
    public static AnimationDefinition editorPreviewDef = null;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        HoldMyItemsConfig.init(event.getModConfigurationDirectory());
        AnimationStorage.init(event.getModConfigurationDirectory());
        MinecraftForge.EVENT_BUS.register(this);
        prevTime = getHighResTimeSeconds();
        LOGGER.info("Hold My Items Reforged (1.8.9 Forge port) v{} initialized. Animations dir: {}",
            VERSION, AnimationStorage.getAnimationsDir());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        inspectKeyBinding = new KeyBinding(
            "key.holdmyitems.inspect",
            Keyboard.KEY_F,
            "key.categories.holdmyitems"
        );
        editorKeyBinding = new KeyBinding(
            "key.holdmyitems.editor",
            Keyboard.KEY_K,
            "key.categories.holdmyitems"
        );
        ClientRegistry.registerKeyBinding(inspectKeyBinding);
        ClientRegistry.registerKeyBinding(editorKeyBinding);
    }

    public static boolean isInspectOrPreviewActive() {
        return (inspectActive && activeInspectDef != null) || (editorPreviewActive && editorPreviewDef != null);
    }

    public static float getActiveInspectProgress() {
        if (editorPreviewActive && editorPreviewDef != null) {
            return editorPreviewProgress;
        }
        return inspectProgress;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();

        if (editorKeyBinding != null && mc.currentScreen == null) {
            while (editorKeyBinding.isPressed()) {
                mc.displayGuiScreen(new GuiAnimationEditor(null));
                return;
            }
        }

        if (mc.thePlayer == null) {
            inspectActive = false;
            inspectProgress = 0.0F;
            activeInspectDef = null;
            lastSlot = -1;
            return;
        }

        int currentSlot = mc.thePlayer.inventory.currentItem;
        if (currentSlot != lastSlot) {
            lastSlot = currentSlot;
            inspectActive = false;
            inspectProgress = 0.0F;
            activeInspectDef = null;
        }

        if (inspectKeyBinding != null && mc.currentScreen == null) {
            while (inspectKeyBinding.isPressed()) {
                if (!HoldMyItemsConfig.enableInspectAnimation) {
                    continue;
                }
                if (mc.thePlayer.isUsingItem()) {
                    continue;
                }
                ItemStack held = mc.thePlayer.getHeldItem();
                if (held != null && (HoldMyItemsConfig.isItemDisabled(held.getItem()) || HoldMyItemsConfig.isModExcluded(held.getItem()))) {
                    continue;
                }
                AnimationDefinition resolved = AnimationStorage.findBestAnimation(AnimationTrigger.INSPECT_KEY, held);
                if (resolved == null) {
                    continue;
                }
                if (!inspectActive || inspectProgress > 0.08F) {
                    activeInspectDef = resolved;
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
        if (mc.isGamePaused() && !(mc.currentScreen instanceof GuiAnimationEditor)) {
            deltaTime = 0.0D;
        } else {
            if (deltaTime < 0.0D) {
                deltaTime = 0.0D;
            }
            deltaTime = Math.min(0.05D, deltaTime);
        }

        if (editorPreviewActive && editorPreviewPlaying && editorPreviewDef != null) {
            double dur = Math.max(0.20D, editorPreviewDef.durationSeconds / Math.max(0.25F, HoldMyItemsConfig.inspectSpeedMultiplier));
            editorPreviewProgress += (float) (deltaTime / dur);
            if (editorPreviewProgress >= 1.0F) {
                editorPreviewProgress -= 1.0F;
            }
        }

        if (inspectActive) {
            if (mc.thePlayer == null || mc.thePlayer.isUsingItem() || mc.thePlayer.swingProgress > 0.0F || activeInspectDef == null) {
                inspectActive = false;
                inspectProgress = 0.0F;
                activeInspectDef = null;
            } else if (!mc.isGamePaused()) {
                double duration = Math.max(0.20D, activeInspectDef.durationSeconds / Math.max(0.25F, HoldMyItemsConfig.inspectSpeedMultiplier));
                float peak = activeInspectDef.peakTime;
                boolean holdingAtPeak = activeInspectDef.holdAtPeak
                    && inspectKeyBinding != null
                    && inspectKeyBinding.isKeyDown()
                    && inspectProgress >= peak - 0.03F
                    && inspectProgress <= peak + 0.04F;
                if (!holdingAtPeak) {
                    inspectProgress += (float) (deltaTime / duration);
                }
                if (inspectProgress >= 1.0F) {
                    inspectActive = false;
                    inspectProgress = 0.0F;
                    activeInspectDef = null;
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
