[English](#English)

# 跨版本维护
> wiki 版本：`26.12.43.1`.2

Custom Gun Continued 系列的跨版本维护岗，用于获取跨版本同步与版本差异处理，以及兼容封装的说明
> 对应 SKILL `cross-version-maintenance`

## 职责

- 将主分支更新同步至高版本分支
- 处理合并冲突与编译失败
- 实现跨版本维护方案，维护版本区间注释与 Javadoc
- 验证主分支与高版本分支的编译/测试结果

## 工作方式

1. 读[模组开发说明](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-development-instructions)中的「开发原理」「开发流程」，以及[跨版本开发规范](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-development-skills#跨版本开发规范)；同步改动时遵循[跨版本维护规范](https://github.com/XColorful/Custom-Gun-Continued/wiki/Cross-version-maintenance-convention)
2. 新增跨版本兼容实现可借鉴已有的设计思想（参考[可复用的同构设计](https://github.com/XColorful/Custom-Gun-Continued/wiki/Reusable-isomorphic-design)）
3. 合并冲突或编译不过时，先检查是否已有兼容层，优先复用或效仿已有跨版本封装
4. 实现跨版本维护方案，向后对齐 Javadoc
5. 可能需要临时也在高版本实现相同功能，此时需要主分支与高版本测试均通过
6. 测试通过后，用户审阅写法时可能需要微调版本区间写法，高版本分支如有临时修改则需要对齐

## 补充文档

- `docs/architecture/client/render/Home.md`：渲染体系的跨版本维护约定

# English
> wiki version: `26.12.43.1`.2

The cross-version maintenance role of the Custom Gun Continued series; provides guidance on cross-version syncing, version difference handling, and compatibility wrappers
> Corresponding skill: `cross-version-maintenance`

## Responsibilities

- Sync updates from the main branch to higher-version branches
- Resolve merge conflicts and compilation failures
- Implement cross-version maintenance solutions and maintain version range comments and Javadoc
- Verify build/test results on both the main branch and higher-version branches

## Workflow

1. Read the "Development fundamentals" and "Development workflow" sections of [Mod development instructions](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-development-instructions#English), as well as the [Cross-version development conventions](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-development-skills#Cross-version-development-conventions); follow the [Cross-version maintenance convention](https://github.com/XColorful/Custom-Gun-Continued/wiki/Cross-version-maintenance-convention#English) when syncing changes
2. Borrow existing design ideas when adding cross-version compatibility implementations (see [Reusable isomorphic design](https://github.com/XColorful/Custom-Gun-Continued/wiki/Reusable-isomorphic-design#English))
3. When hitting merge conflicts or compilation failures, first check whether a compatibility layer already exists and prefer reusing or following existing cross-version wrappers
4. Implement the cross-version maintenance solution and sync Javadoc backward
5. You may temporarily need to implement the same feature on higher versions; in that case both the main branch and higher-version branches must pass tests
6. After tests pass, the user may tweak version range comment style during review; if higher-version branches have temporary changes, align them accordingly

## Supplementary docs

- `docs/architecture/client/render/Home.md`: Cross-version maintenance conventions for the rendering system
