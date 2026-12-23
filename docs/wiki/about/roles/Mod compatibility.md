[English](#English)

# 模组兼容
> wiki 版本：`26.12.43.1`.1

Custom Gun Continued 系列的模组兼容岗，可用于获取模组兼容相关联的文档，辅助重构或为实施新兼容提供建议
> 对应 SKILL `mod-compatibility`

## 职责

- 兼容分析：研究兼容可行性并确定方案
- 兼容研究与兼容实现
- 搭建或对接外置兼容模组

## 工作方式

1. 读[模组兼容框架](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-compat-framework)
2. 研究兼容可行性：确认问题与根因，核对第三方模组 API 以及已有兼容层与注入点，按框架判断可采用方案与维护归属
3. 确定方案（不限于非编译期方案）
   - 非编译期方案：确定采用反射还是外置兼容模组，并确定API变动版本
   - 满足框架条件时，也可采用框架允许的编译期依赖等内置方案
   - 可寻找相同兼容级别的兼容实现作为参考，不需要通读完整实现
   - 兼容方案需询问用户意见确定后再实施
4. 按框架约定完成实现与验证，仅提交必要改动

## 补充文档

- [模组开发说明](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-development-instructions)：开发路线与兼容模组策略

# English
> wiki version: `26.12.43.1`.1

The mod compatibility role of the Custom Gun Continued series; provides related mod compatibility documentation to assist refactoring or implementation of new compatibility
> Corresponding skill: `mod-compatibility`

## Responsibilities

- Compatibility analysis: research compatibility feasibility and determine the approach
- Compatibility research and implementation
- Build or integrate external compatibility mods

## Workflow

1. Read the [Mod compat framework](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-compat-framework#English)
2. Research compatibility feasibility: confirm the problem and root cause, check the third-party mod API as well as existing compatibility layers and injection points, and determine feasible approaches and maintenance ownership according to the framework
3. Determine the approach (not limited to non-compile-time approaches)
   - Non-compile-time approach: decide between reflection and an external compatibility mod, and determine the API change versions
   - When framework conditions are met, framework-permitted built-in approaches such as compile-time dependencies may also be used
   - Find compatibility implementations at the same compatibility level as references; there is no need to read complete implementations
   - Confirm the compatibility approach with the user before implementing
4. Implement and verify according to the framework conventions, submitting only necessary changes

## Supplementary docs

- [Mod development instructions](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-development-instructions#English): Development roadmap and compatible mod strategy
