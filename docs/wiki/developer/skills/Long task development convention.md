[English](#English)

# 长任务开发规范
> wiki 版本：`26.12.43.1`.0

用开发流程驾驭瞬时移植复杂度，阶段性分解移植复杂度

在 Minecraft 跨版本模组长期开发时必须遵守的渐进式流程规范
> 对应 SKILL `long-task-development-convention`

## 目的

- 降低跨版本开发时的移植成本
- 降低跨版本开发中的瞬时复杂度
- 降低跨版本开发中的移植阻力

## 背景

- Minecraft 各类注册、原版机制更新频率不同，存在版本差异
- 同类机制在不同版本的移植适配方式，在增量开发中可提取复用、跨模组复用
- 尚未研究的移植内容总量和移植复杂度过大时，需要同时了解大量内容且难以及时测试验证，形成移植阻力

### 设计说明

（跨版本开发经验）框架与实现分步跨版本，有助于抑制瞬时移植复杂度爆炸，降低[移植复杂度](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost)耦合
- 隔离框架与实现，先对同步框架/注册这类可复用内容进行跨版本同步，减少后续跨版本功能开发时的框架阻力
- 先对框架进行跨版本同步，同时为后续实现探明版本差异情况，进而能提前设计[版本区间注释](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)，控制并维护移植复杂度
- 先实现框架而延迟实现，可使别处填充占位并为后续实现时统计使用场景，反作用于框架设计

## 使用规范

1. 先寻找同类型框架/实现
	- 优先按已有跨版本维护策略实现
	- 复用同构模板设计则严格遵守相同的判空、调用逻辑、扩展方式、代码排版等约束
2. 将搭建框架与实现拆分为不同 PR
	- 优先对注册这类稳定模板内容进行跨版本同步
	- 对单个 PR 进行阶段性测试，缩小范围提前排查潜在问题

## 项目应用示例

先实现指令注册、网络注册这类基建
- 初期铺设基建，可规避后续增量添加时的起步阻力
- 跨模组复用基建探索，规避重复学习

跨版本同步挂载资源解析，实现版本无关的资源解析格式

实现各功能接口框架设计

其余各部分均可引用功能接口
- 让后续实现接口时可了解调用方使用场景，避免过早设计抽象

实现各功能接口设计

# English
> wiki version: `26.12.43.1`.0

Harness instantaneous porting complexity with the development process, breaking porting complexity down into stages

Progressive workflow convention that must be followed during long-term development in cross-version Minecraft mods.
> Corresponding skill: `long-task-development-convention`

## Purpose

- Reduce porting cost during cross-version development
- Reduce instantaneous complexity during cross-version development
- Reduce porting resistance during cross-version development

## Background

- The various Minecraft registrations and vanilla mechanisms update at different frequencies, resulting in version differences
- The porting adaptation approaches for similar mechanisms across different versions can be extracted and reused in incremental development, and reused across mods
- When the total amount of uninvestigated porting content and porting complexity is too large, a lot of content must be understood at once and it is hard to test and verify in time, creating porting resistance

### Design rationale

(Cross-version development experience) Porting the framework and the implementation to new versions in separate steps helps suppress the explosion of instantaneous porting complexity and reduces [port complexity](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost#English) coupling
- Isolate framework from implementation; first synchronize reusable content such as sync frameworks/registration across versions to reduce framework resistance in subsequent cross-version feature development
- Synchronize the framework across versions first, while probing version differences for the subsequent implementation, so that [version range comments](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English) can be designed in advance to control and maintain port complexity
- Implementing the framework first and delaying the implementation allows other places to fill in placeholders and gather usage scenarios for later implementation, which feeds back into the framework design

## Usage conventions

1. First look for frameworks/implementations of the same kind
	- Prefer implementing according to existing cross-version maintenance strategies
	- When reusing an isomorphic template design, strictly follow the same constraints on null checks, call logic, extension approach, code layout, etc.
2. Split building the framework and the implementation into separate PRs
	- Prioritize cross-version synchronization of stable template content such as registration
	- Test each PR in stages to narrow the scope and find potential problems early

## Project application examples

Implement infrastructure such as command registration and network registration first
- Laying infrastructure early avoids the startup resistance of incrementally adding it later
- Exploring infrastructure reuse across mods avoids learning the same thing repeatedly

Synchronize mount resource parsing across versions to achieve a version-agnostic resource parsing format

Implement the framework design for each feature interface

All other parts can reference the feature interfaces
- So that later interface implementations can know callers' usage scenarios and avoid premature abstraction

Implement the design of each feature interface
