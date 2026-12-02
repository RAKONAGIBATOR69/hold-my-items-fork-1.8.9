# Hold My Items - Reforged (Minecraft 1.8.9 Forge Port)

Ported for **Minecraft 1.8.9 (Forge 11.15.1.2318)** with Sponge Mixin 0.7.11.

## Features (v2.0.2)
- **Vanilla-First Gameplay**: Standard Minecraft 1.8.9 hand, swing, 1.8.9 sword block-hit, bow, eating/drinking, and third-person player animations are preserved cleanly by default.
- **Keybound CS-Style Inspect Animations (`F` key)**: Press or hold the configurable inspect key (`Options -> Controls -> Hold My Items (1.8.9)`) to trigger redesigned CS-style keyframed inspect animations tailored for swords, axes, pickaxes, shovels, hoes, 3D buckets, blocks, generic items, and empty hand.
- **In-Game Keyframe Animation Editor (`K` key or `Mods -> Hold My Items -> Config`)**:
  - Live translucent HUD editor with real-time in-hand viewport preview & scrubbing timeline.
  - Edit keyframes (`Time`, `Pos X/Y/Z`, `Rot X/Y/Z`, `Scale`, `Easing`), duration, target item category, and trigger mode (`INSPECT_KEY`, `HOLD_IDLE`, `SWING`).
  - Toggle between `Mode: Vanilla+CS` (default) and `Mode: Custom`.
- **Dedicated Animations Folder**: All animations are stored individually as editable `.json` files inside `.minecraft/config/holdmyitems/animations/`.

## Building the `.jar` (Java 8 Required)
1. Install **JDK 8** (e.g. Eclipse Temurin 8).
2. Run Gradle setup and build:
   ```bash
   gradle setupCiWorkspace build
   ```
3. Grab the compiled mod from `build/libs/holdmyitems-reforged-1.8.9-2.0.2-1.8.9.jar` and drop it into `.minecraft/mods/` alongside Minecraft Forge `1.8.9-11.15.1.2318`.
