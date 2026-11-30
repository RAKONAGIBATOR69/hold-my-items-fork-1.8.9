# Hold My Items - Reforged (Minecraft 1.8.9 Forge Port)

Ported from **Hold My Items - Reforged** (MIT License, by `bene2212`, original Fabric mod by `thesapling`) and `Leclowndu93150/Hold-My-Items-Neo`.

## Features Ported to 1.8.9 Forge
- **First-Person Arm & Item Rendering**: Renders your player's 3D arm physically holding items, tools, swords, shovels, torches, and blocks (`MixinItemRenderer` targeting `ItemRenderer.renderItemInFirstPerson`).
- **1.8.9 Sword Blocking & Use Animations**: Custom arm + sword guard pose for `EnumAction.BLOCK`, plus `EnumAction.EAT`, `EnumAction.DRINK`, and `EnumAction.BOW`.
- **Empty-Hand Punching**: Custom `easeInOutBack` punch motion with configurable `swingSpeed` (`MixinEntityLivingBase` targeting `getArmSwingAnimationEnd`).
- **Contextual Animations**: Ladder climbing (`isOnLadder`), underwater swimming (`isInWater`), spring-damper torch sway (`swingAngleX/Y`), squishy slime/plant bounce (`vertAngleYSlime`), and Nether Star hover pulse.
- **Distinct Tool Grips & Hand Physics**: Unique grip poses, swing arcs, and inertia weights for swords, axes, pickaxes, shovels, hoes, and throwables, plus spring-damper camera turn sway, jump/landing weight, walk bobbing, and subtle idle hand micro-motion.
- **3D Bucket Handle & Sloshing Liquid Physics**: Buckets (`bucket`, `water_bucket`, `lava_bucket`, `milk_bucket`) feature a 3D iron top handle held in the player's hand with pendulum gravity physics and real-time sloshing water, glowing lava, and milk inside.
- **In-Game Config GUI**: Accessible via `Mods -> Hold My Items -> Config` (`HoldMyItemsGuiFactory`).
- **CS-Style Item Spin / Inspect (`F` key)**: Press or hold the configurable inspect key (`Options -> Controls -> Hold My Items (1.8.9)`) to spin swords, tools, or any held item in your hand like a knife in CS, with configurable spin count and duration.
- **Third-Person Character & Item Poses**: Enhanced `MixinModelBiped` animations for idle breathing, sprint lean, underwater swimming, sword blocking, item inspect, and distinct third-person carry poses for swords, axes, pickaxes, shovels, buckets, and torches.

## Building the `.jar` (Java 8 Required)
1. Install **JDK 8** (e.g. Eclipse Temurin 8).
2. Run Gradle setup and build:
   ```bash
   gradle setupDecompWorkspace
   gradle build
   ```
3. Grab the compiled mod from `build/libs/holdmyitems-reforged-1.8.9-2.0.1-1.8.9.jar` and drop it into `.minecraft/mods/` alongside Minecraft Forge `1.8.9-11.15.1.2318`.
