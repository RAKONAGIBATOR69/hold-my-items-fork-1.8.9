package de.bene2212.holdmyitems.config;

import de.bene2212.holdmyitems.HoldMyItemsMod;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.registry.GameData;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class HoldMyItemsConfig {

    public static Configuration config;

    // Vanilla-first by default: standard Minecraft animations play normally,
    // and CS-style inspect animations play ONLY when pressing the bound Inspect key.
    public static boolean vanillaAnimations = true;
    public static boolean enableInspectAnimation = true;
    public static boolean enableThirdPersonInspect = true;
    public static float inspectSpeedMultiplier = 1.0F;

    // Optional custom overrides (disabled by default to preserve vanilla Minecraft feel)
    public static boolean enableCustomSwingSpeed = false;
    public static int swingSpeed = 6;
    public static boolean enableThirdPersonAnimations = false;

    public static double viewmodelXOffset = 0.0D;
    public static double viewmodelYOffset = 0.0D;
    public static double viewmodelZOffset = 0.0D;

    public static List<String> excludedModIds = new ArrayList<String>();
    public static List<String> disabledItems = new ArrayList<String>();

    private static final Set<Item> disabledItemCache = new HashSet<Item>();
    private static final List<Pattern> disabledItemPatterns = new ArrayList<Pattern>();
    private static boolean patternsInitialized = false;

    private HoldMyItemsConfig() {}

    public static void init(File modConfigDir) {
        File folder = new File(modConfigDir, "holdmyitems");
        if (!folder.exists()) {
            folder.mkdirs();
        }
        File configFile = new File(folder, "holdmyitems.cfg");
        if (config == null) {
            config = new Configuration(configFile);
        }
        syncFromConfig();
    }

    public static void syncFromConfig() {
        if (config == null) {
            return;
        }
        try {
            config.load();

            vanillaAnimations = config.getBoolean(
                "vanillaAnimations",
                "animations",
                true,
                "Keep standard vanilla Minecraft animations by default (CS animations trigger only on bound Inspect key)."
            );
            enableInspectAnimation = config.getBoolean(
                "enableInspectAnimation",
                "animations",
                true,
                "Enable or disable CS-style inspect animations when pressing the Inspect key."
            );
            enableThirdPersonInspect = config.getBoolean(
                "enableThirdPersonInspect",
                "animations",
                true,
                "Raise arm cleanly in third-person view while playing CS inspect animation."
            );
            inspectSpeedMultiplier = config.getFloat(
                "inspectSpeedMultiplier",
                "animations",
                1.0F,
                0.25F,
                3.0F,
                "Global playback speed multiplier for CS inspect animations (0.25 - 3.0)."
            );
            enableCustomSwingSpeed = config.getBoolean(
                "enableCustomSwingSpeed",
                "animations",
                false,
                "Override vanilla 6-tick swing duration (only active when vanillaAnimations is false)."
            );
            swingSpeed = config.getInt(
                "swingSpeed",
                "animations",
                6,
                6,
                12,
                "Custom swing duration in ticks (6 = vanilla)."
            );
            enableThirdPersonAnimations = config.getBoolean(
                "enableThirdPersonAnimations",
                "animations",
                false,
                "Enable optional custom third-person idle/sprint/tool poses even when not inspecting."
            );

            viewmodelXOffset = config.getFloat(
                "viewmodelXOffset",
                "positions",
                0.0F,
                -2.0F,
                2.0F,
                "Viewmodel X Offset during custom/inspect animations"
            );
            viewmodelYOffset = config.getFloat(
                "viewmodelYOffset",
                "positions",
                0.0F,
                -2.0F,
                2.0F,
                "Viewmodel Y Offset during custom/inspect animations"
            );
            viewmodelZOffset = config.getFloat(
                "viewmodelZOffset",
                "positions",
                0.0F,
                -2.0F,
                2.0F,
                "Viewmodel Z Offset during custom/inspect animations"
            );

            String[] defaultMods = new String[] { "flansmod", "customnpcs" };
            excludedModIds = Arrays.asList(config.getStringList(
                "modsThatHandleTheirOwnRendering",
                "modRenderExclusions",
                defaultMods,
                "List of mod IDs whose items handle their own first-person rendering."
            ));

            disabledItems = Arrays.asList(config.getStringList(
                "disabledItems",
                "itemRenderExclusions",
                new String[0],
                "List of items to disable custom inspect animations for. Supports * wildcards (e.g. 'minecraft:*_sword')."
            ));

            patternsInitialized = false;
        } catch (Exception e) {
            HoldMyItemsMod.LOGGER.error("Failed to load Hold My Items 1.8.9 config", e);
        } finally {
            if (config.hasChanged()) {
                config.save();
            }
        }
    }

    public static void setVanillaAnimations(boolean vanillaOnly) {
        vanillaAnimations = vanillaOnly;
        if (config != null) {
            config.get("animations", "vanillaAnimations", true).set(vanillaOnly);
            config.save();
        }
    }

    private static void initPatterns() {
        if (patternsInitialized) {
            return;
        }
        patternsInitialized = true;
        disabledItemCache.clear();
        disabledItemPatterns.clear();

        for (String itemName : disabledItems) {
            if (itemName == null || itemName.trim().isEmpty()) {
                continue;
            }
            if (itemName.contains("*")) {
                try {
                    String regex = itemName.replace(".", "\\.").replace("*", ".*");
                    disabledItemPatterns.add(Pattern.compile(regex));
                } catch (Exception e) {
                    HoldMyItemsMod.LOGGER.error("Invalid regex pattern in config: {}", itemName, e);
                }
            } else {
                ResourceLocation itemId = new ResourceLocation(itemName);
                Item item = GameData.getItemRegistry().getObject(itemId);
                if (item != null) {
                    disabledItemCache.add(item);
                } else {
                    disabledItemPatterns.add(Pattern.compile(Pattern.quote(itemName)));
                }
            }
        }
    }

    public static boolean isItemDisabled(Item item) {
        if (item == null) {
            return false;
        }
        initPatterns();
        if (disabledItemCache.contains(item)) {
            return true;
        }
        ResourceLocation id = GameData.getItemRegistry().getNameForObject(item);
        if (id != null) {
            String fullId = id.toString();
            for (Pattern pattern : disabledItemPatterns) {
                if (pattern.matcher(fullId).matches()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isModExcluded(Item item) {
        if (item == null || excludedModIds.isEmpty()) {
            return false;
        }
        ResourceLocation id = GameData.getItemRegistry().getNameForObject(item);
        if (id == null) {
            return false;
        }
        String namespace = id.getResourceDomain();
        for (String modId : excludedModIds) {
            if (namespace.equalsIgnoreCase(modId)) {
                return true;
            }
        }
        return false;
    }
}
