# Liquid Glass (Fabric 1.21.11, client-only)

Cosmetic iOS-style Liquid Glass HUD pills + a settings menu (Right Shift). No gameplay effects.

## Build with GitHub Actions
1. Create a new empty GitHub repo.
2. Put the contents of this `Sonnet` folder at the repo root (so `build.gradle` and `.github/` are at the top level) and push.
3. Open the repo's **Actions** tab -> "Build Liquid Glass" -> wait for the green check.
4. Open the run, download the **LiquidGlass-jar** artifact, unzip it to get `liquid-glass-1.0.0.jar`.

## Install (Modrinth App / Launcher)
1. Create a profile: Minecraft 1.21.11, Fabric loader 0.20.1.
2. Add the Fabric API mod (Modrinth does this with "Add content" -> Fabric API).
3. Profile -> Mods -> Add from file -> pick the jar (or drop it in the profile's `mods` folder).
4. Launch, join a world, press **Right Shift**.

## Verify these before the first build
- `yarn_mappings` in gradle.properties (1.21.11+build.N): confirm the newest build at https://fabricmc.net/develop
- `fabric_version` (0.141.7+1.21.11) and `loom_version` (1.14-SNAPSHOT): confirm on the same page.
