[English](#English)

# 模组系统设计
> wiki 版本：`26.12.43.1`.1

Custom Gun Continued 系列的模组系统设计岗，可用于获取主要的系统设计相关联的文档，辅助重构或为实施新设计提供建议
> 对应 SKILL `mod-system-design`

## 职责

负责以下系统的架构设计与批量重构：

### 客户端动画系统
以状态机与控制器驱动模型动画的渲染前表现层。
文档：
- `docs/architecture/client/render/`

代码：
- `core/src/main/java/dev/xcolorful/customgun/client/animation/`
- `core/src/main/java/dev/xcolorful/customgun/client/model/`

### 客户端按键映射
统一管理客户端按键注册与分类，并负责输入分发。
文档：
- `docs/architecture/client/input/`

代码：
- `core/src/main/java/dev/xcolorful/customgun/client/input/`

### 事件系统
提供自定义事件派发/注册与平台事件的跨版本统一封装。
文档：
- `docs/architecture/core/event/`
- `docs/architecture/core/api/api-index.md`（事件）

代码：
- `core/src/main/java/dev/xcolorful/customgun/core/api/event/`
- `core/src/main/java/dev/xcolorful/customgun/core/event/`
- `core/src/main/java/dev/xcolorful/customgun/client/api/event/`
- `core/src/main/java/dev/xcolorful/customgun/client/event/`

平台事件模板与接口版本区间标注：
- `forge-compat/src/main/java/dev/xcolorful/customgun/forge/event/`
- `forge-compat/src/main/java/dev/xcolorful/customgun/forgeclient/event/`
- 高版本分支的`neoforge-compat`对应目录同样纳入此范围，接口使用`@ApiStatus.AvailableSince`标注版本区间

### 枪械管理器
以主/子管理器模式组织枪械相关操作与状态。
文档：
- `docs/architecture/core/gun/`

代码：
- `core/src/main/java/dev/xcolorful/customgun/core/gun/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/gun/`

### Lua 脚本系统
以 Lua 脚本扩展客户端动画状态机与服务端枪械行为，客户端状态机文档见「客户端动画系统」。
文档：
- `docs/architecture/core/gun/script/`
- `docs/wiki/resource/assets/cgc_scripts/Resourcepack script.md`
- `docs/wiki/resource/data/cgc_scripts/Datapack script.md`

代码：
- `core/src/main/java/dev/xcolorful/customgun/client/animation/statemachine/`
- `core/src/main/java/dev/xcolorful/customgun/core/gun/script/`
- `core/src/main/java/dev/xcolorful/customgun/core/resource/data/script/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/script/`

### Mixin/AT设计
统一跨版本与平台的 Mixin 注入及 AT 访问入口。
文档：
- `docs/wiki/developer/Mod development instructions.md`（平台抽象层与跨版本统一）

代码：
- `core/src/main/java/dev/xcolorful/customgun/core/mixin/`
- `core/src/main/java/dev/xcolorful/customgun/client/mixin/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/minecraft/access/`
- `core/src/main/java/dev/xcolorful/customgun/client/api/minecraft/access/`

配置：
- `core/src/main/resources/customgun.mixins.json`
- `core/src/main/resources/customgunclient.mixins.json`
- `forge-compat/src/main/resources/META-INF/accesstransformer.cfg`

### 枪射物管理器
以主/子管理器模式组织枪射物的物理/作用/效果/进程。
文档：
- `docs/architecture/core/projectile/`

代码：
- `core/src/main/java/dev/xcolorful/customgun/core/projectile/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/projectile/`

### 渲染框架
管理渲染入口与模型动画，以及管线和静态烘焙等客户端渲染体系。
文档：
- `docs/architecture/client/render/`

代码：
- `core/src/main/java/dev/xcolorful/customgun/client/renderer/`
- `core/src/main/java/dev/xcolorful/customgun/client/model/`
- `core/src/main/java/dev/xcolorful/customgun/client/animation/`

### 资源框架
统一管理数据包与资源包的 POJO 及实例，以及客户端同步缓存。
文档：
- `docs/architecture/core/Home.md`「资源」
- `docs/architecture/client/Home.md`「资源」
- `docs/wiki/resource/Resource introduction.md`

代码：
- `core/src/main/java/dev/xcolorful/customgun/core/resource/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/resource/`
- `core/src/main/java/dev/xcolorful/customgun/client/resource/`

同步缓存设计：
- `core/src/main/java/dev/xcolorful/customgun/core/resource/network/`
- `core/src/main/java/dev/xcolorful/customgun/client/resource/network/`

### 射手框架
服务端与客户端对称的射手切面及修饰框架。
文档：
- `docs/architecture/core/entity/shooter/`

代码：
- `core/src/main/java/dev/xcolorful/customgun/core/entity/shooter/`
- `core/src/main/java/dev/xcolorful/customgun/client/entity/shooter/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/entity/`

## 工作方式

- 设计前先读对应系统已有文档与代码，优先扩展既有管理器/子管理器及其接口与平台封装
- 如没有对应系统，则找同类文件参考，按已有模式补充
- 如需新设计，先研究已有设计是否可复用（参考[可复用的同构设计](https://github.com/XColorful/Custom-Gun-Continued/wiki/Reusable-isomorphic-design)）
- 架构调整遵循项目跨版本统一原则，版本差异按[版本区间注释使用规范](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)标注
- 设计变更同步更新对应架构/API文档与必要的 Wiki 内容

## 补充文档

- `docs/architecture/Home.md`：架构文档导航

# English
> wiki version: `26.12.43.1`.1

The mod system design role of the Custom Gun Continued series; provides documentation related to the main system designs, assisting refactoring or advising on new designs
> Corresponding skill: `mod-system-design`

## Responsibilities

Responsible for the architecture design and batch refactoring of the following systems:

### Client animation system
The pre-render presentation layer where state machines and controllers drive model animations.
Docs:
- `docs/architecture/client/render/`

Code:
- `core/src/main/java/dev/xcolorful/customgun/client/animation/`
- `core/src/main/java/dev/xcolorful/customgun/client/model/`

### Client key mapping
Manages client key registration and categorization, and handles input dispatch.
Docs:
- `docs/architecture/client/input/`

Code:
- `core/src/main/java/dev/xcolorful/customgun/client/input/`

### Event system
Provides cross-version unification wrappers for custom event dispatching/registration and platform events.
Docs:
- `docs/architecture/core/event/`
- `docs/architecture/core/api/api-index.md` (Events)

Code:
- `core/src/main/java/dev/xcolorful/customgun/core/api/event/`
- `core/src/main/java/dev/xcolorful/customgun/core/event/`
- `core/src/main/java/dev/xcolorful/customgun/client/api/event/`
- `core/src/main/java/dev/xcolorful/customgun/client/event/`

Platform event templates and interface version range annotations:
- `forge-compat/src/main/java/dev/xcolorful/customgun/forge/event/`
- `forge-compat/src/main/java/dev/xcolorful/customgun/forgeclient/event/`
- The corresponding directory in `neoforge-compat` on higher-version branches is also included; interfaces use `@ApiStatus.AvailableSince` to annotate version ranges

### Gun manager
Organizes gun-related operations and states with the main/sub-manager pattern.
Docs:
- `docs/architecture/core/gun/`

Code:
- `core/src/main/java/dev/xcolorful/customgun/core/gun/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/gun/`

### Lua script system
Extends the client animation state machine and server-side gun behavior with Lua scripts; see "Client animation system" for client state machine docs.
Docs:
- `docs/architecture/core/gun/script/`
- `docs/wiki/resource/assets/cgc_scripts/Resourcepack script.md`
- `docs/wiki/resource/data/cgc_scripts/Datapack script.md`

Code:
- `core/src/main/java/dev/xcolorful/customgun/client/animation/statemachine/`
- `core/src/main/java/dev/xcolorful/customgun/core/gun/script/`
- `core/src/main/java/dev/xcolorful/customgun/core/resource/data/script/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/script/`

### Mixin/AT design
Unifies Mixin injection and AT access entry points across versions and platforms.
Docs:
- `docs/wiki/developer/Mod development instructions.md` (Platform abstraction layer and cross-version unification)

Code:
- `core/src/main/java/dev/xcolorful/customgun/core/mixin/`
- `core/src/main/java/dev/xcolorful/customgun/client/mixin/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/minecraft/access/`
- `core/src/main/java/dev/xcolorful/customgun/client/api/minecraft/access/`

Config:
- `core/src/main/resources/customgun.mixins.json`
- `core/src/main/resources/customgunclient.mixins.json`
- `forge-compat/src/main/resources/META-INF/accesstransformer.cfg`

### Projectile manager
Organizes gun projectile physics, impact, effects, and processing with the main/sub-manager pattern.
Docs:
- `docs/architecture/core/projectile/`

Code:
- `core/src/main/java/dev/xcolorful/customgun/core/projectile/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/projectile/`

### Render framework
Manages the client rendering system, including render entry points, models and animations, pipelines, and static baking.
Docs:
- `docs/architecture/client/render/`

Code:
- `core/src/main/java/dev/xcolorful/customgun/client/renderer/`
- `core/src/main/java/dev/xcolorful/customgun/client/model/`
- `core/src/main/java/dev/xcolorful/customgun/client/animation/`

### Resource framework
Manages datapack and resourcepack POJOs and instances, as well as the client sync cache.
Docs:
- `docs/architecture/core/Home.md` "Resource"
- `docs/architecture/client/Home.md` "Resource"
- `docs/wiki/resource/Resource introduction.md`

Code:
- `core/src/main/java/dev/xcolorful/customgun/core/resource/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/resource/`
- `core/src/main/java/dev/xcolorful/customgun/client/resource/`

Sync cache design:
- `core/src/main/java/dev/xcolorful/customgun/core/resource/network/`
- `core/src/main/java/dev/xcolorful/customgun/client/resource/network/`

### Shooter framework
Symmetric server/client shooter aspects and modifier framework.
Docs:
- `docs/architecture/core/entity/shooter/`

Code:
- `core/src/main/java/dev/xcolorful/customgun/core/entity/shooter/`
- `core/src/main/java/dev/xcolorful/customgun/client/entity/shooter/`
- `core/src/main/java/dev/xcolorful/customgun/core/api/entity/`

## Workflow

- Read existing docs and code for the system before designing; prefer extending existing managers/sub-managers with their interfaces and platform wrappers
- If no matching system exists, refer to similar files and extend following existing patterns
- For new designs, first check whether an existing design can be reused (see [Reusable isomorphic design](https://github.com/XColorful/Custom-Gun-Continued/wiki/Reusable-isomorphic-design#English))
- Architecture changes follow the project's cross-version unification principles; annotate version differences according to the [Version range comment guide](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English)
- Sync design changes to the corresponding architecture/API docs and update the Wiki as needed

## Supplementary docs

- `docs/architecture/Home.md`: Architecture documentation index
