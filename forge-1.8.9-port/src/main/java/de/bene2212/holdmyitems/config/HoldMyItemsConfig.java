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

    public static double animationSpeed = 8.0D;
    public static boolean enableSwimmingAnimation = true;
    public static int swingSpeed = 9;
    public static boolean enableClimbAndCrawlAnimation = true;
    public static boolean enablePunchingAnimation = true;
    public static boolean enableInspectAnimation = true;
    public static double inspectDuration = 1.25D;
    public static int inspectSpins = 1;
    public static boolean enableThirdPersonAnimations = true;

    public static double viewmodelXOffset = 0.0D;
    public static double viewmodelYOffset = 0.0D;
    public static double viewmodelZOffset = 0.0D;

    public static boolean mb3dCompat = false;
    public static List<String> excludedModIds = new ArrayList<String>();
    public static List<String> disabledItems = new ArrayList<String>();

    private static final Set<Item> disabledItemCache = new HashSet<Item>();
    private static final List<Pattern> disabledItemPatterns = new ArrayList<Pattern>();
    private static boolean patternsInitialized = false;

    private HoldMyItemsConfig() {}

    public static void init(File configFile) {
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

            animationSpeed = config.getFloat(
                "animationSpeed",
                "animations",
                8.0F,
                1.0F,
                15.0F,
                "Choose your preferred animation speed (1.0 - 15.0)"
            );
            enableSwimmingAnimation = config.getBoolean(
                "enableSwimmingAnimation",
                "animations",
                true,
                "Enable or disable swimming animation when moving underwater"
            );
            swingSpeed = config.getInt(
                "swingSpeed",
                "animations",
                9,
                6,
                12,
                "Swing animation duration in ticks (6 - 12)"
            );
            enableClimbAndCrawlAnimation = config.getBoolean(
                "enableClimbAndCrawlAnimation",
                "animations",
                true,
                "Enable or disable ladder climb and sneak-crawl animation"
            );
            enablePunchingAnimation = config.getBoolean(
                "enablePunchingAnimation",
                "animations",
                true,
                "Enable or disable empty-hand punching animation"
            );
            enableInspectAnimation = config.getBoolean(
                "enableInspectAnimation",
                "animations",
                true,
                "Enable or disable CS-style item spin/inspect animation on key press"
            );
            inspectDuration = config.getFloat(
                "inspectDuration",
                "animations",
                1.25F,
                0.35F,
                3.0F,
                "Duration of the item inspect spin animation in seconds (0.35 - 3.0)"
            );
            inspectSpins = config.getInt(
                "inspectSpins",
                "animations",
                1,
                1,
                4,
                "Number of 360-degree spins performed during item inspect (1 - 4)"
            );
            enableThirdPersonAnimations = config.getBoolean(
                "enableThirdPersonAnimations",
                "animations",
                true,
                "Enable third-person character held-item poses, sprint lean, swimming, and idle breathing"
            );

            viewmodelXOffset = config.getFloat(
                "viewmodelXOffset",
                "positions",
                0.0F,
                -10.0F,
                10.0F,
                "Viewmodel X Offset"
            );
            viewmodelYOffset = config.getFloat(
                "viewmodelYOffset",
                "positions",
                0.0F,
                -10.0F,
                10.0F,
                "Viewmodel Y Offset"
            );
            viewmodelZOffset = config.getFloat(
                "viewmodelZOffset",
                "positions",
                0.0F,
                -10.0F,
                10.0F,
                "Viewmodel Z Offset"
            );

            mb3dCompat = config.getBoolean(
                "mb3DCompat",
                "misc",
                false,
                "Enable MB3D / 3D resourcepack compatibility mode"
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
                "List of items to disable custom rendering for. Supports * wildcards (e.g. 'minecraft:*_sword')."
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
