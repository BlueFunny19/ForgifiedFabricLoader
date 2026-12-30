# Forgified Fabric Loader

[English](README.md) | 中文

> [!WARNING]
> 本 Fork 新增和修改的代码几乎全部由 OpenAI Codex 编写。维护者只提供思路、设计需求并以工程化方式使用 AI，无法完整审查所有代码。介意者请勿使用。

本库为 **Minecraft 26.3 的 NeoForge** 提供 Fabric Loader 接口，包括模组元数据、名称映射和运行环境信息。Launchpad 可以直接加载明确声明支持它的 Fabric 模组并调用入口点。其他 Fabric 模组的兼容转换请使用 [Connector](https://github.com/XiaoNetwork-Astral/Connector/tree/neoforge/26.3)。

## 安装

[Launchpad](https://github.com/XiaoNetwork-Astral/Launchpad/tree/neoforge/26.3) 和 [Forgified Fabric API](https://github.com/XiaoNetwork-Astral/ForgifiedFabricAPI/tree/neoforge/26.3) 已内置本库。请使用配套版本，无需在 `mods` 中另装加载器。

## 从源码构建

使用 JDK 25 并完整克隆 Git 仓库，Spotless 检查需要上游历史。Windows 下将 `./gradlew` 换成 `gradlew.bat`。

```sh
./gradlew build publishToMavenLocal -Dmaven.repo.local=../staging
```

在开发项目中使用同一暂存目录，引用 `org.sinytra:forgified-fabric-loader:2.5.91-bf.1+0.20.1+26.3`。运行时依赖由 NeoForge 26.3 系列提供，最低为 26.3.0.119。

## 归属与许可

基于 [Sinytra/ForgifiedFabricLoader](https://github.com/Sinytra/ForgifiedFabricLoader) 和 [FabricMC/fabric-loader](https://github.com/FabricMC/fabric-loader/tree/0.20.1)。由 [BlueFunny](https://github.com/BlueFunny19) 和 [OpenAI Codex](https://openai.com/codex/) 维护，采用 [Apache 2.0 许可](LICENSE)。
