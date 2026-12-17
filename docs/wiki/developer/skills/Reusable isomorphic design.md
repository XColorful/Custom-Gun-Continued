[English](#English)

# 可复用的同构设计
> wiki 版本：`26.12.42`.0

跨文件复用，让后人可学；跨模组复用，让众人可学

## 目的

跨文件复用：
- 前期集中统一设计
- 后续复用设计成果
- 复制粘贴简单高效
- 不要止于如何起步

让后人可学：
- 项目各处设计统一
- 项目处处保持有序
- 便于后人参考研究
- 相同模式继续完成

跨模组复用：
- 基础设施跨模组复用
- 不再需要从零造轮子
- 设计思想跨模组应用
- 结合实际继续再优化

让众人可学：
- 设计思想开源共享
- 对内对外开放学习
- 共同讨论孰优孰劣
- 共同参与优化改进

## 背景

- 模组开发并不是处处都要涉猎新领域；已有设计也并非永远不需改进
- 对同一领域内容，随时间流逝难以记住全部；逐渐引入差异性，项目持续混乱
- 新人想入坑，总是需要从零钻研；摸索前人走过的路，却找不到一条确定的路径
- “后续发现问题，持续优化改进”总比“过度准备，从未开始”要好得多

### 设计说明

（跨模组开发经验）起步困境：
- 很多时候不愿意做一个设计，往往是因为需要立即付出基建成本
- 对于每开发者每模组内部的每个领域的细节，提前规划设计或制作兼容层的成本均大于收益
- 同时也使[移植复杂度和移植成本](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost)更难得到解决，加剧了模组版本扎堆和模组断代问题

制作并提供可复用的同构设计：
- 降低后人使用该设计的学习和部署成本
- 促进后续开发复用前人的基建
- 转变开发范式，社区共同尽力参与解决知识断代和无人可接手的问题

并不是指所有开发都必须考虑这个问题，真正需要注意的问题在于：
- 如果你不知道怎么做、不方便做、不肯去做
- 那么最终没有落地的原因就不是做不了、没法做，而是从未踏出第一步
- 当已经渡过了初期的阵痛，转向更可延续的发展方式，未来就持续形成复利

### 实现方式

> 包含一些典型案例，用于展示设计思想

#### 同构模板类

Tag类：
- 确定项目包组织方式，集中字符串引用，单一事实来源
- 修改一处即可处处生效，并强制思考向后兼容每个调用点的问题，反作用于前期设计阶段

枚举类反序列化：
- 显式构造`static final Map<String, Enum<E>>`，零容错的`Enum#valueOf`不再是唯一方式
- 简单无脑，易于批量复制
- `@Nullable fromString`提供黄色波浪线提示

抽象同构父类：
- 全部子类保持同构的实现方式，后续统一修改
- 后续新增子类则可学习已有子类，按相同模式继续实现

#### 基础设施类

通用事件机制：
- 利于与模组平台侧事件解耦
- 利于跨模组复用

跨版本封装类：
- 利于集中管理版本差异
- 为承接后续版本差异提供参考路径
- 利于其他模组按需学习参考

#### 文档组织结构

对于简易模组或初期学习阶段，文档的用处非常有限的同时，不知道怎么写、不知道有什么用

如果逐渐掌握更多技术，模组越做越大的同时还缺少文档，就会越来越陷入结构性问题：
- 内容越多，需要写的文档越多，越容易在起步阶段劝退
- 对已经能用的旧代码、当前开发者已经熟悉的内容，更没动力去专门文档化
- 若产生“后人与我何干？”的思想，那么项目的技术债就更难接手解决了

没有唯一最优的文档结构，只有唯一要尽力避免的“无文档结构”

#### 跨版本架构

不是所有模组都要跨版本开发，但不能所有模组都没有跨版本开发

“版本扎堆”的核心原因需要分阶段看：
- 前期原因是各模组的版本跟进意愿与[移植复杂度和移植成本](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost)
- 后期原因是关键大型模组停滞对生态产生持续增强的引力

主流知名模组各有不同的跨版本方案，但并非所有开发者都能学习并复用

#### 社区互相参与

兼容模组/扩展模组是模组生态不可缺少的重要组成部分
- 社区不乏激情参与贡献，但并非所有模组都足够开放

主模组提供可复用的贡献路径：
- 如官方扩展模组示例、贡献规范引导，外置兼容示范
- 提供清晰易学的路径，便于新鲜血液的不断涌入接力，利于将社区热情转化为对生态的实际贡献

例如对于外置兼容模组，并不一定比内置兼容要好，而是：
- 如果模组不够开放，那么就只能外置兼容补丁
- 如果不肯新建模组工程，那么最终就一定是搁置或内置兼容
- 进而核心开发团队把握兼容质量，堆积后续维护成本

## 项目应用示例

Tag类：
- `dev/xcolorful/customgun/core/api/**/*Tag.java`

枚举类：
- 大多都实现`dev.xcolorful.customgun.core.api.resource.ResourceTag`，提前确定用于`CompoundTag`/类别/`Json`的字符串
- 大多都提供`public static @Nullable Enum<E> fromString(String name)`

[Custom Gun Continued](https://github.com/XColorful/Custom-Gun-Continued) 复用 [Custom BattleRoyale](https://github.com/XColorful/BattleRoyale) 事件设计：
- `dev.xcolorful.customgun.core.api.event`复用自定义事件设计`xiao.battleroyale.api.event`
- `dev.xcolorful.customgun.forge.event`复用平台侧事件类`xiao.battleroyale.compat.forge.event`

文档组织结构：
- [Custom Gun Continued](https://github.com/XColorful/Custom-Gun-Continued) 复用 [Custom BattleRoyale](https://github.com/XColorful/BattleRoyale) 文档组织结构
- 效仿相同文档结构，[Custom Gun Continued](https://github.com/XColorful/Custom-Gun-Continued) 补全 [TaCZ](https://github.com/MCModderAnchor/TACZ) 参考文档

跨版本架构：
- [Custom Gun Continued](https://github.com/XColorful/Custom-Gun-Continued) 复用 [Custom BattleRoyale](https://github.com/XColorful/BattleRoyale) 跨版本架构并继续迭代
- [Custom BattleRoyale](https://github.com/XColorful/BattleRoyale) 及 [Custom Gun Continued](https://github.com/XColorful/Custom-Gun-Continued) 扩展模组复用跨版本基建

# English
> wiki version: `26.12.42`.0

Reuse across files, so those who come after can learn; reuse across mods, so everyone can learn

## Purpose

Cross-file reuse:
- Unified design in one place up front
- Reuse the design results afterwards
- Copy and paste is simple and efficient
- Don't stop at getting started

Let those who come after learn:
- Consistent design throughout the project
- Order maintained everywhere in the project
- Easy for newcomers to study and reference
- Continue completing work with the same patterns

Cross-mod reuse:
- Infrastructure reused across mods
- No more reinventing the wheel
- Design ideas applied across mods
- Keep optimizing in practice

Let everyone learn:
- Design ideas shared openly
- Open to learning both internally and externally
- Discuss together what works better or worse
- Participate together in optimization and improvement

## Background

- Mod development does not require venturing into new domain everywhere; existing designs do not remain in need of improvement forever
- For the same domain, it is hard to remember everything over time; differences gradually creep in and the project falls into continuous chaos
- Newcomers who want to get started always have to study from scratch; they retrace paths walked by predecessors, yet find no definite route
- "Discover problems later and keep improving" is far better than "over-prepare and never start"

### Design rationale

(Cross-mod development experience) Starting dilemma:
- Many times people are unwilling to make a design simply because it requires paying infrastructure costs immediately
- For every detail in every domain of every developer and every mod, planning or building a compatibility layer ahead of time costs more than it gains
- It also makes [Port complexity and port cost](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost#English) harder to resolve, aggravating the clustering of mod versions and the problem of mod generations dying out

Producing and providing a reusable isomorphic design:
- Lowers the learning and deployment cost for those who come after
- Encourages later development to reuse predecessors' infrastructure
- Shifts the development paradigm, so the community joins in solving knowledge gaps between generations and the problem of having no one to take over

It does not mean every development effort must consider this; the real issue worth noting is:
- If you don't know how, find it inconvenient, or are unwilling to do it
- Then the reason it never lands is not that it cannot be done, but that the first step was never taken
- Once past the early growing pains and turned toward a more sustainable way of developing, the future keeps compounding

### Implementation

> Includes some typical cases to illustrate the design ideas

#### Isomorphic template classes

Tag classes:
- Establish the project package organization, centralize string references, single source of truth
- Change one place and it takes effect everywhere, and forces thinking about backward compatibility at every call site, feeding back into the initial design phase

Enum deserialization:
- Explicitly construct `static final Map<String, Enum<E>>`; the strict `Enum#valueOf` is no longer the only option
- Simple and straightforward, easy to copy in bulk
- `@Nullable fromString` gives a yellow squiggle hint

Abstract isomorphic parent classes:
- All subclasses keep an isomorphic implementation, modified uniformly later
- New subclasses can learn from existing ones and follow the same pattern

#### Infrastructure classes

Generic event mechanism:
- Helps decouple from platform-side mod events
- Helps cross-mod reuse

Cross-version wrapper classes:
- Help centralize version differences
- Provide a reference path for handling future version differences
- Help other mods learn and reference as needed

#### Documentation organization structure

For simple mods or early learning stages, documentation is of very limited use, and one doesn't know how to write it or what it is for

If you gradually master more skills and the mod grows larger while still lacking documentation, you sink deeper into structural problems:
- The more content, the more documentation needs to be written, making it easier to be discouraged at the start
- For old code that already works and content the current developer is already familiar with, there is even less motivation to document it
- If a "what do later generations have to do with me?" mindset takes hold, the project's technical debt becomes even harder for anyone to take over and resolve

There is no single optimal documentation structure, only the one thing to try hardest to avoid: "no documentation structure"

#### Cross-version architecture

Not every mod has to develop across versions, but not every mod can afford to skip cross-version development

The core reason for "version clustering" needs to be viewed in stages:
- Early on, it is each mod's willingness to keep up with versions and [Port complexity and port cost](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost#English)
- Later on, it is the sustained, strengthening gravity that stalled key large mods exert on the ecosystem

Major well-known mods each have different cross-version approaches, but not every developer can learn from and reuse them

#### Community participation

Compatibility mods/addon mods are an indispensable part of the mod ecosystem
- The community is not short of passionate contributors, but not every mod is open enough

The main mod provides reusable contribution paths:
- Such as official addon mod examples, contribution convention guides, and external compatibility demonstrations
- Provide clear, easy-to-learn paths so fresh blood can keep joining and carrying the torch, turning community enthusiasm into real contributions to the ecosystem

For example, for external compatibility mods, they are not necessarily better than built-in compatibility; rather:
- If the mod is not open enough, then external compatibility patches are the only choice
- If you are unwilling to set up a new mod project, then the result is inevitably shelving it or building compatibility in-house
- Then the core development team bears the compatibility quality and piles up future maintenance costs

## Project application examples

Tag classes:
- `dev/xcolorful/customgun/core/api/**/*Tag.java`

Enums:
- Most implement `dev.xcolorful.customgun.core.api.resource.ResourceTag`, fixing in advance the strings used for `CompoundTag`/categories/`Json`
- Most provide `public static @Nullable Enum<E> fromString(String name)`

[Custom Gun Continued](https://github.com/XColorful/Custom-Gun-Continued) reuses the [Custom BattleRoyale](https://github.com/XColorful/BattleRoyale) event design:
- `dev.xcolorful.customgun.core.api.event` reuses the custom event design `xiao.battleroyale.api.event`
- `dev.xcolorful.customgun.forge.event` reuses the platform-side event classes `xiao.battleroyale.compat.forge.event`

Documentation organization structure:
- [Custom Gun Continued](https://github.com/XColorful/Custom-Gun-Continued) reuses the [Custom BattleRoyale](https://github.com/XColorful/BattleRoyale) documentation organization structure
- Following the same documentation structure, [Custom Gun Continued](https://github.com/XColorful/Custom-Gun-Continued) completes the [TaCZ](https://github.com/MCModderAnchor/TACZ) reference documentation

Cross-version architecture:
- [Custom Gun Continued](https://github.com/XColorful/Custom-Gun-Continued) reuses the [Custom BattleRoyale](https://github.com/XColorful/BattleRoyale) cross-version architecture and continues iterating
- Addon mods of [Custom BattleRoyale](https://github.com/XColorful/BattleRoyale) and [Custom Gun Continued](https://github.com/XColorful/Custom-Gun-Continued) reuse the cross-version infrastructure
