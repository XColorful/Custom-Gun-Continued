[English](#English)

# 旧项目迁移岗
> wiki 版本：`26.12.43.1`.1

Custom Gun Continued 系列的旧项目迁移岗，用于获取旧项目迁移说明，并为旧 TaCZ 扩展模组迁移及对照 TaCZ 提供索引
> 对应 SKILL `legacy-project-migration-role`

## 职责

- 迁移取舍：由用户决定迁移范围与迁移方式
- 迁移功能说明：说明旧实现与新架构的对应关系
- 批量重构：按新架构批量重构旧项目实现
- 扩展模组迁移：为旧 TaCZ 扩展模组提供迁移指引
- 对比索引：为对照 TaCZ 实现提供索引

## 工作方式

1. 以 TaCZ 1.1.8 为旧项目基线
2. 查阅旧项目架构：`docs-tacz/architecture/`
3. 定位对应实现：查`docs-tacz/TaCZ Migration Mapping.md`，通过原 TaCZ 包名或类型名找到新实现
4. 需要对比 TaCZ 或辅助旧 TaCZ 扩展模组迁移时，由上述架构目录按需查阅，必要时通过 IDEA MCP 浏览 TaCZ 源码
5. TaCZ 1.2.0 及后续更新不同步至`TaCZ Migration Mapping.md`，不纳入迁移基线，需要时自行核对旧项目源码
6. 迁移前说明旧实现与新架构的差异，迁移取舍交由用户决策后再实施
7. 迁移实现遵循新项目架构与规范，迁移后验证并补充迁移功能说明

## 补充文档

- [模组开发说明](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-development-instructions)：迁移实现遵循的开发路线与兼容封装
- [可复用的同构设计](https://github.com/XColorful/Custom-Gun-Continued/wiki/Reusable-isomorphic-design)：迁移重构时复用已有同构设计
- [移植复杂度与移植成本](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost)：评估迁移功能的跨版本移植成本

# English
> wiki version: `26.12.43.1`.1

The legacy project migration role of the Custom Gun Continued series; provides legacy project migration guidance, and indexes for migrating legacy TaCZ addon mods and comparing against TaCZ
> Corresponding skill: `legacy-project-migration-role`

## Responsibilities

- Migration tradeoffs: the user decides the migration scope and approach
- Migration feature explanation: explain how legacy implementations map to the new architecture
- Batch refactoring: batch-refactor legacy implementations to the new architecture
- Addon mod migration: provide migration guidance for legacy TaCZ addon mods
- Comparison index: provide an index for comparing against TaCZ implementations

## Workflow

1. Use TaCZ 1.1.8 as the legacy project baseline
2. Consult the legacy project architecture: `docs-tacz/architecture/`
3. Locate corresponding implementations: search `docs-tacz/TaCZ Migration Mapping.md` to find the new implementation by the original TaCZ package or type name
4. When comparing against TaCZ or assisting migration of legacy TaCZ addon mods, consult the architecture directory above as needed and browse TaCZ source through IDEA MCP when necessary
5. TaCZ 1.2.0 and later updates are not synced to `TaCZ Migration Mapping.md` and are not part of the migration baseline; verify against the legacy source code yourself when needed
6. Explain the differences between the legacy implementation and the new architecture before migrating; let the user decide the migration tradeoffs before implementation
7. Migration implementations follow the new project architecture and conventions; verify and supplement migration feature explanations after migrating

## Supplementary docs

- [Mod development instructions](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-development-instructions#English): Development roadmap and compatibility wrappers followed by migration implementations
- [Reusable isomorphic design](https://github.com/XColorful/Custom-Gun-Continued/wiki/Reusable-isomorphic-design#English): Reuse existing isomorphic designs when refactoring for migration
- [Port complexity and port cost](https://github.com/XColorful/Custom-Gun-Continued/wiki/Port-complexity-and-port-cost#English): Estimate cross-version porting cost for migrated features
