# Forgified Fabric Loader

English | [中文](README.zh.md)

> [!WARNING]
> OpenAI Codex wrote almost all code added or changed in this fork. The maintainer provides ideas, designs requirements and manages the AI-assisted engineering process, but cannot review all of the code. If you are uncomfortable with this, do not use this fork.

This library exposes Fabric Loader APIs on NeoForge for **Minecraft 1.21.1**. It provides mod metadata, mapping resolution and environment information. Loading Fabric mods and invoking their entrypoints requires [Connector](https://github.com/BlueFunny19/Connector/tree/neoforge/1.21.1).

## Installation

Players should not put this jar or the original Fabric Loader in `mods`. Connector includes this library. [Forgified Fabric API](https://github.com/BlueFunny19/ForgifiedFabricAPI/tree/neoforge/1.21.1) also carries a loader for standalone use.

## Build and use

Use JDK 21 and a full Git clone. Spotless compares against a historical commit that a shallow clone or source ZIP may lack. On Windows, replace `./gradlew` with `gradlew.bat`.

```sh
./gradlew clean build publishToMavenLocal
```

The build generates mappings for Minecraft 1.21.1. Compile against `org.sinytra:forgified-fabric-loader:2.5.70-bf.1+0.19.5+1.21.1` from your local Maven repository and resolve dependencies from Maven Central and `https://maven.neoforged.net/releases`. The `full` classifier bundles the relocated runtime libraries. Do not ship both variants.

To work on Connector, check out this branch as `forgified-fabric-loader` next to `connector`. Its composite build uses the library directly.

## Credits and license

Based on [Sinytra/ForgifiedFabricLoader](https://github.com/Sinytra/ForgifiedFabricLoader) and [FabricMC/fabric-loader](https://github.com/FabricMC/fabric-loader). [Apache License 2.0](LICENSE).
