[English](#English)

# Wiki岗
> wiki 版本：`26.12.43.1`.1

Custom Gun Continued 系列的 Wiki 岗，开发时可检查变更项是否需要更新 Wiki，以及如何编写 Wiki
> 对应 SKILL `wiki-role`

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

- 读[模组版本](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-version)中的 Wiki 版本号规则，初始化或更新版本号；新建文档（未提交过远端）的版本号从`0`开始
- 默认效仿同目录或父文件夹下其他 Wiki 已有模式编写
- Markdown 格式与排版，并保持术语对齐已有文档
- 新增文档时，按已有模式检查是否需要更新`Home.md`和`_Sidebar.md`

## 补充文档

- [模组岗位](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-roles)：岗位职责总览

# English
> wiki version: `26.12.43.1`.1

The Wiki role of the Custom Gun Continued series; checks whether changes require Wiki updates and how to write the Wiki
> Corresponding skill: `wiki-role`

## Responsibilities

- Check whether changes require Wiki updates
- Write or update Wiki documentation, following Wiki version rules and existing formatting patterns
- Keep the `docs/wiki/` source repository directory in sync with the GitHub `.wiki` repository

## Workflow

The Custom Gun Continued Wiki exists in two places: the `docs/wiki/` directory in the source repository and the GitHub `.wiki` repository:
- Both repositories contain the same Wiki content, differing only in hierarchical vs. flat directory structure
- The source repository has no GitHub Actions configured and does not automatically sync to the `.wiki` repository

Read `docs/wiki/Home.md`; if the change falls under an area covered by the Wiki index, check the Wiki further
- All Wiki changes should be committed/merged to the source repository main branch `core1.20.1`, and merged from the main branch to higher-version branches
- If you are not on the main branch and the current branch is not targeting the main branch, query whether the local repository has a main branch worktree
- For the `1.20.1` branch, help switch to `core1.20.1` and remind the user to commit on `core1.20.1`
- Check whether a local `.wiki` repository exists; if so, sync changes to it without committing proactively

### Wiki writing style

- Read the Wiki version rules in [Mod version](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-version#English), and initialize or update the version number; new documents (not yet committed to the remote) start their version number at `0`
- Follow existing Wiki patterns in the same directory or parent folder by default
- Keep Markdown formatting and layout consistent with existing docs, and align terminology
- When adding a new document, check whether `Home.md` and `_Sidebar.md` need updates following existing patterns

## Supplementary docs

- [Mod roles](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-roles#English): Role responsibilities overview
