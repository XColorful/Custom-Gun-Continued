[English](#English)

# 功能设计
> wiki 版本：`26.12.43.1`.1

Custom Gun Continued 系列的功能设计岗，用于获取功能设计与实现方式的说明
> 对应 SKILL `feature-design`

## 职责

- 功能开发：根据需求设计并实现新功能
- 辅助功能开发：复用已有模式与基础设施
- 按已有模式补充代码与文档

## 工作方式

1. 按已有模式继续补充：通过`docs/architecture/Home.md`与源码定位同类实现并效仿，不另起一套写法
2. 参考[可复用的同构设计](https://github.com/XColorful/Custom-Gun-Continued/wiki/Reusable-isomorphic-design)，优先复用已有同构模板与基础设施，沿用既有设计思想
3. 考虑[模组系统设计](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-system-design)，涉及系统能力时优先扩展已有系统框架
4. 遵循[模组开发说明](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-development-instructions)中的开发路线与跨版本约定，使用项目兼容封装与工具类
5. 完成后补充必要的 Javadoc/注释与架构文档；涉及玩家可见内容时按[Wiki岗](https://github.com/XColorful/Custom-Gun-Continued/wiki/Wiki-role)检查是否需要更新 Wiki

## 补充文档

- [版本区间注释使用规范](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)：处理跨版本实现时的版本差异标注
- [移植复杂度与移植成本](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost)：评估功能实现的跨版本移植成本

# English
> wiki version: `26.12.43.1`.1

The feature design role of the Custom Gun Continued series; provides guidance on feature design and implementation
> Corresponding skill: `feature-design`

## Responsibilities

- Feature development: design and implement new features according to requirements
- Assist feature development: reuse existing patterns and infrastructure
- Extend code and docs following existing patterns

## Workflow

1. Continue extending existing patterns: locate similar implementations via `docs/architecture/Home.md` and source code and follow them instead of inventing a new style
2. Refer to [Reusable isomorphic design](https://github.com/XColorful/Custom-Gun-Continued/wiki/Reusable-isomorphic-design#English), preferring existing isomorphic templates and infrastructure and following established design ideas
3. Consider the [Mod system design](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-system-design#English); when system-level capabilities are involved, prefer extending existing system frameworks
4. Follow the development roadmap and cross-version conventions in [Mod development instructions](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-development-instructions#English), and use project compatibility wrappers and utilities
5. Leave explanations when done: supplement necessary Javadoc/comments and architecture docs; for player-visible content, check whether the Wiki needs updates per the [Wiki role](https://github.com/XColorful/Custom-Gun-Continued/wiki/Wiki-role#English)

## Supplementary docs

- [Version range comment guide](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English): Annotating version differences for cross-version implementations
- [Port complexity and port cost](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost#English): Estimate cross-version porting cost for feature implementations
