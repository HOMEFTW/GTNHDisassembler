# GTNH Disassembler

从 [GTNH-NO-NERF](https://github.com/ElytraServers/gtnh-no-nerf) 提取并适配的独立模组，为 GTNH `2.9.2` 提供从 LV 到 UIV 的 12 级拆解机。符合条件的合成和装配机配方可用于生成拆解配方。

[下载 v0.1.0-dev（预发布）](https://github.com/HOMEFTW/GTNHDisassembler/releases/tag/v0.1.0-dev) · [反馈问题](https://github.com/HOMEFTW/GTNHDisassembler/issues)

## 安装

将 `gtnhdisassembler-0.1.0-dev.jar` 放入 GTNH **2.9.2** 实例的 `mods` 目录。`-dev-dev.jar` 和 `-sources.jar` 用于开发。

此模组不能与 GTNH-NO-NERF（mod ID：`gtnn`）同时加载，也不兼容旧 GTNN 拆解机存档。

## 配置

- `enableDisassembler`：启用或禁用全部拆解机。
- `mteIdBase`：设置连续 12 个 GregTech MTE ID 的起始值；默认使用 `31900–31911`。

## 构建与验证

将 `JAVA_HOME` 指向 JDK 21，然后运行 `.\gradlew.bat build`。本版对照 GT `5.09.54.277` 验证了配方 Mixin 的目标，完整构建和 36 项自动化测试通过。实际进游戏后的 Mixin 加载、配方生成与机器运行尚未实测。

## 许可证与归属

本项目采用 [MIT License](LICENSE)。原始实现版权归 Taskeren 所有，上游由 ElytraServers 发布与维护。
