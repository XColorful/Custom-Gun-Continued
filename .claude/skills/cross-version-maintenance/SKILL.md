---
name: cross-version-maintenance
description: Custom Gun Continued 系列的跨版本维护岗，用于获取跨版本同步与版本差异处理，以及兼容封装的说明
---

## 职责

- 将主分支更新同步至高版本分支
- 处理合并冲突与编译失败
- 实现跨版本维护方案，维护版本区间注释与 Javadoc
- 验证主分支与高版本分支的编译/测试结果

## 工作方式

1. 读`docs/wiki/developer/Mod development instructions.md`中的「开发原理」「开发流程」，以及`docs/wiki/developer/Mod development skills.md`中的「跨版本开发规范」；同步改动时遵循`docs/wiki/developer/skills/Cross version maintenance convention.md`
2. 新增跨版本兼容实现可借鉴已有的设计思想（参考`docs/wiki/developer/skills/Reusable isomorphic design.md`）
3. 合并冲突或编译不过时，先检查是否已有兼容层，优先复用或效仿已有跨版本封装
4. 实现跨版本维护方案，向后对齐 Javadoc
5. 可能需要临时也在高版本实现相同功能，此时需要主分支与高版本测试均通过
6. 测试通过后，用户审阅写法时可能需要微调版本区间写法，高版本分支如有临时修改则需要对齐

## 补充文档

- `docs/architecture/client/render/Home.md`：渲染体系的跨版本维护约定
