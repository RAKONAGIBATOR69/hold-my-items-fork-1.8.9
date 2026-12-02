package de.bene2212.holdmyitems.animation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.bene2212.holdmyitems.HoldMyItemsMod;
import net.minecraft.item.ItemStack;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class AnimationStorage {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<AnimationDefinition> animations = new ArrayList<AnimationDefinition>();
    private static File animationsDir;

    private AnimationStorage() {}

    public static void init(File modConfigDir) {
        File root = new File(modConfigDir, "holdmyitems");
        animationsDir = new File(root, "animations");
        ensureDirectory();
        reloadAll();
        if (animations.isEmpty()) {
            resetDefaults();
        }
    }

    public static File getAnimationsDir() {
        return animationsDir;
    }

    private static void ensureDirectory() {
        if (animationsDir != null && !animationsDir.exists()) {
            animationsDir.mkdirs();
        }
    }

    public static List<AnimationDefinition> getAnimations() {
        return animations;
    }

    public static void reloadAll() {
        ensureDirectory();
        animations.clear();
        if (animationsDir == null || !animationsDir.exists()) {
            return;
        }
        File[] files = animationsDir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (!file.isFile() || !file.getName().toLowerCase().endsWith(".json")) {
                continue;
            }
            AnimationDefinition def = readFile(file);
            if (def != null) {
                String baseName = file.getName().substring(0, file.getName().length() - 5);
                def.id = sanitizeId(baseName);
                def.sanitize();
                animations.add(def);
            }
        }
        sortAnimations();
    }

    public static void resetDefaults() {
        ensureDirectory();
        if (animationsDir != null && animationsDir.exists()) {
            File[] existing = animationsDir.listFiles();
            if (existing != null) {
                for (File f : existing) {
                    if (f.isFile() && f.getName().toLowerCase().endsWith(".json")) {
                        f.delete();
                    }
                }
            }
        }
        animations.clear();
        List<AnimationDefinition> defaults = createDefaultAnimations();
        for (AnimationDefinition def : defaults) {
            def.sanitize();
            saveAnimation(def);
        }
        sortAnimations();
    }

    public static boolean saveAnimation(AnimationDefinition def) {
        if (def == null || animationsDir == null) {
            return false;
        }
        ensureDirectory();
        def.id = sanitizeId(def.id);
        def.sanitize();
        File target = new File(animationsDir, def.id + ".json");
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8));
            GSON.toJson(def, writer);
            writer.flush();

            boolean replaced = false;
            for (int i = 0; i < animations.size(); i++) {
                if (animations.get(i).id.equals(def.id)) {
                    animations.set(i, def);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) {
                animations.add(def);
            }
            sortAnimations();
            return true;
        } catch (Exception e) {
            HoldMyItemsMod.LOGGER.error("Failed to save animation {}", def.id, e);
            return false;
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static boolean renameAndSave(AnimationDefinition def, String oldId, String newId) {
        String cleanNew = sanitizeId(newId);
        if (!cleanNew.equals(oldId)) {
            cleanNew = ensureUniqueId(cleanNew);
            deleteFileOnly(oldId);
            def.id = cleanNew;
        }
        return saveAnimation(def);
    }

    public static void deleteAnimation(AnimationDefinition def) {
        if (def == null) {
            return;
        }
        deleteFileOnly(def.id);
        animations.remove(def);
    }

    private static void deleteFileOnly(String id) {
        if (animationsDir == null || id == null) {
            return;
        }
        File file = new File(animationsDir, sanitizeId(id) + ".json");
        if (file.exists()) {
            file.delete();
        }
    }

    public static String ensureUniqueId(String baseId) {
        String clean = sanitizeId(baseId);
        String candidate = clean;
        int counter = 2;
        while (existsId(candidate)) {
            candidate = clean + "_" + counter;
            counter++;
        }
        return candidate;
    }

    private static boolean existsId(String id) {
        for (AnimationDefinition def : animations) {
            if (def.id.equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }

    public static String sanitizeId(String raw) {
        if (raw == null) {
            return "animation";
        }
        String cleaned = raw.trim().toLowerCase().replaceAll("[^a-z0-9_\\-]", "_");
        while (cleaned.contains("__")) {
            cleaned = cleaned.replace("__", "_");
        }
        if (cleaned.isEmpty()) {
            return "animation";
        }
        return cleaned;
    }

    private static void sortAnimations() {
        Collections.sort(animations, new Comparator<AnimationDefinition>() {
            @Override
            public int compare(AnimationDefinition a, AnimationDefinition b) {
                int trigCmp = Integer.compare(a.trigger.ordinal(), b.trigger.ordinal());
                if (trigCmp != 0) {
                    return trigCmp;
                }
                return a.id.compareToIgnoreCase(b.id);
            }
        });
    }

    private static AnimationDefinition readFile(File file) {
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
            return GSON.fromJson(reader, AnimationDefinition.class);
        } catch (Exception e) {
            HoldMyItemsMod.LOGGER.error("Failed to read animation file {}", file.getName(), e);
            return null;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static AnimationDefinition findBestAnimation(AnimationTrigger trigger, ItemStack stack) {
        AnimationDefinition best = null;
        int bestScore = -1;
        for (AnimationDefinition def : animations) {
            if (!def.enabled || def.trigger != trigger) {
                continue;
            }
            if (!def.target.matches(stack)) {
                continue;
            }
            int score = def.target.getSpecificity();
            if (score > bestScore) {
                bestScore = score;
                best = def;
            }
        }
        return best;
    }

    private static List<AnimationDefinition> createDefaultAnimations() {
        List<AnimationDefinition> list = new ArrayList<AnimationDefinition>();

        // 1. CS Sword / Knife Spin & Inspect (clean forward spin in blade plane -> diagonal blade showcase -> seamless catch)
        list.add(new AnimationDefinition(
            "cs_sword_inspect",
            "CS Knife / Sword Spin",
            AnimationTrigger.INSPECT_KEY,
            AnimationTarget.SWORD,
            1.55F,
            true,
            0.55F,
            false
        )
            .addKeyframe(new AnimationKeyframe(0.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.14F, -0.14F, 0.10F, 0.06F, 22.0F, 16.0F, -12.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.40F, -0.26F, 0.20F, 0.12F, -352.0F, 46.0F, 20.0F, 1.03F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.55F, -0.24F, 0.18F, 0.14F, -348.0F, 58.0F, 24.0F, 1.03F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.78F, -0.18F, 0.13F, 0.08F, -368.0F, -36.0F, -16.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(1.00F, 0.00F, 0.00F, 0.00F, -360.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
        );

        // 2. CS Axe Tomahawk Flip & Inspect
        list.add(new AnimationDefinition(
            "cs_axe_inspect",
            "CS Axe Tomahawk Flip",
            AnimationTrigger.INSPECT_KEY,
            AnimationTarget.AXE,
            1.60F,
            true,
            0.55F,
            false
        )
            .addKeyframe(new AnimationKeyframe(0.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.16F, -0.12F, 0.08F, 0.04F, 18.0F, 12.0F, -10.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.42F, -0.24F, 0.18F, 0.10F, -350.0F, 44.0F, 16.0F, 1.02F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.55F, -0.22F, 0.16F, 0.13F, -346.0F, 56.0F, 20.0F, 1.02F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.80F, -0.14F, 0.10F, 0.06F, -366.0F, -24.0F, -12.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(1.00F, 0.00F, 0.00F, 0.00F, -360.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
        );

        // 3. CS Pickaxe Twirl & Inspect
        list.add(new AnimationDefinition(
            "cs_pickaxe_inspect",
            "CS Pickaxe Spin",
            AnimationTrigger.INSPECT_KEY,
            AnimationTarget.PICKAXE,
            1.45F,
            true,
            0.54F,
            false
        )
            .addKeyframe(new AnimationKeyframe(0.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.15F, -0.13F, 0.10F, 0.05F, 18.0F, 14.0F, -10.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.41F, -0.24F, 0.18F, 0.11F, -350.0F, 42.0F, 18.0F, 1.02F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.54F, -0.22F, 0.17F, 0.12F, -344.0F, 50.0F, 18.0F, 1.02F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.80F, -0.12F, 0.09F, 0.05F, -365.0F, -20.0F, -10.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(1.00F, 0.00F, 0.00F, 0.00F, -360.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
        );

        // 4. CS Shovel Upright Spin
        list.add(new AnimationDefinition(
            "cs_shovel_inspect",
            "CS Shovel Twirl",
            AnimationTrigger.INSPECT_KEY,
            AnimationTarget.SHOVEL,
            1.35F,
            true,
            0.52F,
            false
        )
            .addKeyframe(new AnimationKeyframe(0.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.22F, -0.20F, 0.16F, 0.10F, 14.0F, 160.0F, 12.0F, 1.02F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.52F, -0.22F, 0.18F, 0.12F, 16.0F, 395.0F, 16.0F, 1.02F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.78F, -0.14F, 0.11F, 0.06F, -10.0F, 330.0F, -8.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(1.00F, 0.00F, 0.00F, 0.00F, 0.0F, 360.0F, 0.0F, 1.00F, EasingType.SMOOTH))
        );

        // 5. CS Hoe Light Spin
        list.add(new AnimationDefinition(
            "cs_hoe_inspect",
            "CS Hoe Spin",
            AnimationTrigger.INSPECT_KEY,
            AnimationTarget.HOE,
            1.30F,
            true,
            0.52F,
            false
        )
            .addKeyframe(new AnimationKeyframe(0.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.14F, -0.12F, 0.10F, 0.05F, 16.0F, 12.0F, -10.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.42F, -0.22F, 0.17F, 0.10F, -352.0F, 44.0F, 14.0F, 1.02F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.54F, -0.20F, 0.15F, 0.12F, -346.0F, 48.0F, 16.0F, 1.02F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.80F, -0.10F, 0.08F, 0.04F, -364.0F, -18.0F, -8.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(1.00F, 0.00F, 0.00F, 0.00F, -360.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
        );

        // 6. CS Bucket Inspect (lifts 3D bucket & handle cleanly into view and tilts rim to inspect contents)
        list.add(new AnimationDefinition(
            "cs_bucket_inspect",
            "CS Bucket Inspect",
            AnimationTrigger.INSPECT_KEY,
            AnimationTarget.BUCKET,
            1.50F,
            true,
            0.50F,
            false
        )
            .addKeyframe(new AnimationKeyframe(0.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.24F, -0.20F, 0.18F, 0.14F, 22.0F, -22.0F, 8.0F, 1.04F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.50F, -0.22F, 0.20F, 0.16F, 28.0F, 18.0F, -14.0F, 1.06F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.76F, -0.18F, 0.16F, 0.12F, 24.0F, -26.0F, 12.0F, 1.03F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(1.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
        );

        // 7. CS Block 360 Showcase
        list.add(new AnimationDefinition(
            "cs_block_inspect",
            "CS Block 360 Inspect",
            AnimationTrigger.INSPECT_KEY,
            AnimationTarget.BLOCK,
            1.45F,
            true,
            0.50F,
            false
        )
            .addKeyframe(new AnimationKeyframe(0.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.24F, -0.20F, 0.16F, 0.12F, 14.0F, 95.0F, -10.0F, 1.05F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.50F, -0.22F, 0.18F, 0.14F, 18.0F, 195.0F, -6.0F, 1.08F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.78F, -0.16F, 0.12F, 0.08F, 10.0F, 300.0F, 6.0F, 1.03F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(1.00F, 0.00F, 0.00F, 0.00F, 0.0F, 360.0F, 0.0F, 1.00F, EasingType.SMOOTH))
        );

        // 8. CS Generic Item / Food / Pearl Inspect
        list.add(new AnimationDefinition(
            "cs_item_inspect",
            "CS Item Showcase",
            AnimationTrigger.INSPECT_KEY,
            AnimationTarget.ITEM,
            1.35F,
            true,
            0.50F,
            false
        )
            .addKeyframe(new AnimationKeyframe(0.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.25F, -0.22F, 0.18F, 0.14F, 12.0F, 54.0F, 16.0F, 1.05F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.50F, -0.24F, 0.20F, 0.16F, -8.0F, 72.0F, 22.0F, 1.06F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.78F, -0.16F, 0.14F, 0.08F, 10.0F, -45.0F, -14.0F, 1.02F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(1.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
        );

        // 9. CS Empty Hand / Glove Inspect
        list.add(new AnimationDefinition(
            "cs_hand_inspect",
            "CS Glove / Hand Inspect",
            AnimationTrigger.INSPECT_KEY,
            AnimationTarget.EMPTY_HAND,
            1.30F,
            true,
            0.50F,
            true
        )
            .addKeyframe(new AnimationKeyframe(0.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.25F, -0.16F, 0.18F, 0.08F, 14.0F, 24.0F, 18.0F, 1.00F, EasingType.EASE_OUT))
            .addKeyframe(new AnimationKeyframe(0.50F, -0.18F, 0.20F, 0.10F, 10.0F, 36.0F, 24.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(0.78F, -0.14F, 0.14F, 0.06F, -10.0F, -28.0F, -16.0F, 1.00F, EasingType.SMOOTH))
            .addKeyframe(new AnimationKeyframe(1.00F, 0.00F, 0.00F, 0.00F, 0.0F, 0.0F, 0.0F, 1.00F, EasingType.SMOOTH))
        );

        return list;
    }
}
