# vapevisual (Fabric 1.21.4)

Glass-style client menu. Press **Right Shift** in game to open it.

- Categories: World, Player, Vhacks, Settings, Config
- 136 modules, each with settings and 12 "Looks" presets (left click a tile = toggle, right click = settings)
- Settings are saved to `config/vapevisual.json`
- Rendering in game today: CoordsHUD, Clock, FPSGraph, PingBar, Speedometer, Compass, ModList, Keystrokes.
  The other modules keep their settings, but do not draw anything in the world yet.

## Getting the .jar from GitHub (no local setup)

1. Create a new GitHub repository (empty).
2. Upload everything from this folder (drag & drop the files, keep the `.github` folder).
3. Open the **Actions** tab, wait for **Build vapevisual** to finish (about 3-5 minutes).
4. Open the finished run, download **vapevisual-jar** under *Artifacts*, unzip it and put the `.jar` into `.minecraft/mods`.

To get the jar as a Release instead, create a tag like `v1.0.0` (the workflow attaches the jar to the release).

## Requirements to play

Minecraft 1.21.4, Fabric Loader 0.16.10 or newer, Fabric API 0.119.4+1.21.4 (or any 1.21.4 build), Java 21.

## Building locally

Install JDK 21 and Gradle 8.12+, then run `gradle build`. The jar appears in `build/libs/`.
