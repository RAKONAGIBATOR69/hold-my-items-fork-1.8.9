# Hold My Items - Reforged (Minecraft 1.8.9 Forge Port)

Ported from **Hold My Items - Reforged** (MIT License, by `bene2212`, original Fabric mod by `thesapling`) and `Leclowndu93150/Hold-My-Items-Neo`.

## Features Ported to 1.8.9 Forge
- **First-Person Arm & Item Rendering**: Renders your player's 3D arm physically holding items, tools, swords, shovels, torches, and blocks (`MixinItemRenderer` targeting `ItemRenderer.renderItemInFirstPerson`).
- **1.8.9 Sword Blocking & Use Animations**: Custom arm + sword guard pose for `EnumAction.BLOCK`, plus `EnumAction.EAT`, `EnumAction.DRINK`, and `EnumAction.BOW`.
- **Empty-Hand Punching**: Custom `easeInOutBack` punch motion with configurable `swingSpeed` (`MixinEntityLivingBase` targeting `getArmSwingAnimationEnd`).
- **Contextual Animations**: Ladder climbing (`isOnLadder`), underwater swimming (`isInWater`), spring-damper torch sway (`swingAngleX/Y`), squishy slime/plant bounce (`vertAngleYSlime`), and Nether Star hover pulse.
- **3D Bucket Models & Textures**: Adapted Blockbench 3D models (`bucket.json`, `water_bucket.json`, `lava_bucket.json`, `milk_bucket.json`) converted from 1.20.1 `item/` + `firstperson_righthand` format to 1.8.9 `items/` + `firstperson` format.
- **In-Game Config GUI**: Accessible via `Mods -> Hold My Items -> Config` (`HoldMyItemsGuiFactory`).

## Building the `.jar` (Java 8 Required)
1. Install **JDK 8** (e.g. Eclipse Temurin 8).
2. Run Gradle setup and build:
   ```bash
   gradle setupDecompWorkspace
   gradle build
   ```
3. Grab the compiled mod from `build/libs/holdmyitems-reforged-1.8.9-2.0.0-1.8.9.jar` and drop it into `.minecraft/mods/` alongside Minecraft Forge `1.8.9-11.15.1.2318`.
