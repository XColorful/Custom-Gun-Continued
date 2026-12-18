> #115 提示词

# 

```
git工作区目前有文档草稿，需要补充
- 这些roles wiki和skill wiki的写法风格预期需要像`Mod development skills.md#项目规范`系列的几个文档相同的方式，即一部分内容是SKILL.md和wiki完全相同，既用于给人看又用于给agent看的skill，同时skill可省略一些详细内容；但是标题排版可能不适用于roles，需要重新确定一个统一的标题排版
- roles目前草稿这些就是主要要讲的篇幅量，不需要贴大量代码，最终各文件整体可能篇幅都跟`ResourceLocation usage convention.md`相当或更精炼简短
- 编写wiki需要了解草稿里提到的相关信息，可以根据已有文档翻代码，可以在/docs/deprecated/prompt下找相关历史对话过程来提炼我草稿要表达的
- SKILL.md可能更直接一点，不像skills系列都带## 目的标题，可以做到很简短，但还是保留详细请链接到wiki（跟skills系列相同写法）

英文暂时不用翻，我看可以了再开始翻英文
```

# 

我先读取现有草稿、相关文档以及历史对话记录，弄清楚当前状态和预期风格。

草稿与参考风格已读，接下来查看项目文档结构、相关技能文档和 `docs/wiki/Home.md`，以定位各岗位需要引用的系统文档。

正在核对历史对话与代码，补全各岗位草稿中点到但未写明的具体做法。

# 

```
`Mod development skills.md#基础技能`那几篇emoji友好型的写法不是这次任务预期的，那个充满emoji风格仅适用于那部分新手教程
```

# 

已写入 6 篇 wiki 与 6 份 SKILL.md，现在核对共享段落是否逐字一致、链接路径是否存在以及篇幅。

已完成 6 个岗位的草稿补充，统一排版为 `## 职责` / `## 工作方式` / `## 相关文档`，其中 wiki 与 SKILL.md 的「职责」「工作方式」正文逐字一致，SKILL.md 省略「相关文档」并保留跳转 wiki 的说明行。所有文档为简洁中文、无 emoji、未翻英文，未提交，也未同步 `.wiki` 仓库。

主要文件：

- [Wiki role.md](app://localhost/epitaxy/docs/wiki/about/roles/Wiki%20role.md) / SKILL.md (.claude/skills/wiki-role/SKILL.md)
- [Cross version maintenance.md](app://localhost/epitaxy/docs/wiki/about/roles/Cross%20version%20maintenance.md) / SKILL.md (.claude/skills/cross-version-maintenance/SKILL.md)
- [Feature design.md](app://localhost/epitaxy/docs/wiki/about/roles/Feature%20design.md) / SKILL.md (.claude/skills/feature-design/SKILL.md)
- [Functional testing role.md](app://localhost/epitaxy/docs/wiki/about/roles/Functional%20testing%20role.md) / SKILL.md (.claude/skills/functional-testing-role/SKILL.md)
- [Mod compatibility.md](app://localhost/epitaxy/docs/wiki/about/roles/Mod%20compatibility.md) / SKILL.md (.claude/skills/mod-compatibility/SKILL.md)
- [Mod system design.md](app://localhost/epitaxy/docs/wiki/about/roles/Mod%20system%20design.md) / SKILL.md (.claude/skills/mod-system-design/SKILL.md)

内容依据草稿并结合了仓库内文档、架构代码与历史 prompt 补全，例如版本区间向后对齐、测试探针与无显卡/无 worktree 情形、兼容框架的反射与外置模组方案、各系统设计入口等。已用脚本验证 wiki 与 skill 的共享段落完全一致，且引用的仓库路径均存在。

# 

```
- 跨版本维护里三个使用规范合并为读#### 跨版本开发规范就行，wiki文档里有的就不要在本次新skill/wiki里重复，单一事实来源
- 相关文档改为补充文档，内容里有的就不用再列进，从而wiki/skill应该会更短
- SKILL.md里把github链接改成本地仓库的`docs/wiki`这样链接，避免上网爬
- 我之前只是草稿，用词和表述可以优化，不一定要逐字原样保留
- 功能测试如果本机没有显卡，那么本机就不测客户端专属功能，得用户手动提供日志和环境
- 模组兼容不是只能确定非编译期方案，我草稿只是只列出了这个分支而已，并且能读前文提到的文档了解的重复内容就不用再重复
- 模组系统设计里我提的几个系统应该都作为标题，不要做成表格；标题下面一句话简述（类似skill开头的简短description），再列举相关文档目录和代码包目录列表项
```

# 

我先核对各系统对应的文档与代码目录路径，再按反馈精简重写。

按反馈重写完成，检查所有本地路径引用、SKILL 中是否残留外链及排版结构。

已按 6 条反馈重写完成：

- **跨版本维护**：三个使用规范合并为指向 `模组开发skills` 的「跨版本开发规范」，不再重复其中内容。
- **补充文档**：所有岗位 wiki 的 `## 相关文档` 改为 `## 补充文档`，只保留正文未提到的文档。
- **SKILL.md 本地化**：全部改为 `docs/wiki/...` 本地仓库路径，不再出现 GitHub 链接。
- **功能测试岗**：明确无显卡时本机不测试客户端专属功能，改由用户手动测试并提供日志和测试环境。
- **模组兼容**：不再限定非编译期方案，补充了反射/外置兼容模组与满足条件时的编译期方案分支，并删除了与兼容框架文档重复的说明。
- **模组系统设计**：10 个系统均改为 `###` 标题，每个标题下用一句话简述，再列文档、代码包及必要配置目录。

篇幅已明显精简（wiki 约 29–80 行，SKILL 约 21–71 行），未提交，英文仍未翻译。

# 

```
- “> 对应 SKILL ”的前一句要跟SKILL.md的description一致，主要要适合SKILL的description，并且不带句号
- 同一个文档下的标题锚点部分，就不用在紧跟的前面再提一次不带锚点的版本了
- 补充文档都能直接从描述中看出跟当前任务的差异的化，比如跨版本维护的补充文档，如果每个文档都这样那就全部统一都SKILL.md和wiki都是完整版本，去掉SKILL里对wiki进一步了解的指向
- 本次文档/skill不需要指向Mod development skills#基础技能那几篇新手教程
- 模组兼容不需要读完整实现，提示可寻找相同兼容级别的兼容来参考；兼容方案需要询问用户意见确定
- 同一个文档不用出现两次，如果同一个文档需要带锚点和不带锚点都出现，那直接一个不带锚点的就行
- 列表项不要用顿号，可以用缩进的列表项或把开头的标签不要做列表项，直接让行开头就是裸的"{文字}："然后跟列表项
```

# 

已按第二轮反馈重写，正在检查摘要与 description 一致性、重复文档、顿号以及基础技能链接残留。

已按本轮反馈完成修改：

- **摘要与 description 一致**：6 篇 wiki 中 `> 对应 SKILL` 前一行的内容与 SKILL.md 的 `description` 完全一致且无句号，同时调整了功能测试岗与模组兼容岗的描述措辞。
- **完整版本**：SKILL.md 现在也包含 `## 补充文档`，并移除了「进一步阅读 wiki」的指向行。
- **去重与单一事实来源**：跨版本维护合并为读取「跨版本开发规范」；移除同文档重复出现与锚点重复；移除所有指向新手教程文档的引用；模组兼容不再要求通读实现，改为参考相同兼容级别实现并需先询问用户确定方案。
- **补充文档**：每项都附有与当前任务差异的简短说明（如渲染跨版本约定、跨版本成本、平台差异复测记录等）。
- **标题与列表**：模组系统设计的 10 个系统均为 `###` 标题，每项先一句话简述，再以 `文档：` / `代码：` / `配置：` 等裸标签加缩进列表项展示；全部文件已去除列表项中的顿号。

校验结果：6 组文档的 description 与摘要一致、SKILL 无外链、无顿号、路径全部存在、章节结构一致。未提交，英文未翻译。

# 

```
- 能直接跑一边看正常不正常的就不用加探针了，不能直接看出来或需要排查时必须加探针
- 优先用用户指定的测试目录，其次才自行跑gradle测试并在测试完后清理测试环境
- 1.20.2/1.20.4只有测出问题才需要记录，一般不需要专门切纯neoforge环境编译
- 系统设计中文标题用中文，枪械管理器，枪射物管理器，射手框架，资源框架，渲染框架
```

# 

我先读取磁盘上的最新版本，再按反馈更新功能测试岗和模组系统设计岗。

已按本轮反馈更新并同步 wiki 与对应 SKILL.md：

- **功能测试岗**
    - 探针测试改为：能直接运行观察是否正常的不用加探针；不能直接看出问题或需要排查的必须加探针。
    - 新增「执行测试」步骤：优先使用用户指定的测试目录，未指定时再自行运行 Gradle 测试，并在测试完成后清理测试环境。
    - `1.20.2`/`1.20.4` 改为只有测出问题时才需记录，一般不需要专门切换纯 NeoForge 环境编译。
- **模组系统设计岗**
    - 标题统一为中文：`枪械管理器`、`枪射物管理器`、`射手框架`、`资源框架`、`渲染框架`。
    - 工作方式中的 `manager/sub-manager` 也改为「管理器/子管理器」。

其余岗位未改动，未提交，英文仍未翻译。

# 

```
系统设计里按英文翻译排序，并且同一个目录的文档就直接给一个目录就行，不用逐个列出
改完后开始翻英文
```

# 

开始最后一轮：按英文名排序并合并同目录文档列表，然后补全 6 篇岗位 wiki 的英文翻译。先确认版本号与 `.wiki` 仓库约定。

中英文已补全，正在校验系统排序、双语版本号、共享内容与路径。

已完成本轮修改：

- **系统设计排序**：按英文翻译名称字母序重排为：
    1. 客户端动画系统（Client animation system）
    2. 客户端按键映射（Client key mapping）
    3. 事件系统（Event system）
    4. 枪械管理器（Gun manager）
    5. Lua 脚本系统（Lua script system）
    6. Mixin/AT设计（Mixin/AT design）
    7. 枪射物管理器（Projectile manager）
    8. 渲染框架（Render framework）
    9. 资源框架（Resource framework）
    10. 射手框架（Shooter framework）
- **同目录文档合并**：如动画与渲染文档合并为 `docs/architecture/client/render/`，按键映射合并为 `docs/architecture/client/input/`，射手框架合并为 `docs/architecture/core/entity/shooter/`；wiki 与 SKILL.md 同步更新。
- **英文翻译**：6 篇岗位 wiki 均已补全 `# English` 部分，中文摘要与 SKILL.md description 保持一致，版本号更新为 `26.12.42`.1。
- 已校验路径、排序、双语结构和共享内容，未提交，`.wiki` 仓库未同步。

# 

```
现在刚创建的文档（没commit过远端）的版本号都从0开始
wiki role里要更新下，如果新增文档，看按已有模式是否需要更新Home.md和sidebar
```

# 

已更新：

- 6 篇岗位 wiki 的中英文版本号全部改回 `26.12.42`.0。
- [Wiki role.md](app://localhost/epitaxy/docs/wiki/about/roles/Wiki%20role.md) 与 SKILL.md (.claude/skills/wiki-role/SKILL.md) 的 Wiki 编写方式已补充：
    - 新建文档（未提交过远端）版本号从 `0` 开始。
    - 新增文档时，按已有模式检查是否需要更新 `Home.md` 和 `_Sidebar.md`。
- 同步补全了英文翻译中的对应表述，并统一了 `Markdown` 大小写。

# 

```
模组岗位都要加到sidebar里并加一层缩进，按模组岗位里出现的顺序排序，主Home.md不需要更新，.wiki仓库也要同步
```

# 

已完成：

- 在 docs/wiki/_Sidebar.md 的中英文「模组岗位 / Mod roles」下新增 6 个岗位页面链接，缩进一层，并按 `Mod roles.md` 中角色出现顺序排列：
    1. 模组系统设计
    2. 功能设计
    3. 跨版本维护
    4. 模组兼容
    5. 功能测试岗
    6. Wiki岗
- `Home.md` 未改动。
- 已将 6 个岗位页面（扁平文件名）及更新后的 `_Sidebar.md` 同步至本地 `Custom-Gun-Continued.wiki` 仓库，并确认与源码仓库内容一致；均未提交。

# 

```
按工作区继续补充，更新版本号，同步.wiki
```

# 

我先检查当前分支和工作区的改动，再决定需要补充的内容。

工作区里有两处待补：`Mod roles.md` 的岗位 wiki 链接，以及 `Mod timeline.md` 新增条目的英文对应项；我会一并补齐并更新版本号，再同步到 `.wiki`。

已按当前工作区继续补充：

- **Mod roles.md**
    - 补齐 `跨版本维护` 下预留的岗位 wiki 链接，并为其他 5 个已有岗位 wiki 的角色加上对应链接：模组系统设计、功能设计、模组兼容、功能测试岗、Wiki岗。
    - 英文部分同步为 `> [Role wiki](...#English)`。
    - 中英文版本号统一更新为 `26.12.42`.3。
- **Mod timeline.md**
    - 为新增的 `2026-12-18` PR #115 条目补上英文翻译（放在英文时间线 2026 段首位）。
    - 中英文版本号更新为 `26.12.42`.6。
- **同步**
    - 已将 `Mod roles.md` 与 `Mod timeline.md` 同步到本地 `Custom-Gun-Continued.wiki` 仓库的 `Mod-roles.md`、`Mod-timeline.md`，并校验与源码仓库内容一致。
    - 未提交；`#115 docs-roles.md` 提示词文件保持你当前的工作区内容未改动。
