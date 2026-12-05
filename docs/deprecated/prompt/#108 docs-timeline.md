> #108 提示词

# 

```
TaCZ 1.1.7-hotfix跟加速渲染安装后有目镜内渲染手的问题（没有被木板剔除掉）#616 https://github.com/MCModderAnchor/TACZ/issues/616  
实测1.1.7-hotfix2仍未修复，1.1.8已修复  
加速渲染两个版本更新时间为2025-12-17：Accelerated Rendering 1.0.8-1.20.1-alpha和2026-05-24：Accelerated Rendering 1.0.9-1.20.1-alpha，因此范围锁定在1.1.7-hotfix到1.1.8之间  
找出修复该问题的相关commit，查出具体时间  
注意TaCZ有内部开发仓库，公开发布1.1.7-hotfix2时不一定没有该修复，需要完整排查1.1.7-hotfix到1.1.8之间可疑的commit  
E:\Software\Minecraft\temp\下有tacz-1.20.1-1.1.7-hotfix.jar、tacz-1.20.1-1.1.7-hotfix2.jar、mods/tacz-1.20.1-1.1.8-release.jar供反编译字节码校验（仅用于如果发现在1.1.7-hotfix2之前修复而1.1.7-hotfix2不包含该修复）
```

# 

我先查看 TaCZ 仓库的标签和 1.1.7-hotfix → 1.1.8 之间的提交记录。

命中几个可疑提交。先确认标签时间点，再看几个 commit 的改动内容。

1.1.7-hotfix2 实际上指向 2026-03-12 的提交，比想象中晚。我按关键字扫描整个区间的提交。

主要嫌疑集中在 AR 集成相关提交，我逐个看改动内容。

先确认 hotfix2 标签对应的实际构建点，并读取 issue #616 的原文描述。

Issue 原文确认了：AR 1.0.8 + TaCZ 1.1.7-hotfix 时瞄具内渲染手且挡住准心。继续看唯一一条评论。

关键发现：`0b03f060`（把手臂渲染迁入加速管线）**不在** hotfix2 的历史里。我确认一下两条发布线的分叉关系。

两条线确认：hotfix2 是 1.1.8 的祖先，但 `0b03f060` 是后来从 1.20.1 合并进 1.1.8 的——所以 hotfix2 确实不含它。再看一下第一人称手部/瞄具掩码相关代码的差异。

RenderHelper 的手部渲染在 1.1.8 才加入 AR 兼容调用。我确认这个方法的调用场景，并核对各版本字节码。

整个区间中只有 `0b03f060` 改动了手部/AR 渲染代码，而它恰好不在 hotfix2 里。现在反编译三个 jar 验证字节码差异。

字节码确认：hotfix 与 hotfix2 完全一致（原始 `setShaderTexture` 路径），只有 1.1.8 改成了 AR 管线调用。再确认它进入 1.1.8 发布线的合并时间与 PR 信息。

## 结论

修复该问题的提交是：

**`0b03f06077dcf41c4201b9ef657a393c11e3c849`**

- 提交信息：`Fully remove raw ar usage, move arm rendering to accelerated pipeline. (#419)`
- 作者：AR `<1516775492@qq.com>`
- 时间：**2026-01-10 20:04:50 +0800**（作者与提交时间一致，GitHub 网页合并）

它改动手部渲染和加速渲染的全部涉及文件：

|文件|改动|
|---|---|
|`compat/ar/ARCompat.java` / `ARCompatImpl.java`|新增 `setRenderingLevel()` / `resetRenderingLevel()`|
|`util/RenderHelper.java`|`renderFirstPersonArm` 移除 `RenderSystem.setShaderTexture` 原始路径，改为 AR 加速管线内渲染|
|`client/model/BedrockGunModel.java`|模板掩码相关调用从 `CoreFeature.*` 改为 `ARCompat.*`|
|`mixin/client/ar/BedrockPartMixin.java`|移除直接引用 `CoreFeature`|

## 依据

**1. 区间内唯一相关提交**  
在 `1.1.7-hotfix..1.1.8-release` 共 84 个提交中，按 `RenderHelper.java`、`compat/ar`、`client/model/functional`、`mixin/client/ar` 过滤，**只有 `0b03f060` 一个提交**触碰了手部/AR 渲染代码。

**2. 字节码校验（对应你担心的 hotfix2 漏合情况）**

- `1.1.7-hotfix` 与 `1.1.7-hotfix2` 的 `RenderHelper.class` **md5 完全相同**（`85948b2d...`），仍是原始 `RenderSystem.setShaderTexture` + 直接渲染手臂的路径。
- 两个版本的 `ARCompat.class` 都只有 `shouldAccelerate()`，**没有** `setRenderingLevel` / `resetRenderingLevel`。
- `1.1.8-release` 的 `RenderHelper.class` md5 不同，`renderFirstPersonArm` 中出现 `ARCompat.shouldAccelerate()` → `ARCompat.setRenderingLevel()` → 渲染手臂 → `ARCompat.resetRenderingLevel()`，且原始纹理绑定被移除。
- AR 本体 1.0.8 与 1.0.9 的 `CoreFeature.setRenderingLevel()` 都是同一个 `RENDERING_LEVEL` 布尔开关，说明修复依赖的是 TaCZ 侧的调用方式，而非 AR 版本变化。

**3. 发布线时间关系（为什么 hotfix2 没修）**

- `1.1.7-hotfix2` 标签指向 `1be4e921`（2026-03-12 10:51:17 +0800），它正是合并前 `1.20.1-public` 的最后一个提交，是 1.1.8 的祖先。
- `0b03f060`（1-10）只存在于内部开发分支 `1.20.1`，**不是** hotfix2 的祖先。
- 它直到合并提交 `4ce48e32`（**2026-05-06 01:00:02 +0800**，`Merge branch '1.20.1' into '1.20.1-public'`）才第一次进入公开发布线，随后 1.1.8 于 2026-05-07 23:27:24 发布。
- 结论：不是 hotfix2 漏挑某个补丁，而是该修复从未进入 1.1.7 发布线。

## 问题机制

修复前 `renderFirstPersonArm` 用 `RenderSystem.setShaderTexture` 直接绑定玩家皮肤纹理并立即渲染原版手臂。安装 AR 后，手臂几何被送入 AR 的加速缓冲，但原始 GL 状态设置不在 AR 的管理范围内；手臂在瞄具模板掩码（`BedrockGunModel` 中为 attachment 设置的 stencil 前后函数）重置之后才被绘制，因此没被剔除，出现在目镜内并遮挡准心。修复将手臂渲染纳入 AR 的渲染层级，与枪模共用同一层/模板处理，手臂才会被瞄具正确剔除。

补充：`(#419)` 在公共仓库 API 中查不到对应 PR（404），可能是内部仓库的 PR 编号，不影响提交本身的可信度。

# 

```
提交时间是否可能人为设置？目前CurseForge/Modrinth上下载的1.1.7-hotfix2反编译字节码没有这个修复，这个提交时间是否有GitHub严格保证？
不能直接认定当时已经提交，bug修复了而不发布是一个反常行为
同时需要找这个分支是否在空开仓库
需要解释GitHub内部仓库机制
```

# 

这个质疑很关键。我先用 GitHub API 查这个提交的签名验证状态、PR 是否存在，以及公开仓库的分支情况。

PR/issue 编号有意外发现：#418/419/420 在公开仓库都是 issue，不是 PR。我进一步核对签名验证、hotfix2 与开发分支的关系。

`verified_at` 显示 2026-05-05T17:00:33Z——这非常关键。我先用其他提交做对照，确认这个字段的含义。

签名验证信息非常有价值。我再确认公开仓库的编号体系和仓库可见性，完成论证。

公开编号体系对上了：#601、#645 都是公开 PR，而 #419/#423 等在 2025 年已被 issue 占用——证明那些提交来自另一个仓库。再确认分支归属和 PR 合并信息。

最后再抽查几个内部开发分支的合并提交，验证 `verified_at` 与推送时间的关系。

你的质疑是对的，但结论要修正为：**1 月 10 日这个时间是真实的、不可人为设置；但它确实直到 2026-05-05 才进入公开仓库**。两者并不矛盾。以下是取证过程。

## 1. 这个时间戳不是伪造的

`0b03f060` 是 **GitHub 生成的 squash merge 提交**，不是本地 commit 推上来的：

```
author:    AR <1516775492@qq.com>   2026-01-10T12:04:50Z
committer: GitHub <noreply@github.com> 2026-01-10T12:04:50Z
verification: verified: true, reason: "valid"
signature: GitHub web-flow PGP 签名
payload:  tree ... / parent 5ef80c14... / author ... 1768046690 +0800 / committer GitHub ... 1768046690 +0800
```

关键点：**签名 payload 里包含 committer 时间 1768046690（2026-01-10 12:04:50Z）**，签名由 GitHub 的 web-flow 私钥签发。GitHub 对 squash merge 自行生成 author/committer 时间——用公开 PR 即可对照验证：

|公开 PR|PR 创建时间|合并时间|squash 提交时间|
|---|---|---|---|
|#645 安全修复|2026-02-23|2026-02-28T08:13:11Z|`28f196fd` = 2026-02-28T08:13:11Z|
|#601 Crowdin|2026-01-01|2026-05-07T15:25:58Z|`27b2eaf0` = 2026-05-07T15:25:58Z|

提交时间 = GitHub 服务器执行合并的时间，用户无法指定。所以 **1 月 10 日 20:04:50 (+0800) 确实是 GitHub 在某个仓库执行 squash merge 的时间**。

一般规则也要说清：

- 普通 `git push` 的提交，author/committer 时间完全由提交者本地设置（`GIT_AUTHOR_DATE` / `GIT_COMMITTER_DATE`），GitHub **不校验、不改写**，所以“提交时间”通常是不可信的。
- 只有 GitHub 自己生成的提交（网页编辑、squash/rebase merge）才有服务器时间 + web-flow 签名。
- 这个提交属于后者，所以时间可信。

## 2. 但它在 1 月 10 日进入的是**内部仓库**，不是公开仓库

GitHub API 对每个提交返回 `verified_at`（签名在该仓库被验证的时间）。对照结果非常一致：

|提交|提交时间|性质|verified_at|
|---|---|---|---|
|`0b03f060` (#419)|2026-01-10|内部 squash|**2026-05-05T17:00:33Z**|
|`b93f79ef` (#420)|2026-01-17|内部 squash|**2026-05-05T17:00:33Z**|
|`345479cb` (#423)|2026-03-16|内部 squash|**2026-05-05T17:00:33Z**|
|`9b9b3305` (#425)|2026-03-24|内部 squash|**2026-05-05T17:00:33Z**|
|`28f196fd` (#645)|2026-02-28|公开 PR 合并|2026-02-28T08:13:12Z（合并后 1 秒）|
|`27b2eaf0` (#601)|2026-05-07|公开 PR 合并|2026-05-07T15:26:05Z（合并后 7 秒）|

四个相隔两个多月的内部提交，`verified_at` 精确到**同一秒** `17:00:33Z`，距离合并提交 `4ce48e32`（2026-05-05T17:00:02Z，`Merge branch '1.20.1' into '1.20.1-public'`）仅 31 秒。这说明：这批提交对象是在那一刻被**一次性推入公开仓库**的，GitHub 随后批量验证签名。

也就是说：

- **提交对象创建时间**：2026-01-10（内部仓库，GitHub 服务器生成）。
- **进入公开仓库时间**：2026-05-05T17:00:33Z（≈ 2026-05-06 01:00 +0800）。
- 你下载的 hotfix2 jar 不含它，与公开仓库在 3 月 12 日时确实没有这个提交完全吻合。

## 3. “修了却不发布”在本项目不反常

`1.1.7-hotfix2` 的 first-parent 历史只有：

```
1be4e921 修正BEWLR缓存问题           2026-03-12
28f196fd 安全修复 (#645)              2026-02-28
bd104cfe 版本号 -> 1.1.7-hotfix       2025-12-27
```

即 **hotfix2 = 1.1.7-hotfix + 2 个定点补丁**，它从来不是开发分支的同步版本。这是“发行线冻结 + 只挑紧急修复”的模式，不是漏合。开发分支上的全部工作（包括 1 月 10 日的修复）按发布节奏积压到 5 月 6–7 日才合并进发行线，随 1.1.8 发布。修复在内部躺了四个月，从流程上看是发行节奏问题，不是“假时间”。

## 4. 分支是否在公开仓库

公开仓库当前分支只有：

```
1.18.2  1.19.2  1.20.1  1.21.1  l10n_1.20.1
```

- `1.20.1-public`：**404，不存在**（`1.20.1-1.1.8` 同样不存在）。
- 公开的 `1.20.1` 是**发行线**：hotfix2 的 `1be4e921` 就是它 5 月 6 日合并前的 tip。
- 合并信息里的 `1.20.1-public`、开发分支 `1.20.1` 都在内部仓库中；公开仓库里的同名 `1.20.1` 是发行线，名字相同但角色不同。

**内部仓库存在的硬证据是 PR 编号**：GitHub 每个仓库的 issue/PR 共用一条独立编号序列，且不复用。

- 公开仓库 `#419` 是 2025-03-18 的 issue，`#420/#423/#425/#428/#431` 也都是 2025 年的 issue。
- 所以 2026 年 1 月的提交不可能对应公开仓库的 PR `#419`。
- 同理 `#601`（Crowdin）、`#645`（安全修复）确实是公开 PR，编号与合并提交对得上。
- 组织 `MCModderAnchor` 的公开仓库列表里也没有第二个 TACZ 开发仓库 → 开发仓库是**私有仓库**。

## 5. GitHub 内部仓库机制

- **私有仓库**对未授权 API 一律返回 404；其 PR、commit、branch 都不会出现在公开仓库里。
- **编号是按仓库独立的**：内部仓库有自己的 PR 序列（#419、#420…），与公开仓库（#601、#645…）互不相干。这就是 `(#419)` 在公开仓库“查无此号”的原因。
- **push 是对象复制**：把内部分支推到公开仓库时，commit 对象（树、父提交、作者/提交者、时间、消息、GitHub 签名）原样复制，哈希不变；GitHub 收到后重新验证签名并记录 `verified_at`。所以“旧时间戳 + 新到达时间”是私有开发 + 定期同步的正常产物。
- **分支只是引用**：合并后可以删除，公开仓库看不到 `1.20.1-public`，但它的合并提交仍留在公开历史里。
- **时间戳不保证**：GitHub 不会因为提交时间早于当前时间就拒收，也不会改写。只有 GitHub 自己创建的提交才有可信的服务器时间和签名；普通推送的提交时间仅代表提交者自述。

## 结论修正

- 修复提交：`0b03f060`，GitHub 于 **2026-01-10 20:04:50 (+0800)** 在内部仓库生成，时间真实、非人为设置（有 GitHub web-flow 签名）。
- 进入公开仓库：**2026-05-05 17:00:33Z**（随 `4ce48e32` 开发线同步）。
- 1.1.7-hotfix2 是 1.1.7 发行线 + 2 个补丁，因此必然不含该修复，与你反编译的结果一致。
- 唯一无法从公开侧直接证明的是内部仓库的具体仓库名/URL（私有仓库不可见），但 PR 编号冲突与批量 `verified_at` 已经足以证明它存在且该提交来自它。

# 

```
需要把你刚才找证据的经验和方法论都在对话里说明
并且还要给出：
- 哪些信息是GitHub/CurseForge/Modrinth保证的可验证+后人可核验的时间节点
- commit信息是否可人为修改，权威最早能保证在什么日期前存在（例如GitHub生成的时间）
- 提交里带上的Issue/PR号是否可修改，不管是否指向内部仓库的Issue号或事后临时修改commit信息以篡改Issue号规避检查
```

# 

我先补一组 Modrinth 公开 API 的实际数据，用来把“第三方平台可核验时间”这一节落到具体字段上。

# 一、这次取证用的方法论（可复用）

## 1. 不信任文本，先锁定代码

提交信息里的“修复”“手部”等词没有证明力，先按**路径**过滤出真正改动子系统的提交：

```bash
git log --date=iso --pretty="%h | %ad | %s" A..B -- <相关路径>
```

本次用 `RenderHelper.java`、`compat/ar`、`client/model/functional`、`mixin/client/ar` 过滤，区间 84 个提交里只有 `0b03f060` 命中。

## 2. 用版本祖先关系回答“某版本里有没有”

```bash
git merge-base --is-ancestor <sha> <tag>      # 是否在标签历史内
git log --first-parent --oneline <tag>        # 发行线实际由哪些提交构成
git rev-list --ancestry-path --merges <sha>..<tag>
```

这一步发现两件关键事实：

- `0b03f060` **不是** `1.1.7-hotfix2` 的祖先；
- `1.1.7-hotfix2` 的 first-parent 只有“1.1.7-hotfix + 安全修复 + BEWLR 修复”三个提交，它根本不是开发分支的同步版本。

## 3. 字节码是最终事实来源，但先校验文件身份

先用平台公布的哈希确认 jar 就是官方文件，再反编译：

```bash
sha1sum tacz-1.20.1-1.1.7-hotfix2.jar
# Modrinth API: files[0].hashes.sha1
unzip -p <jar> com/tacz/guns/util/RenderHelper.class > /tmp/R.class
javap -p -c /tmp/R.class
```

本次三个 jar 的 SHA1 与 Modrinth 完全一致：

|版本|SHA1|Modrinth 发布时间 (UTC)|
|---|---|---|
|1.1.7-hotfix|`7d4f578a…`|2026-01-01T09:15:14Z|
|1.1.7-hotfix2|`cb84817b…`|2026-03-12T03:03:27Z|
|1.1.8|`ebf489b8…`|2026-05-08T01:24:16Z|

所以“hotfix/hotfix2 的 `RenderHelper.class` md5 相同、1.1.8 才有 AR 管线调用”这个结论，直接对应官方发布字节。

## 4. 搞清时间戳来自哪一层

Git 提交里有两个时间（author date、committer date），默认都来自**提交者本机**。只有 GitHub 自己生成的提交才有服务器时间。用 API 读签名验证信息：

```
GET /repos/{owner}/{repo}/git/commits/{full_sha}
→ verification: { verified, reason, signature, payload, verified_at }
```

`payload` 是被签名的原始提交对象，里面包含树、父提交、作者/提交者、**时间戳和提交信息**。

## 5. 用“对照实验”校准 API 字段含义

不要假设 `verified_at` 是什么，找已知来源的提交做对照：

- 公开 PR 合并生成的提交（#645、#601）：`verified_at` 与合并时间只差 1–7 秒；
- 内部创建后推送进来的提交（`bd104cfe`、`0b03f060`、`b93f79ef`、`345479cb`、`9b9b3305`）：多个相隔数周的提交在公开仓库里 `verified_at` 精确到同一秒。

结论：对“外部创建、后来推送”的提交，`verified_at` 记录的是它**进入该仓库并被验证**的时间。

## 6. 用第三方平台做独立锚点

- Modrinth 公开 API：`date_published` + 文件 SHA1，无需鉴权，任何人可复查；
- CurseForge：文件上传时间 + 哈希（API 需要 key，网页可看）；
- 两者都是服务器记录，能证明“某字节内容在某时刻已公开”。

本次 `bd104cfe`（1.1.7-hotfix 版本号提交）的 `verified_at` = 2026-01-01T09:08:11Z，Modrinth 发布 1.1.7-hotfix 于 09:15:14Z，相隔 7 分钟——强烈印证“提交进入公开仓库 → 立即构建发布”的流程，也印证 `verified_at` 的含义。

## 7. 交叉验证，拒绝单一证据

最终结论同时满足：代码差异（git diff）→ 字节码（javap）→ 祖先关系（merge-base）→ 仓库归属（编号冲突）→ 到达时间（verified_at）→ 发布内容（平台哈希）。任何一环单独都不够。

---

# 二、哪些时间是“平台保证”的，哪些不是

## Git / GitHub

|信息|谁生成|可否伪造|证明力|
|---|---|---|---|
|author date|提交者本机|可以（`GIT_AUTHOR_DATE`）|仅自述|
|committer date（普通 push）|提交者本机|可以（`GIT_COMMITTER_DATE`）|仅自述|
|GitHub 生成的提交（网页编辑、squash/rebase merge）|GitHub 服务器|不可（需 GitHub 私钥签名）|证明“GitHub 在 T 时刻创建了它”|
|`verification.payload`|GitHub 签名覆盖|改任何字节都会换哈希、签名失效|提交内容（含信息、时间）的完整性|
|`verification.verified_at`|GitHub 服务器记录|用户不可设置|该仓库**验证签名**的时间；对外部推入的提交≈到达时间（需对照校准）|
|PR `created_at` / `merged_at` / `merge_commit_sha`|GitHub 服务器|不可编辑|合并事件的服务端时间与对应提交|
|Release `created_at` / `published_at`|GitHub 服务器|不可编辑|发布事件时间|
|标签时间（annotated tag）|打标签者本机|可以|不可信（本次 tag 还是 lightweight，根本没有时间字段）|
|分支列表|当前引用|删除后不可见|只能证明“现在存在”，不能证明“从未存在”|
|Events API push 事件|GitHub 服务器|不可|最可靠，但只保留约 90 天|

## CurseForge / Modrinth

|信息|生成方|说明|
|---|---|---|
|Modrinth `date_published`|服务器|版本公开时间，API 无需鉴权|
|Modrinth `files[].hashes.sha1/sha512`|服务器|锁定具体字节内容|
|CurseForge `fileDate` / 上传时间|服务器|文件公开时间（API v1 需 key，网页可核验）|
|CurseForge / Modrinth 文件哈希|服务器|可核对本地 jar 是否就是官方文件|

注意：平台时间证明的是“**这份字节内容在 T 时刻已经公开**”，不证明作者何时写的代码。文件可以删除后重新上传，所以复查时要同时记录“日期 + 哈希”。

## 其他后人可核验的独立锚点

- **GH Archive / BigQuery `githubarchive`**：保存公开仓库的 PushEvent，可按 SHA 查首次推送时间，独立于 GitHub 当前状态；
- **Software Heritage**：归档公开 VCS 历史并带时间戳；
- **Internet Archive / Wayback**：提交页、release 页快照；
- **Fork / 镜像**：即使原仓库改写历史，旧对象常仍存在于 fork 中。

---

# 三、commit 信息能否人为修改？权威时间下界/上界

## 可以改的层面

- **创建时**：author/committer 姓名、邮箱、日期、提交信息全部可控。写什么 Issue 号都可以，GitHub 不做校验。
- **GitHub 合并时**：squash merge 对话框允许编辑提交标题和正文，包括 GitHub 默认追加的 `(#PR号)`。所以“编号是 GitHub 自动加的”不等于“编号不可改”。

## 不能改的层面

- 提交对象 = tree + parents + author + committer + message 的哈希。**改任何一个字节，哈希就变**，等于产生一个全新提交。
- GitHub 没有“编辑已推送提交信息”的功能。唯一途径是本地 amend/rebase 后 **force-push**，历史被替换成新哈希。
- 旧对象不会立刻消失：标签、PR 引用、fork、缓存、归档都可能保留旧版本。因此“事后篡改”会留下哈希不一致的证据——前提是有人在篡改前记录过旧哈希。

## 本次提交的权威时间界

- **创建上界（证明“至少在何时已存在”）**：GitHub web-flow PGP 签名 payload 中的时间 **2026-01-10T12:04:50Z**。签名由 GitHub 私钥生成，用户无法让 GitHub 为任意时间签名；对照公开 PR 也证实 squash 提交时间 = GitHub 合并时刻。
- **进入公开仓库的下界（证明“到此时已在公开仓库”）**：`verified_at` = **2026-05-05T17:00:33Z**，与合并提交 `4ce48e32`（17:00:02Z）仅差 31 秒；同批提交 `b93f79ef`(1/17)、`345479cb`(3/16)、`9b9b3305`(3/24) 全部是同一秒。
- **公开发布的下界**：Modrinth 1.1.8 于 **2026-05-08T01:24:16Z** 发布，文件 SHA1 与本地 jar 一致，且字节码含修复；hotfix2 于 2026-03-12T03:03:27Z 发布，字节码不含修复。

严格来说：

- 上述都是“**存在/公开的上界**”（到某时刻已经存在）；
- “**在某时刻之前不存在**”通常无法从仓库本身证明，只能通过祖先关系证明“不在某个标签/分支的历史里”，以及通过发布物证明“某个构建没有包含它”。
- 代码内容本身可能在更早的时间存在于作者本地，这一点任何平台都无法证明。

---

# 四、提交里的 Issue/PR 号是否可信、能否被篡改

## 关键事实

1. **裸 `(#N)` 只是文本**，不是跨仓库引用。GitHub 不会验证它是否存在、指向谁。在公开仓库页面上，它会按**本仓库**的编号渲染成链接，可能指向完全无关的公开 issue。
2. **squash merge 默认追加的 `(#N)` 是该仓库内真实 PR 编号**，但合并者可以在合并对话框里编辑掉或改写它。因此它“通常可信”，但不是硬保证。
3. 这个编号在本次提交里**位于签名 payload 内**——说明它是 GitHub 在 2026-01-10 签名时提交信息的一部分，**不是事后改的**；但无法仅凭它证明内部仓库确实存在 #419 这个 PR。

## 本项目如何判断编号指向内部仓库

GitHub 每个仓库的 issue/PR 共用一条编号序列且永不复用。实测公开仓库：

- `#418`、`#419`、`#420`、`#423`、`#425`、`#428`、`#431` 全部是 **2025 年的 issue**；
- `#601`（Crowdin）、`#645`（安全修复）是 **2026 年的公开 PR**，且其 `merge_commit_sha` 与提交对得上。

所以 2026 年 1 月的提交后缀 `(#419)` **不可能**指向公开仓库（该编号 2025 年已被占用），只能来自另一个仓库。组织公开仓库列表中也没有第二个开发仓库，故推断为私有仓库。

## “事后修改编号规避检查”是否可行

- **不能就地修改**。改动会改变提交哈希；我们记录的是 `0b03f06077dc…`，一旦对方改写，该哈希在分支上就不存在了。
- 若对方 force-push 并删除旧分支：记录了旧哈希/旧 payload 的人可以立刻发现不一致；但**如果从没有人记录过旧版本，就无法察觉**——这是根本限制。
- 防御手段：把 `(哈希, verification.payload, PR 号, 发布时间, 文件哈希)` 存到外部（文档、issue、镜像）。payload 里包含签名时的完整提交信息，可作为“当时文本”的存证。
- 另外，即便编号被改，本次结论也不只依赖它：真正的判据是“公开编号冲突 + GitHub 生成签名 + 字节码差异 + 到达时间”。

---

# 五、本次时间线的可核验数据汇总

|UTC 时间|事件|证据来源|
|---|---|---|
|2025-12-27T06:56:03Z|`bd104cfe`（1.1.7-hotfix 版本号）创建|GitHub 签名 payload（内部仓库）|
|2026-01-01T09:08:11Z|该提交在**公开仓库**被验证|`verified_at`|
|2026-01-01T09:15:14Z|Modrinth 发布 1.1.7-hotfix（SHA1 `7d4f578a…`）|Modrinth API|
|2026-01-10T12:04:50Z|`0b03f060` 由 GitHub 创建（修复提交）|签名 payload|
|2026-03-12T02:51:17Z|`1be4e921`（hotfix2 版本）|git 提交（无签名）|
|2026-03-12T03:03:27Z|Modrinth 发布 1.1.7-hotfix2（SHA1 `cb84817b…`，不含修复）|Modrinth API + javap|
|2026-05-05T17:00:02Z|`4ce48e32` 合并开发线进发行线|git 提交|
|2026-05-05T17:00:33Z|`0b03f060` 等在公开仓库被验证（批量到达）|`verified_at`|
|2026-05-08T01:24:16Z|Modrinth 发布 1.1.8（SHA1 `ebf489b8…`，含修复）|Modrinth API + javap|

**结论**：1 月 10 日是 GitHub 服务器生成的真实创建时间，不是人为设置；但它属于内部仓库。修复直到 2026-05-05 才随开发线同步进入公开仓库，1.1.8 才发布。hotfix2 是冻结的 1.1.7 线加两个补丁，因此不含该修复——与反编译结果完全一致。

**边界声明**：内部仓库本身不可见，其存在是由“公开编号冲突 + 私有可见性 + 批量到达时间”推断的，无法给出仓库 URL；任何“提交时间”结论只在其平台保证的层级内成立（GitHub 生成的用签名时间，推送的用 `verified_at`/发布记录，本地提交只能作参考）。

# 

```
对于CGC开发的提交，直接commit到core1.20.1分支而没有走PR的，是否即使后续加了tag再Github Release创建发布，也只剩下CurseForge/Modrinth时间+哈希+反编译字节码比对来检查代码时间上界？
```

# 

先看一下 CGC 仓库的实际发布方式（标签类型、签名、CI、Release），再给出针对性结论。

# 结论先说

**不是。** 即使提交完全不经过 PR，GitHub 侧仍然有几类**服务器端**时间锚点，其中 GitHub Release 本身就等价于 CF/Modrinth：发布时间 + 资产哈希 + 可下载字节。但它们证明的都是“**代码在 T 时刻已经公开/被构建**”，而不是“代码在 T 时刻被编写”。CGC 当前的状态（无 PR、无签名、无 CI）决定了提交对象内部没有任何 GitHub 可信时间。

先看 CGC 实测情况：

|项目|现状|影响|
|---|---|---|
|提交签名|全部 `%G? = N`（未签名）|没有 GitHub 签名时间，提交内时间只能自述|
|合并方式|直接 push 到 `core1.20.1`|没有 GitHub 生成的 squash 提交|
|标签|annotated tag（`objecttype: tag`）|tagger 时间在本地生成，可伪造；lightweight tag 则连时间字段都没有|
|CI|无 `.github/workflows`|没有服务器端构建 run 时间|
|GitHub Release|有，且上传了自构建 jar|`published_at`、资产 `created_at`、sha256 `digest` 均为服务器记录|
|PushEvent|公开、可查询|90 天内 API 可查，历史在 GH Archive/BigQuery|
|仓库|public，默认分支 `core1.20.1`，创建于 2026-03-08|公开事件归档有效|

---

# 一、可选的时间锚点全景

|锚点|生成方|证明什么|证明不了什么|失效风险|
|---|---|---|---|---|
|Git author/committer date|提交者本机|只是自述|任何人可改|无|
|annotated tag 的 tagger date|打标签者本机|只是自述|可伪造|无|
|**GitHub Release `published_at`**|GitHub 服务器|Release 在 T 时刻已发布|提交何时 push、tag 何时指向它|删除重建会重置|
|**Release 资产 `created_at` + `digest`**|GitHub 服务器|这份字节在 T 时刻已公开，且哈希被服务器记录|内容是否由该提交构建|资产可删除/重传，`created_at` 重置|
|**PushEvent `created_at`（Events API）**|GitHub 服务器|该 SHA 在 T 时刻已被公开推送|90 天后 API 不再返回|窗口短|
|**GH Archive / BigQuery PushEvent**|GitHub 事件流，第三方归档|同上，但长期可查|私有时期的事件不存在|依赖归档覆盖|
|签名提交 + `verification.verified_at`|GitHub 服务器验证|GitHub 在 T 时刻已验证该签名|签名本身的创建时间仍由签名者控制|仅签名提交有|
|Fork `created_at`|GitHub 服务器|该提交在 T 时刻已存在于公开历史|只覆盖被 fork 的时点|无人 fork 则无|
|GitHub Actions run `created_at`|GitHub 服务器|某次构建在 T 时刻发生|无 CI 则无|日志/产物有保留期|
|Software Heritage / Wayback|第三方|某时刻的公开快照|非实时|抓取覆盖不全|
|CurseForge / Modrinth 发布时间 + 哈希|平台服务器|构建产物在 T 时刻已公开|同上，构建 ≠ 提交|可删除重传|

关键补充：

- **GH Archive / BigQuery 是直推提交最关键的“提交级”锚点**。它记录的是 `PushEvent`（含 `head`、提交列表、服务器接收时间），不依赖 PR、tag 或 Release。Events API 只保留约 90 天，但 `githubarchive` 数据集长期保存公开事件，后人可用 BigQuery 按 SHA 查询首次推送时间。这是目前唯一能把锚点从“发布”提前到“推送”的免费公开手段。
- **GitHub Release 的源码 zip/tar 不可靠**：GitHub 动态生成，历史上压缩实现变更过，哈希不稳定。要作为证据必须**自己上传 jar 并记录 `digest`**——CGC 已经这样做了。
- **Release/tag 的关系要谨慎**：tag 是可变引用，可以移动或删除；Release 绑定的是 tag 名。`published_at` 证明“发布事件”，不自动证明“tag 当时指向这个提交”。复查时应同时记录 `git rev-parse <tag>^{commit}` 与资产 digest。
- **CGC 的 tag 时间是本地时间**：例如 `26.12.40` 的 tag 对象时间 2026-12-02 18:25:41 +0800 由打标签者本机写入，不是 GitHub 记录；而 Release `published_at` = 2026-12-02T11:03:32Z、资产 `created_at` = 10:37–10:45Z、`digest = sha256:95314f…` 才是服务器数据。

---

# 二、四个时间要分清

|时间|能否权威证明|可用锚点|
|---|---|---|
|代码**编写**时间|不能|无（本地 reflog 不可公开核验）|
|提交**创建**时间|仅当 GitHub 生成或签名时部分可证|web-flow 签名 payload；本地签名的时间仍不可信|
|提交**公开推送**时间|能|PushEvent（Events API / GH Archive）|
|代码**构建/发布**时间|能|Release 资产时间+digest；CF/MR 时间+哈希；CI run 时间|

所以对“某段代码在 T 之前已存在”的检查，实际能得到的是两个不同层级的结论：

1. **构建内容上界**：CF/MR/GitHub Release 的 T + 哈希 + 反编译 → 该字节内容在 T 已公开。CGC 的 Release 资产与 CF/MR 等价。
2. **提交公开上界**：GH Archive 的 PushEvent 时间 → 该提交在 T 已公开。这比发布锚点更早、更精确，但需要事件被归档。
3. **编写时间**：任何平台都无法证明。

反过来，“代码在 T 之前**不存在**”通常也无法证明：只能证明它不在某些标签的历史里（祖先关系），或不在某些旧构建里（反编译）。仓库里可能存在未发布分支或本地未提交状态。

---

# 三、对 CGC 的直接回答

**如果只依赖 tag + GitHub Release，且不传资产**：是的，GitHub 只给你 `published_at` 这个服务器时间，代码内容与时间的绑定还得靠 CF/MR 哈希或反编译——而且 Release 的源码包哈希不稳定，不能当证据。

**但 CGC 已经上传自构建 jar 到 Release**，所以实际上有：

- GitHub Release 的 `published_at`（服务器时间）
- 资产的 `created_at`（服务器时间）+ `sha256 digest`（服务器计算）
- 加上 CF/MR 的发布时间 + 文件哈希
- 加上公开 PushEvent（90 天内 API，历史在 GH Archive）

这四条互相独立，已经足够把“这段字节在何时公开”钉住。缺的只是“提交在何时 push”之外的**提交内部**可信时间——那需要 PR（squash）或签名。

---

# 四、如果要补强（按成本从低到高）

1. **自己开 PR 再 squash merge**（哪怕单人开发）
    
    - GitHub 生成签名提交：`committer=GitHub <noreply@github.com>`，PGP payload 内含提交信息与时间。
    - 这是成本最低、最强的方式：提交对象自带服务器时间，且时间在签名内，无法事后改而不换哈希。
2. **开启提交签名（GPG/SSH）**
    
    - 能防内容篡改，GitHub 会记录 `verified_at`（服务器端）。
    - 注意：签名里的时间仍由本地时钟决定，不能当作创作时间；只有 GitHub 的验证记录是服务器侧证据。
3. **加一个 tag 触发的 GitHub Actions**
    
    - `run.created_at` 是服务器时间；构建产物可作为 Release 资产上传，天然带 digest。
    - 即使以后想复查“某个 tag 当时构建了什么”，也有服务器端记录。
4. **继续现在的 Release + CF/MR 双发布**，并把 API 返回（`published_at`、`digest`、`tag → commit`）记录到外部（文档、issue、镜像）。
    
5. **可选的外部锚**：Software Heritage 抓取、OpenTimestamps 对提交哈希做时间戳、推送到 GitLab/Codeberg 镜像。
    

---

# 五、一句话总结

对直推、无 PR、无签名、无 CI 的 CGC 提交：

- **不是只剩** CF/MR + 哈希 + 反编译——GitHub Release 资产（服务器时间 + sha256）和公开 PushEvent 归档同样是可核验锚点；
- 但所有锚点只能证明**公开/构建时间**，不能证明**编写时间**；
- 目前最薄弱的一环是“提交创建时间”：本地提交时间可伪造，tag 时间也可伪造。若希望提交本身带可信时间，唯一的低成本解法是走一次 PR squash merge，或引入 CI/签名。
