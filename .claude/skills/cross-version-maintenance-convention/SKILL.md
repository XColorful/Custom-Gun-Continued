---
name: cross-version-maintenance-convention
description: 在 Minecraft 跨版本模组中将改动同步至高版本时必须遵守的流程规范
---

若 Agent 应用该规范时仍有疑问，则进一步阅读`docs/wiki/developer/skills/Cross version maintenance convention.md`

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
- 合并时，若该版本已切换至对应的[版本区间注释](docs/wiki/developer/skills/Version range comment guide.md)，则合并时保留该切换；否则等后续统一 cherry pick
- 逐版本 cherry pick 时，即使高版本在切换[版本区间注释](docs/wiki/developer/skills/Version range comment guide.md)后又切回，相关代码行的 Git 历史信息也已不同

（跨版本开发经验）快速排查版本差异的启发式方法：
- 在每个大版本区间的首个版本检查是否存在版本差异
	- 如`1.21.1`与`1.21.11`写法一致，则视为均可接受，暂不逐版本检查
- 版本差异通常随版本持续累积，仅有极少数版本差异会临时存在于个别版本中
- `1.20.2`/`1.20.4`需单独检查，并单独适配兼容模组的旧版本
> 正式全版本发布时，仍需要逐版本编译测试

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
