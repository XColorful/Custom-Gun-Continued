# 自定义枪械永续 | Custom Gun Continued
<p align="center">
  <img src="./logo/title.png" alt="Custom Gun Continued title">
  <br>
  <a href="https://www.curseforge.com/minecraft/mc-mods/custom-gun-continued/files">
    <img src="https://img.shields.io/badge/License-GPL--3.0--only%20AND%20CC--BY--SA--4.0-green" alt="License: GPL-3.0-only AND CC-BY-SA-4.0">
    <img src="https://img.shields.io/modrinth/v/Ji6WRwM3?label=Latest&color=blue" alt="Latest Version">
    <br>
    <img src="https://cf.way2muchnoise.eu/versions/1653554.svg" alt="CurseForge Versions">
  </a>
</p>

[中文](#自定义枪械永续) | [English](#custom-gun-continued)

# 自定义枪械永续

😎[wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki) | 📄[docs](https://github.com/XColorful/Custom-Gun-Continued/tree/HEAD/docs)

本模组是基于采用 [GPL-3.0-only](https://www.gnu.org/licenses/gpl-3.0.txt) 许可证的 [TaCZ](https://github.com/MCModderAnchor/TACZ) 1.1.8 的衍生作品；由于 [CC-BY-NC-ND-4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/)，本模组**不包含原资产**。

---

`该模组需要安装在服务端和客户端`

## 主要特色
<p align="left">
 <img src="./pic/attachment_gun.png" alt="配件枪">
</p>

本模组在 TaCZ 的基础上进行了深度的重构：

### 跨版本支持

本模组从零开始重构，整体架构引入平台抽象层，从而：
- 降低了模组移植到 Minecraft 新版本的复杂度
- 模组更新会同步支持多版本

| |Minecraft 版本|模组加载器|支持情况|
|---|---|---|---|
|1.20.x|`1.20.1`/`1.20.2`/`1.20.4`|`Forge`|长期持续支持|
|1.20.x|`1.20.2`/`1.20.4`|`NeoForge`|长期持续支持|
|1.21.x|`1.21.1`|`Forge`|长期持续支持|
|1.21.x|`1.21.1`/`1.21.4`/`1.21.6`/`1.21.10`/`1.21.11`|`NeoForge`|长期持续支持|
|26.x|`26.1.1`/`26.1.2`/`26.2`/`26.3`/`26.4`/`26.4.1`|`NeoForge`|长期持续支持|

### 重写的资源体系

由于 TaCZ 1.1.4 起的枪包基于 Minecraft 原版资源体系，因此可以充分利用原版资源管理机制：
- 数据包和资源包遵循原版规范路径安装，移除了合并安装在指定目录的限制
- 枪包作为 Minecraft Mod 的扩展内容，其分发和使用受 Mojang 相关规则约束，因此**所有枪包都必须免费分发**
- 原版资源包上架平台（如 CurseForge / Modrinth）后即可支持启动器**自动下载与管理**
- 支持以`.jar`格式便捷分发，也支持资源包在客户端独立安装、数据包按存档单独安装

本模组针对枪包进行了优化：
- 统一使用流式解析代替基于树状的反序列化，**大幅提升读取性能**
- 对枪包进行了几乎全字段重命名，使其名称更对应实际用途
- 兼容旧字段名称读取

推荐使用 [CGC-MPBK](https://github.com/XColorful/CGC-MPBK) 构建枪包：
- 对于非生存模式枪包，构建产物跨平台跨版本可用
- 对于含生存模式内容的枪包，仍可维护各大版本分支

### 扩展内容支持

|整合包|说明|免费获取|
|---|---|---|
|常青土豆枪|一键安装可游玩环境|[CurseForge](https://www.curseforge.com/minecraft/modpacks/potato-gun-evergreen)|

得益于针对跨版本架构重新设计的[模组兼容框架](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-compat-framework)，使得更容易提供官方兼容支持
- 虽然这通常需要额外安装模组，但这对模组开发和后续维护能起到极大帮助

|模组|说明|免费获取|
|---|---|---|
|自定义枪械永续创造栏图标包|默认的创造栏图标|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-tab-pack)/[Modrinth](https://modrinth.com/datapack/cgc-tab-pack)/[GitHub](https://github.com/XColorful/CGC-Tab-Pack)|
|自定义枪械永续配置扩展|添加 [Cloth Config API](https://github.com/shedaniel/cloth-config) 配置界面|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-config-addon)/[Modrinth](https://modrinth.com/mod/cgc-config-addon)/[GitHub](https://github.com/XColorful/CGC-Config-Addon)|
|自定义枪械永续兼容：包加载|向后兼容非标准的`数据包`/`资源包`安装目录`./tacz/`|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-compat-packloader)/[Modrinth](https://modrinth.com/mod/cgc-compat-packloader)/[GitHub](https://github.com/XColorful/CGC-Compat-PackLoader)|
|自定义枪械永续兼容：光影|添加 [Iris Shaders](https://github.com/IrisShaders/Iris) 兼容支持|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-compat-shader)/[Modrinth](https://modrinth.com/mod/cgc-compat-shader)/[GitHub](https://github.com/XColorful/CGC-Compat-Shader)|
|（内置）|添加 [Entity Model Features](https://github.com/Traben-0/Entity_Model_Features) 兼容支持|已包含|
|（内置）|添加 [Shoulder Surfing Reloaded](https://github.com/Exopandora/shouldersurfing) 兼容支持|已包含|
|自定义枪械永续兼容：救援|额外添加 [PlayerRevive](https://github.com/CreativeMD/PlayerRevive) 兼容支持|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-compat-revive)/[Modrinth](https://modrinth.com/mod/cgc-compat-revive)/[GitHub](https://github.com/XColorful/CGC-Compat-Revive)|
|（内置）|添加 [ItemPhysic](https://github.com/CreativeMD/ItemPhysic) 兼容支持|已包含|
|自定义枪械永续兼容：第一人称模型|添加 [First-person Model](https://github.com/tr7zw/FirstPersonModel) 兼容支持|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-compat-fpmodel)/[Modrinth](https://modrinth.com/mod/cgc-compat-fpmodel)/[GitHub](https://github.com/XColorful/CGC-Compat-FpModel)|
|自定义枪械永续兼容：夕拾|添加旧物品 ID 兼容支持|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-compat-legacyitem)/[Modrinth](https://modrinth.com/mod/cgc-compat-legacyitem)/[GitHub](https://github.com/XColorful/CGC-Compat-LegacyItem)|

### 坚持免费开源

本模组承诺：
- 实时免费开源，永不闭源付费
- 坚决抵制模组付费，包括但不限于持续向玩家收取下载费用，还玩家应有的免费下载

## 内容披露

### 衍生内容

- [TaCZ](https://github.com/MCModderAnchor/TACZ)：本模组是基于采用 [GPL-3.0-only](https://www.gnu.org/licenses/gpl-3.0.txt) 许可证的 [TaCZ](https://github.com/MCModderAnchor/TACZ) 1.1.8 的衍生作品；由于 [CC-BY-NC-ND-4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/)，本模组不包含原资产
- [自定义大逃杀](https://github.com/XColorful/BattleRoyale)：本模组大量复用了采用 [GPL-3.0-or-later](https://www.gnu.org/licenses/gpl-3.0.txt) 许可证的[自定义大逃杀](https://github.com/XColorful/BattleRoyale)代码

### 第三方依赖

- [LuaJ](https://github.com/luaj/luaj)：本模组包含采用 [MIT](https://opensource.org/license/mit) 许可证的 [LuaJ](https://github.com/luaj/luaj)
- [Apache Commons Math 3.6.1](https://commons.apache.org/proper/commons-math/javadocs/api-3.6.1/)：本模组包含采用 [Apache-2.0](https://www.apache.org/licenses/LICENSE-2.0) 许可证的 [Apache Commons Math 3.6.1](https://commons.apache.org/proper/commons-math/javadocs/api-3.6.1/)

## 许可证

- 代码：[GPL-3.0-only](https://www.gnu.org/licenses/gpl-3.0.txt)
- 资产：[CC-BY-SA-4.0](https://creativecommons.org/licenses/by-sa/4.0/)
- Wiki 文档：[CC-BY-SA-4.0](https://creativecommons.org/licenses/by-sa/4.0/)
- Agent Skill：[MIT](https://opensource.org/license/mit)

### 声明

Wiki 文档：
- 除非另有明确说明，本 Wiki 中由本项目作者创作的文档内容采用 [CC-BY-SA-4.0](https://creativecommons.org/licenses/by-sa/4.0/) 许可证
- 本许可证不适用于第三方内容或衍生自其他项目的内容，包括受 [TaCZ](https://github.com/MCModderAnchor/TACZ) 或其他上游项目许可证约束的内容。此类内容仍受其各自许可证及使用条件的约束
- 除非另有明确说明，代码、图片及其他材料也不属于本许可证的适用范围

Agent Skill：
- Agent Skill 与本模组代码的许可证相互独立
- 除非另有明确说明，Agent Skill 中由本项目作者创作的代码、提示词、配置及相关内容均采用 [MIT](https://opensource.org/license/mit) 许可证

# Custom Gun Continued

😎[wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki) | 📄[docs](https://github.com/XColorful/Custom-Gun-Continued/tree/HEAD/docs)

This mod is a derivative work based on [TaCZ](https://github.com/MCModderAnchor/TACZ) 1.1.8, licensed under [GPL-3.0-only](https://www.gnu.org/licenses/gpl-3.0.txt). Due to the original art assets being licensed under [CC-BY-NC-ND-4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/), this mod **does not include any original assets**.

---

`This mod needs to be installed on both the server and the client.`

## Main Features
<p align="left">
 <img src="./pic/attachment_gun.png" alt="Attachment gun">
</p>

This mod performs a deep refactor on top of TaCZ:

### Cross-Version Support

This mod is rebuilt from scratch, introducing a platform abstraction layer into the overall architecture, thereby:
- Reducing the complexity of porting the mod to new Minecraft versions
- Allowing mod updates to support multiple Minecraft versions simultaneously

| |Minecraft Version|Mod Loader|Support Status|
|---|---|---|---|
|1.20.x|`1.20.1`/`1.20.2`/`1.20.4`|`Forge`|Long-term continued support|
|1.20.x|`1.20.2`/`1.20.4`|`NeoForge`|Long-term continued support|
|1.21.x|`1.21.1`|`Forge`|Long-term continued support|
|1.21.x|`1.21.1`/`1.21.4`/`1.21.6`/`1.21.10`/`1.21.11`|`NeoForge`|Long-term continued support|
|26.x|`26.1.1`/`26.1.2`/`26.2`/`26.3`/`26.4`/`26.4.1`|`NeoForge`|Long-term continued support|

### Rewritten Resource System

Since gunpacks in TaCZ 1.1.4 and later are based on the vanilla Minecraft resource system, they can make full use of Minecraft's native resource management mechanisms:
- Data packs and resource packs follow the standard vanilla directory structure, removing the requirement to bundle them together in a designated directory
- As extensions to a Minecraft Mod, gunpacks are subject to Mojang's rules regarding their distribution and use; therefore, **all gunpacks must be distributed for free**
- Once vanilla resource packs are published on platforms (such as CurseForge / Modrinth), launchers can support **automatic downloading and management**
- Supports convenient distribution via `.jar` format, as well as standalone client-side installation of resource packs and per-world installation of data packs

This mod features targeted optimizations for gunpacks:
- Consistently using streaming parsing instead of tree-based deserialization, **significantly improving parsing performance**
- Renaming almost all fields in gunpacks to better reflect their actual purposes
- Maintaining compatibility with legacy field names when reading

Recommended: use [CGC-MPBK](https://github.com/XColorful/CGC-MPBK) to build gunpacks:
- For gunpacks without survival-mode content, build outputs are cross-loader & cross-version usable
- For gunpacks containing survival-mode content, branches for each major version can still be maintained

### Extension Content Support

|Modpack|Description|Free to Obtain|
|---|---|---|
|Potato Gun Evergreen|One-click installation of a playable environment|[CurseForge](https://www.curseforge.com/minecraft/modpacks/potato-gun-evergreen)|

Thanks to the [Mod Compat Framework](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-compat-framework), redesigned for the cross-version architecture, it is now easier to provide official compatibility support.
- Although this usually requires installing additional mods, it greatly helps with mod development and subsequent maintenance.

|Mod|Description|Free to Obtain|
|---|---|---|
|CGC Tab Pack|Default creative tab icons|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-tab-pack)/[Modrinth](https://modrinth.com/datapack/cgc-tab-pack)/[GitHub](https://github.com/XColorful/CGC-Tab-Pack)|
|CGC Config Addon|Adds a [Cloth Config API](https://github.com/shedaniel/cloth-config) configuration screen|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-config-addon)/[Modrinth](https://modrinth.com/mod/cgc-config-addon)/[GitHub](https://github.com/XColorful/CGC-Config-Addon)|
|CGC Compat: PackLoader|Backward-compatible support for the non-standard `./tacz/` installation directory for `data packs`/`resource packs`|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-compat-packloader)/[Modrinth](https://modrinth.com/mod/cgc-compat-packloader)/[GitHub](https://github.com/XColorful/CGC-Compat-PackLoader)|
|CGC Compat: Shader|Adds [Iris Shaders](https://github.com/IrisShaders/Iris) compatibility support|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-compat-shader)/[Modrinth](https://modrinth.com/mod/cgc-compat-shader)/[GitHub](https://github.com/XColorful/CGC-Compat-Shader)|
|(Built-in)|Adds [Entity Model Features](https://github.com/Traben-0/Entity_Model_Features) compatibility support|Included|
|(Built-in)|Adds [Shoulder Surfing Reloaded](https://github.com/Exopandora/shouldersurfing) compatibility support|Included|
|CGC Compat: Revive|Additionally adds [PlayerRevive](https://github.com/CreativeMD/PlayerRevive) compatibility support|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-compat-revive)/[Modrinth](https://modrinth.com/mod/cgc-compat-revive)/[GitHub](https://github.com/XColorful/CGC-Compat-Revive)|
|(Built-in)|Adds [ItemPhysic](https://github.com/CreativeMD/ItemPhysic) compatibility support|Included|
|CGC Compat: FpModel|Adds [First-person Model](https://github.com/tr7zw/FirstPersonModel) compatibility support|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-compat-fpmodel)/[Modrinth](https://modrinth.com/mod/cgc-compat-fpmodel)/[GitHub](https://github.com/XColorful/CGC-Compat-FpModel)|
|CGC Compat: LegacyItem|Adds legacy item ID compatibility support|[CurseForge](https://www.curseforge.com/minecraft/mc-mods/cgc-compat-legacyitem)/[Modrinth](https://modrinth.com/mod/cgc-compat-legacyitem)/[GitHub](https://github.com/XColorful/CGC-Compat-LegacyItem)|

### Upholding Free and Open Source

This mod promises:
- Always free and open source, never closed-source or paid
- Firmly opposes paid mods, including but not limited to repeatedly charging players download fees, and gives players back the free downloads they are entitled to

## Content disclosures

### Derivative content

- [TaCZ](https://github.com/MCModderAnchor/TACZ): This mod is a derivative work based on [TaCZ](https://github.com/MCModderAnchor/TACZ) 1.1.8, licensed under [GPL-3.0-only](https://www.gnu.org/licenses/gpl-3.0.txt). Due to the original art assets being licensed under [CC-BY-NC-ND-4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/), this mod does not include any original assets
- [Custom BattleRoyale](https://github.com/XColorful/BattleRoyale): This mod reuses substantial amounts of code from [Custom BattleRoyale](https://github.com/XColorful/BattleRoyale), licensed under [GPL-3.0-or-later](https://www.gnu.org/licenses/gpl-3.0.txt)

### Third-party dependencies

- [LuaJ](https://github.com/luaj/luaj): This mod includes [LuaJ](https://github.com/luaj/luaj), licensed under [MIT](https://opensource.org/license/mit)
- [Apache Commons Math 3.6.1](https://commons.apache.org/proper/commons-math/javadocs/api-3.6.1/): This mod includes [Apache Commons Math 3.6.1](https://commons.apache.org/proper/commons-math/javadocs/api-3.6.1/), licensed under [Apache-2.0](https://www.apache.org/licenses/LICENSE-2.0)

## License

- Code: [GPL-3.0-only](https://www.gnu.org/licenses/gpl-3.0.txt)
- Assets: [CC-BY-SA-4.0](https://creativecommons.org/licenses/by-sa/4.0/)
- Wiki documents: [CC-BY-SA-4.0](https://creativecommons.org/licenses/by-sa/4.0/)
- Agent Skill: [MIT](https://opensource.org/license/mit)

### Notice

Wiki documents:
- Unless otherwise stated, documentation content in this Wiki created by the project authors is licensed under the [CC-BY-SA-4.0](https://creativecommons.org/licenses/by-sa/4.0/) License.
- This license does not apply to third-party content or content derived from other projects, including content subject to the licenses of [TaCZ](https://github.com/MCModderAnchor/TACZ) or other upstream projects. Such content remains subject to its respective license and usage terms.
- Code, images, and other materials are also excluded from the scope of this license unless explicitly stated otherwise.

Agent Skill:
- The Agent Skill is licensed independently from the code of this mod.
- Unless otherwise stated, code, prompts, configuration, and related content in the Agent Skill created by the project authors are licensed under the [MIT](https://opensource.org/license/mit) License.
