# Forgified Fabric Loader

[English](README.md) | 中文

> [!WARNING]
> 本 Fork 新增和修改的代码几乎全部由 OpenAI Codex 编写。维护者只提供思路、设计需求并以工程化方式使用 AI，无法完整审查所有代码。介意者请勿使用。

本库为 **Minecraft 1.21.1 的 NeoForge** 提供 Fabric Loader 接口，包括模组元数据、名称映射和运行环境信息。加载 Fabric 模组并调用其入口点需要 [Connector](https://github.com/BlueFunny19/Connector/tree/neoforge/1.21.1)。

## 安装

玩家无需把本库或原版 Fabric Loader 放进 `mods`。Connector 已内置本库。[Forgified Fabric API](https://github.com/BlueFunny19/ForgifiedFabricAPI/tree/neoforge/1.21.1) 也带有供独立使用的 Loader。

## 构建与使用

使用 JDK 21 并完整克隆 Git 仓库，浅克隆或源码 ZIP 可能缺少 Spotless 检查所需的历史提交。Windows 下将 `./gradlew` 换成 `gradlew.bat`。

```sh
./gradlew clean build publishToMavenLocal
```

构建会生成 Minecraft 1.21.1 的名称映射。编译时从本地 Maven 仓库引用 `org.sinytra:forgified-fabric-loader:2.5.70-bf.1+0.19.5+1.21.1`，从 Maven Central 和 `https://maven.neoforged.net/releases` 解析依赖。`full` 版本已内置重定位后的运行库，请勿同时分发两个版本。

开发 Connector 时，把本分支检出到与 `connector` 平级的 `forgified-fabric-loader` 目录，组合构建会直接使用本库。

## 归属与许可

基于 [Sinytra/ForgifiedFabricLoader](https://github.com/Sinytra/ForgifiedFabricLoader) 和 [FabricMC/fabric-loader](https://github.com/FabricMC/fabric-loader)。采用 [Apache 2.0 许可](LICENSE)。
