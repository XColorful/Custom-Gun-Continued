[English](#English)

# 跨版本维护规范
> wiki 版本：`26.12.43.1`.1

跨版本同步的流程与维护方式

在 Minecraft 跨版本模组中将改动同步至高版本时必须遵守的流程规范
> 对应 SKILL `cross-version-maintenance-convention`

## 目的

- 降低跨版本开发时的移植成本
- 明确跨版本同步的流程与测试方式

## 背景

- Minecraft 的更新频率远高于模组生态的迁移速度，并非所有模组都能持续跟进
- 增加 Minecraft 新版本支持后，旧版本的模组生态仍将长期存在
- 逐版本暴力移植虽能以最低成本、最快速度移植到 Minecraft 最新版本，但不利于将后续更新内容同步至多个版本

### 设计说明

从 1.20.1 起可分为若干大版本区间：
- `[1.20.1, 1.21.1)`
- `[1.21.1, 26.1)`
- `[26.1, 27.1)`

主分支为`core1.20.1`（Forge），并合并至各版本分支
- 在首个支持 NeoForge 的分支`1.20.2`（Forge、NeoForge）上对称完成 NeoForge 侧适配，再 cherry pick 至所有包含 NeoForge 的高版本分支
- 合并时，若该版本已切换至对应的[版本区间注释](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)，则合并时保留该切换；否则等后续统一 cherry pick
- 逐版本 cherry pick 时，即使高版本在切换[版本区间注释](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)后又切回，相关代码行的 Git 历史信息也已不同

（跨版本开发经验）快速排查版本差异的启发式方法：
- 在每个大版本区间的首个版本检查是否存在版本差异
	- 如`1.21.1`与`1.21.11`写法一致，则视为均可接受，暂不逐版本检查
- 版本差异通常随版本持续累积，仅有极少数版本差异会临时存在于个别版本中
- `1.20.2`/`1.20.4`需单独检查，并单独适配兼容模组的旧版本
> 正式全版本发布时，仍需要逐版本编译测试

### 实现方式
> 仅讨论跨版本模组的不同方案，非跨版本模组不在讨论范围内

目前模组支持多版本的基本原理可归为三类：
1. 逐版本修改
2. 提取版本差异
3. 基于 [Stonecutter](https://stonecutter.kikugie.dev) 维护多份实现
> 包含关系：1 ⊂ 2 ⊂ 3

各跨版本维护方案均包含 1、2，主要区别在于是否引入 [Stonecutter](https://stonecutter.kikugie.dev)，由此形成两种维护策略：
- 版本分支策略：不引入 Stonecutter
- Stonecutter 策略：引入 Stonecutter

#### Stonecutter策略
> 倾向于优化源码复用和统一构建

1. Git 分支数：
	- 可选，通常为单个 Git 分支
	> 引入多个 Git 分支将退化为[版本分支策略](#版本分支策略)
2. 源码阅读方式：
	- **强制引入版本条件分支语法**，它不属于 Java 语法
	- 阅读单版本代码时需跳跃阅读
	- 必须同时包含所有版本的写法
	- 复杂的版本条件分支难以直观阅读
3. 网页轻量阅读：
	- 无语法高亮，且**强制引入版本条件分支语法**，需自行识别
4. 版本差异维护方式：
	- 强制引入版本条件分支语法
	- **集中在同一份代码中维护**
	- ☺️构建时**自动选择对应版本的版本条件分支**
5. 版本差异频繁时：
	- 必须同时包含所有版本的写法
6. 移植成本增量：
	- 合并冲突：**集中在同一份代码中维护**
	- 单次变更：☺️inline 条件替换
	- 多版本分支：版本条件分支
	- 大段变更：版本条件分支
	- 多版本大段变更：版本条件分支，合并各 Git 分支
7. 学习成本增量：
	- Stonecutter 工具的使用
	- Stonecutter 版本条件分支语法
	- 在同一份代码中维护版本差异的方式

相较于[版本分支策略](#版本分支策略)：
- 无需跨 Git 分支维护多版本独立实现
- 无需跨 GIt 分支构建

#### 版本分支策略
> 倾向于优化版本隔离和独立维护

1. Git 分支数：
	- 必须使用多个 Git 分支
2. 源码阅读方式：
	- 可包含[版本区间注释](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)，仍属于标准 Java 语法
	- ☺️**任一 Git 分支均为纯 Java**
	- 逐版本维护时仅可见当前版本的写法，可选使用[版本区间注释](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)跨 Git 分支传递信息
	- 复杂的版本差异可通过 Git 分支隔离，获得单版本快照便于阅读
3. 网页轻量阅读：
	- ☺️支持语法高亮，纯 Java
4. 版本差异维护方式：
	- ☺️**动态切换[实现方式](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#实现方式)**
	- 跨 Git 分支逐版本维护
	- 手动在各 Git 分支间执行[版本区间注释](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)约定与适配
5. 版本差异频繁时：
	- ☺️**动态切换[实现方式](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#实现方式)**
6. 移植成本增量：
	- 合并冲突：逐版本处理 Git 合并冲突 + 逐版本 cherry pick
	- 单次变更：[单次注释](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#单次注释) + 逐版本 cherry pick
	- 多版本分支：[分段区间](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#分段区间) + 逐版本 cherry pick
	- 大段变更：[无冲突分段区间](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#无冲突分段区间)/[版本隔离区间](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#版本隔离区间) + 逐版本 cherry pick
	- 多版本大段变更：各 Git 分支逐版本维护
7. 学习成本增量：
	- Git 的使用
	- [版本区间注释](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)约定
	- 基于 Git 管理合并冲突的方式

相较于 [Stonecutter策略](#Stonecutter策略)：
- Git 属于软件开发的通用技能
- 保留 Java 可读性
- 可灵活切换[版本区间注释](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)，将版本差异隔离至各 Git 分支维护
- 任一 Git 分支均为版本快照，新版本内容可仅保留在新版本分支
> Stonecutter 若额外建立 Git 分支，将削弱工具优势，并引入更复杂的合并方式

## 使用规范

1. 主分支 Git 合并冲突、非主分支 cherry pick 时的 Git 合并冲突：
	- 若该版本已处理过版本差异且该处理仍然适用，则在合并时保留，示例：
		- `1.21.11`已经将函数签名中的`ResourceLocation`改为`Identifier`
		- 因修改包含该行周围代码而产生的 Git 合并冲突，需在本次合并时保留`Identifier`适配
	- 若已与原实现逻辑产生差异，则不保留已适配内容
		- 等后续处理该版本时重新适配并 cherry pick
2. 主分支`core1.20.1`与`1.20.1`在同一文件夹内切换
	- 应用于全版本的修改需写在`core1.20.1`，再合并至`1.20.1`及其他版本
3. 在主分支`core1.20.1`新建分支开发，完成后提交 PR 合并至主分支
4. 将主分支`core1.20.1`合并至全部高版本分支，开始处理来自主分支的 Git 合并冲突
5. 主分支`core1.20.1`合并至高版本分支后，开始对各版本进行编译测试：
	- 此时各版本不一定处于可编译状态
	- 如有 Forge 侧修改，优先处理`1.20.2`
	- `1.21.1forge`先于`1.21.1neoforge`，`1.21.1neoforge`视为`1.21.1forge`的高版本
	- 任一分支的处理流程：
		- 编译通过
		- 如需向后同步，则：
			- 在主分支`core1.20.1`完成构造`Back-port xxx diffs to 1.20.1 #PR数`，`xxx`为分支名或单个差异项名称
			- 将主分支`core1.20.1`合并至全部高版本分支，开始处理来自主分支的 Git 合并冲突
			- 恢复当前版本积压的修改；其中部分构造应已被主分支包含
		- 将 core、Forge 侧修改提交为`Port #PR数 to 分支名`，cherry pick 至高版本分支
			- 对于`1.21.1forge`分支且含 Forge 侧修改的，提交为`Port #PR数 to 1.21.1forge`，仍执行 cherry pick，且包含`1.21.1neoforge`
		- 将 NeoForge 侧修改提交为`Port #PR数 to 分支名neoforge`，cherry pick 至包含 NeoForge 的高版本分支
	- 自`26.2neoforge`起，渲染差异是否需要向后同步由用户决定
6. 非正式全版本发布时，各版本的编译测试顺序（快速路径）：
	- 按以下顺序编译测试；若直接编译通过，则默认从主分支到该版本分支均通过：
		- `1.20.2`、`1.21.1forge`、`1.21.1neoforge`、`1.21.11neoforge`、`26.1.xneoforge`、`26.2neoforge`、最新分支
	- 出现版本差异时，在该区间内逐个排查，示例：
		- `1.21.1forge`不通过，则排查`1.20.2`、`1.20.4`、`1.21.1forge`
		- `1.21.11neoforge`不通过，则排查`1.21.1neoforge`、`1.21.4neoforge`、`1.21.6neoforge`、`1.21.10neoforge`
			- 将 1.21.11 的`ResourceLocation`到`Identifier`的修改单独提交为`Port ResourceLocation to 1.21.11 #PR数`
7. 在决定正式全版本发布前，必须进行**全版本编译测试**，并沿用上述流程

## 项目应用示例

# English
> wiki version: `26.12.43.1`.2

Workflow and maintenance approach for cross-version synchronization

Workflow convention that must be followed when synchronizing changes to newer versions in a cross-version Minecraft mod.
> Corresponding skill: `cross-version-maintenance-convention`

## Purpose

- Reduce porting cost during cross-version development
- Clarify the workflow and testing approach for cross-version synchronization

## Background

- Minecraft updates far more frequently than the mod ecosystem migrates; not every mod keeps up continuously
- After support for a new Minecraft version is added, the mod ecosystem for older versions will still persist for a long time
- Brute-force per-version porting can port to the latest Minecraft version at the lowest cost and fastest speed, but it is detrimental to synchronizing subsequent updates to multiple versions

### Design rationale

Starting from 1.20.1, major version ranges can be divided as follows:
- `[1.20.1, 1.21.1)`
- `[1.21.1, 26.1)`
- `[26.1, 27.1)`

The main branch is `core1.20.1` (Forge), which is merged into each version branch.
- Symmetrically complete the NeoForge-side adaptation on the first branch supporting NeoForge, `1.20.2` (Forge, NeoForge), then cherry pick it to all higher version branches that include NeoForge
- When merging, if the version has already switched to the corresponding [version range comment](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English), keep that switch during the merge; otherwise, wait for a later unified cherry pick
- When cherry picking per version, even if a higher version switches to [version range comments](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English) and then switches back, the Git history of the relevant code lines is already different

(Cross-version development experience) Heuristic approach to quickly identify version differences:
- Check for version differences at the first version of each major version range
	- If e.g. `1.21.1` and `1.21.11` are written the same way, consider both acceptable and skip per-version checks for now
- Version differences usually accumulate over versions; only a very small number of version differences exist temporarily in individual versions
- `1.20.2`/`1.20.4` need to be checked separately, and the old versions of compatibility mods need to be adapted separately
> Before an official all-version release, per-version compilation and testing is still required

### Implementation approaches
> Only discusses different approaches for cross-version mods; non-cross-version mods are out of scope

Currently, the basic principles by which mods support multiple versions fall into three categories:
1. Per-version modification
2. Extracting version differences
3. Maintaining multiple implementations based on [Stonecutter](https://stonecutter.kikugie.dev)
> Containment relation: 1 ⊂ 2 ⊂ 3

All cross-version maintenance approaches include 1 and 2; they mainly differ in whether [Stonecutter](https://stonecutter.kikugie.dev) is introduced, resulting in two maintenance strategies:
- Version branch strategy: no Stonecutter
- Stonecutter strategy: Stonecutter introduced

#### Stonecutter strategy
> Leans toward optimizing source code reuse and unified builds

1. Number of Git branches:
	- Optional; usually a single Git branch
	> Introducing multiple Git branches degrades into the [version branch strategy](#version-branch-strategy)
2. Reading source code:
	- **Forces introduction of version conditional branch syntax**, which is not Java syntax
	- Reading single-version code requires jumping around
	- Must contain all versions' code at once
	- Complex version conditional branches are hard to read intuitively
3. Lightweight web reading:
	- No syntax highlighting; **forces introduction of version conditional branch syntax**, which must be identified manually
4. Maintaining version differences:
	- Forces introduction of version conditional branch syntax
	- **Maintained in a single codebase**
	- ☺️**Automatically selects the corresponding version conditional branch** at build time
5. When version differences are frequent:
	- Must contain all versions' code at once
6. Added porting cost:
	- Merge conflicts: **maintained in a single codebase**
	- Single change: ☺️inline conditional replacement
	- Multi-version branching: version conditional branches
	- Large changes: version conditional branches
	- Large changes across multiple versions: version conditional branches, merging Git branches
7. Added learning cost:
	- Using the Stonecutter tool
	- Stonecutter version conditional branch syntax
	- Maintaining version differences in a single codebase

Compared to the [version branch strategy](#version-branch-strategy):
- No need to maintain independent multi-version implementations across Git branches
- No need to build across Git branches

#### Version branch strategy
> Leans toward optimizing version isolation and independent maintenance

1. Number of Git branches:
	- Multiple Git branches required
2. Reading source code:
	- May contain [version range comments](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English), which remain standard Java syntax
	- ☺️**Every Git branch is pure Java**
	- When maintaining per version, only the current version's code is visible; [version range comments](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English) may optionally be used to convey information across Git branches
	- Complex version differences can be isolated via Git branches to obtain a single-version snapshot for reading
3. Lightweight web reading:
	- ☺️Syntax highlighting supported; pure Java
4. Maintaining version differences:
	- ☺️**Dynamically switch [implementation approaches](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#implementation)**
	- Per-version maintenance across Git branches
	- Manually apply [version range comment](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English) conventions and adaptations across Git branches
5. When version differences are frequent:
	- ☺️**Dynamically switch [implementation approaches](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#implementation)**
6. Added porting cost:
	- Merge conflicts: per-version Git merge conflict resolution + per-version cherry pick
	- Single change: [one-off comment](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#one-off-comment) + per-version cherry pick
	- Multi-version branching: [segmented range](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#segmented-range) + per-version cherry pick
	- Large changes: [conflict-free segmented range](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#conflict-free-segmented-range)/[version-isolated range](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#version-isolated-range) + per-version cherry pick
	- Large changes across multiple versions: per-version maintenance on each Git branch
7. Added learning cost:
	- Using Git
	- [Version range comment](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English) conventions
	- Managing merge conflicts based on Git

Compared to the [Stonecutter strategy](#stonecutter-strategy):
- Git is a general software development skill
- Preserves Java readability
- [Version range comments](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English) can be switched flexibly to isolate version differences into each Git branch for maintenance
- Every Git branch is a version snapshot; new-version content can remain only on newer version branches
> If Stonecutter additionally creates Git branches, it loses the tool's advantage and introduces more complex merging

## Usage conventions

1. Git merge conflicts on the main branch and Git merge conflicts during cherry picks on non-main branches:
	- If the version has already handled the version difference and the handling still applies, keep it during the merge. Example:
		- `1.21.11` has already changed `ResourceLocation` to `Identifier` in the function signature
		- For a Git merge conflict caused by a change involving code around that line, keep the `Identifier` adaptation in this merge
	- If a difference from the original implementation logic has already arisen, do not keep the adapted content
		- Wait until the version is handled later, then adapt again and cherry pick
2. The main branch `core1.20.1` and `1.20.1` are switched within the same folder
	- Changes applied to all versions must be written on `core1.20.1`, then merged into `1.20.1` and other versions
3. Create a branch from the main branch `core1.20.1` for development; once done, submit a PR and merge it into the main branch
4. Merge the main branch `core1.20.1` into all higher version branches, then start resolving Git merge conflicts from the main branch
5. After the main branch `core1.20.1` is merged into higher version branches, start compilation testing on each version:
	- At this point, not every version is necessarily in a compilable state
	- If there are Forge-side changes, handle `1.20.2` first
	- `1.21.1forge` comes before `1.21.1neoforge`, and `1.21.1neoforge` is regarded as a higher version of `1.21.1forge`
	- Processing workflow for any branch:
		- Compiles successfully
		- If backward synchronization is needed:
			- Complete the construction `Back-port xxx diffs to 1.20.1 #PR number` on the main branch `core1.20.1`, where `xxx` is the branch name or the name of a single diff item
			- Merge the main branch `core1.20.1` into all higher version branches, then start resolving Git merge conflicts from the main branch
			- Restore the changes accumulated on the current version; part of the construction should already be included by the main branch
		- Commit core and Forge-side changes as `Port #PR number to branch name`, then cherry pick to higher version branches
			- For the `1.21.1forge` branch with Forge-side changes, commit as `Port #PR number to 1.21.1forge`; still cherry pick, and include `1.21.1neoforge`
		- Commit NeoForge-side changes as `Port #PR number to branch name neoforge`, then cherry pick to higher version branches that include NeoForge
	- Starting from `26.2neoforge`, the user decides whether rendering differences need backward synchronization
6. When not doing an official all-version release, the compilation testing order across versions (fast path):
	- Compile and test in the following order; if a version compiles directly, assume all versions from the main branch to that version branch pass:
		- `1.20.2`, `1.21.1forge`, `1.21.1neoforge`, `1.21.11neoforge`, `26.1.xneoforge`, `26.2neoforge`, latest branch
	- When a version difference appears, check each version within that range, for example:
		- If `1.21.1forge` fails, check `1.20.2`, `1.20.4`, `1.21.1forge`
		- If `1.21.11neoforge` fails, check `1.21.1neoforge`, `1.21.4neoforge`, `1.21.6neoforge`, `1.21.10neoforge`
			- Commit the 1.21.11 `ResourceLocation` to `Identifier` change separately as `Port ResourceLocation to 1.21.11 #PR number`
7. Before deciding on an official all-version release, **compilation testing on all versions** is mandatory, following the workflow above

## Project application examples
