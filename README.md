# Forgified Fabric Loader

English | [中文](README.zh.md)

> [!WARNING]
> OpenAI Codex wrote almost all code added or changed in this fork. The maintainer provides ideas, designs requirements and manages the AI-assisted engineering process, but cannot review all of the code. If you are uncomfortable with this, do not use this fork.

This library implements Fabric Loader APIs on **NeoForge for Minecraft 26.3**. It exposes mod metadata, mappings and environment information. Launchpad can load Fabric mods that explicitly opt in and run their entrypoints. For general Fabric mod compatibility, use [Connector](https://github.com/XiaoNetwork-Astral/Connector/tree/neoforge/26.3).

## Installation

[Launchpad](https://github.com/XiaoNetwork-Astral/Launchpad/tree/neoforge/26.3) and [Forgified Fabric API](https://github.com/XiaoNetwork-Astral/ForgifiedFabricAPI/tree/neoforge/26.3) already include this library. Use matching builds. Do not install a separate loader jar in `mods`.

## Building from source

Use JDK 25 and a full Git clone. Spotless needs the upstream history. On Windows use `gradlew.bat` instead of `./gradlew`.

```sh
./gradlew build publishToMavenLocal -Dmaven.repo.local=../staging
```

Use the same staging directory in consuming builds. The library coordinate is `org.sinytra:forgified-fabric-loader:2.5.91-bf.1+0.20.1+26.3`. Its runtime dependencies are provided by NeoForge 26.3.0.119 or later in the 26.3 series.

## Credits and license

Based on [Sinytra/ForgifiedFabricLoader](https://github.com/Sinytra/ForgifiedFabricLoader) and [FabricMC/fabric-loader](https://github.com/FabricMC/fabric-loader/tree/0.20.1). Maintained by [BlueFunny](https://github.com/BlueFunny19) and [OpenAI Codex](https://openai.com/codex/). Licensed under [Apache 2.0](LICENSE).
