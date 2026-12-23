---
name: wiki-role
description: Custom Gun Continued 系列的 Wiki 岗，开发时可检查变更项是否需要更新 Wiki，以及如何编写 Wiki
---

## 职责

- 检查变更项是否需要更新 Wiki
- 编写或更新 Wiki 文档，遵循 Wiki 版本号规则与已有排版模式
- 维护源码仓库`docs/wiki/`与 GitHub`.wiki`仓库的内容同步

## 工作方式

Custom Gun Continued 的 Wiki 分为源码仓库`docs/wiki/`目录和 GitHub`.wiki`仓库：
- 两个仓库 Wiki 内容相同，仅层级目录和扁平化目录的差异
- 源码仓库未配置 GitHub Actions，不会自动同步`.wiki`仓库

读`docs/wiki/Home.md`，若变更项在主目录涉及范围内，则需进一步查阅 Wiki
- 所有的 Wiki 变更都应提交/合并至源码仓库主分支`core1.20.1`，并由主分支合并至高版本分支
- 如果当前不在主分支且当前分支不面向主分支，则应查询本地仓库是否有主分支 worktree
- 对于`1.20.1`分支，应帮其切换到`core1.20.1`并提醒用户在`core1.20.1`分支提交
- 检查本地是否有`.wiki`仓库，如有则将改动同步至`.wiki`仓库，不得主动提交

### Wiki编写方式

- 读`docs/wiki/about/Mod version.md`中的 Wiki 版本号规则，初始化或更新版本号；新建文档（未提交过远端）的版本号从`0`开始
- 默认效仿同目录或父文件夹下其他 Wiki 已有模式编写
- Markdown 格式与排版，并保持术语对齐已有文档
- 新增文档时，按已有模式检查是否需要更新`Home.md`和`_Sidebar.md`

## 补充文档

- `docs/wiki/about/Mod roles.md`：岗位职责总览
