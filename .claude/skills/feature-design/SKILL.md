---
name: feature-design
description: Custom Gun Continued 系列的功能设计岗，用于获取功能设计与实现方式的说明
---

## 职责

- 功能开发：根据需求设计并实现新功能
- 辅助功能开发：复用已有模式与基础设施
- 按已有模式补充代码与文档

## 工作方式

1. 按已有模式继续补充：通过`docs/architecture/Home.md`与源码定位同类实现并效仿，不另起一套写法
2. 参考`docs/wiki/developer/skills/Reusable isomorphic design.md`，优先复用已有同构模板与基础设施，沿用既有设计思想
3. 考虑`docs/wiki/about/roles/Mod system design.md`，涉及系统能力时优先扩展已有系统框架
4. 遵循`docs/wiki/developer/Mod development instructions.md`中的开发路线与跨版本约定，使用项目兼容封装与工具类
5. 完成后补充必要的 Javadoc/注释与架构文档；涉及玩家可见内容时按`docs/wiki/about/roles/Wiki role.md`检查是否需要更新 Wiki

## 补充文档

- `docs/wiki/developer/skills/Version range comment guide.md`：处理跨版本实现时的版本差异标注
- `docs/wiki/developer/skills/Port complexity and port cost.md`：评估功能实现的跨版本移植成本
