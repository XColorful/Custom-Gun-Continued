---
name: legacy-project-migration-role
description: Custom Gun Continued 系列的旧项目迁移岗，用于获取旧项目迁移说明，并为旧 TaCZ 扩展模组迁移及对照 TaCZ 提供索引
---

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

- `docs/wiki/developer/Mod development instructions.md`：迁移实现遵循的开发路线与兼容封装
- `docs/wiki/developer/skills/Reusable isomorphic design.md`：迁移重构时复用已有同构设计
- `docs/wiki/developer/skills/Port complexity and port cost.md`：评估迁移功能的跨版本移植成本
