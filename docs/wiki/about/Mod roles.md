[English](#English)

# 模组岗位
> wiki 版本：`26.12.42`.4

用途：
- 介绍模组岗位组成部分
- 辅助生产者做分工规划
- 让非技术人员大致了解各岗位事务

### 符号定义

用现实工作区俯视视角直观查看：
- 每个岗位可能有多人参与、Agent 辅助
- 同一事务可能跨岗位综合应用

> |📁主要工作内容集合|
> |---|
> |————————|
> |🖥️主要使用场景（对应正下方角色）|
> |🧑‍🔧角色（按执行顺序、重要程度降序排序）|

| |角色|职责|
|---|---|---|
|🧑‍⚖️|用户|调度事务、关键决策|
|👨‍🔬|能工智人（领域专家）|提供专项技术支持|
|🧑‍🔧|码农|常规代码开发|
|👷|码农（机械劳动）|处理繁杂事务、打螺丝|
|🧑‍💻|技术文案|编写用户文档|
|🧑‍🏫|教学岗|教授生产技能、使用流程|
|🤖|Agent|探索研究、自动化事务处理|
> - ⚖️用户的决策是必要的，跟 Agent 搏斗也是必要的🤺
> - 🤼不同岗位间的左右脑互搏是需要公开讨论的

| |场景|描述|
|---|---|---|
|🖥️|工作设备|负责生产|
|⌨️|键盘|使用、提示词文档|
|🐞|Bug|遇到或排查问题|
|📜|读用户文档|学习使用说明|
|🪄|许愿|尝试许愿解决问题|

| |工作内容|职责|
|---|---|---|
|⚖️|决策拍板|批准方案|
|⚒️|制度改革|重构项目制度|
|🪚|优化|砍掉冗余流程|
|📁|开发目录|参与项目开发|
|📄|开发文档|参与开发文档|
|📜|用户文档|参与用户文档|
|📊|数据包|制作数据包|
|🖼️|资源包|制作资源包|
|📦|整合包|制作整合包|

## 生产者

> 正如 _《人月神话》_ 早就说过的，增加人手不一定更好

### 核心开发

#### 开发调度岗

|⚖️⚒️🪚📁📄📜|
|---|
|————————|
|🖥️🖥️🖥️⌨️|
|🧑‍⚖️🧑‍🔧👷🤔|

- 📁📄决策依据
- 🧑‍🔧👷🤔提出改进建议
- ⚒️规划开发方式，安排开发计划
- 🪚砍掉无用流程
- 🧑‍⚖️决策拍板

##### 版本发布岗

- 🧑‍⚖️计划版本发布，确定版本号
- 👷编写更新日志

#### 开发岗

|📁📄|
|---|
|————————|
|🖥️🖥️🖥️|
|🧑‍🔧🤖👷|

##### 模组系统设计
> [岗位 wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-system-design)

- 🧑‍🔧模组架构设计
- 🤖批量重构

##### 功能设计
> [岗位 wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Feature-design)

- 🧑‍🔧功能开发
- 🤖辅助功能开发
- 👷功能开发

##### 跨版本维护
> [岗位 wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Cross-version-maintenance)

- 🧑‍🔧移植复杂度分析
- 🤖移植研究、移植实现
- 👷移植操作

##### 模组兼容
> [岗位 wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-compatibility)

- 🧑‍🔧兼容分析
- 🤖兼容研究、兼容实现
- 👷搭建外置兼容模组

##### 技术债扫地僧

|📁📄📜|
|---|
|————————|
|🐒💩⚖️🖥️🖥️💩|
|🧑‍🦱🧑‍🦲🧑‍⚖️🧑‍🔧👷🤖|

- 🧑‍🦱🧑‍🦲破译密码
- 🧑‍⚖️项目设计取舍
- 🧑‍🔧重构设计、向后兼容设计
- 👷🤖兼容实现

##### 旧项目迁移岗
> [岗位 wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Legacy-project-migration-role)

|⚒️🪚📁📄📜|
|---|
|————————|
|⚖️⌨️🖥️|
|🧑‍⚖️🧑‍🔧🤖|

- 🧑‍⚖️项目迁移取舍
- 🧑‍🔧迁移功能说明
- 🤖批量重构

##### 美术

|📄🖼️|
|---|
|————————|
|🖥️🖥️|
| |

#### 渲染岗

|📁📄|
|---|
|————————|
|🖥️⌨️🖥️🖥️🐞|
|🧑‍⚖️🧑‍🔧🤖👨‍🔬👷|

##### 渲染开发岗

- 🧑‍⚖️审核架构调整
- 🧑‍🔧渲染功能设计
- 🤖👨‍🔬渲染功能研究、渲染功能实现
- 👷测试渲染功能

##### 渲染优化岗

- 🧑‍⚖️审核架构调整
- 🧑‍🔧渲染优化方案分析、渲染异常排查
- 🤖👨‍🔬渲染优化方案研究、渲染优化实现
- 👷渲染性能基准测试、渲染异常排查

#### 测试岗

|📁📄|
|---|
|————————|
|⌨️🖥️|
|👷🤖|

##### 功能测试岗
> [岗位 wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Functional-testing-role)

- 👷测试功能是否正常、问题排查
- 🤖添加测试探针、分析测试日志

##### 性能优化岗

|📁📄|
|---|
|————————|
|⌨️🖥️|
|🧑‍🔧🤖|

- 🧑‍🔧性能基准测试、问题排查
- 🤖优化方案研究、优化实现

### 用户文档

#### Wiki岗
> [岗位 wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Wiki-role)

|📄📜|
|---|
|————————|
|⌨️⌨️🖥️|
|🧑‍💻🤖🧑‍🏫|

- 🧑‍💻编写 Wiki
- 🤖辅助编写 Wiki

#### 教学岗

|📄📜|
|---|
|————————|
|🖥️🖥️|
|🧑‍🏫🤖|

- 🧑‍🏫研究 Wiki、制作 Wiki 学习资料
- 🤖辅助研究 Wiki、辅助制作 Wiki 学习资料

### 社区贡献者

#### 项目贡献者

|📁📄📜|
|---|
|————————|
|🖥️🖥️⌨️🪄🐞⌨️⌨️|
|🧑‍🔧🤖😋🤔😫🤬😵‍💫|

#### 美术创作者

|📊🖼️|
|---|
|————————|
|🖥️🐞📜🖥️|
|🧑‍🎨😫😵‍💫🤖|

#### 整合包作者

|🌐📄📜📊🖼️📦|
|---|
|————————|
|🖥️🐞👀🖥️|
|🧑‍🎨😫🧑‍🦲🧑‍⚕️|

## 消费者

### 服务器

#### 运维人员

|🌐📄📜📦|
|---|
|————————|
|🪪🛡️🖥️|
|🧑‍💼🧑‍💼🧑‍💼|

### 客户端

#### 玩家

|🌐📦🔮|
|---|
|————————|
|⌨️🐞⌨️🪄⌨️🧠|
|😋😫🤬🤔😵‍💫🤪|

# English
> wiki version: `26.12.42`.4

Purpose:
- Introduce the components of mod roles
- Help producers plan division of labor
- Give non-technical readers a rough picture of what each role does

### Symbol definitions

Viewed intuitively as a top-down look at a real-world workspace:
- Each role may involve multiple people, assisted by agents
- A single task may span multiple roles

> |📁Main work content set|
> |---|
> |————————|
> |🖥️Main usage scenario (corresponds to the role directly below)|
> |🧑‍🔧Role (sorted by execution order and importance, descending)|

| |Role|Responsibility|
|---|---|---|
|🧑‍⚖️|User|Dispatch affairs, make key decisions|
|👨‍🔬|Artisanal Intelligence (domain expert)|Provide specialized technical support|
|🧑‍🔧|Code monkey|Routine code development|
|👷|Code monkey (grunt work)|Handle tedious chores, turn screws|
|🧑‍💻|Technical writer|Write user documentation|
|🧑‍🏫|Teacher|Teach production skills and usage workflows|
|🤖|Agent|Explore and research, automate task handling|
> - ⚖️ User decisions are necessary, and wrestling with the Agent is necessary too🤺
> - 🤼 Left-brain-versus-right-brain struggles between roles need open discussion

| |Scenario|Description|
|---|---|---|
|🖥️|Work device|Responsible for production|
|⌨️|Keyboard|Usage and prompt documentation|
|🐞|Bug|Encountering or troubleshooting problems|
|📜|Reading user docs|Learning the usage instructions|
|🪄|Wishing|Trying to wish problems away|

| |Work content|Responsibility|
|---|---|---|
|⚖️|Final decision|Approve plans|
|⚒️|System reform|Restructure project systems|
|🪚|Optimization|Cut redundant processes|
|📁|Source code|Contribute to project development|
|📄|Dev docs|Contribute to developer documentation|
|📜|User docs|Contribute to user documentation|
|📊|Data pack|Create data packs|
|🖼️|Resource pack|Create resource packs|
|📦|Modpack|Create modpacks|

## Producers

> As _The Mythical Man-Month_ noted long ago, adding more people isn't always better

### Core development

#### Development coordination

|⚖️⚒️🪚📁📄📜|
|---|
|————————|
|🖥️🖥️🖥️⌨️|
|🧑‍⚖️🧑‍🔧👷🤔|

- 📁📄 Decision basis
- 🧑‍🔧👷🤔 Propose improvements
- ⚒️ Plan development approach and schedule development plans
- 🪚 Cut useless processes
- 🧑‍⚖️ Make final decisions

##### Release role

- 🧑‍⚖️ Plan version releases and determine version numbers
- 👷 Write changelogs

#### Development role

|📁📄|
|---|
|————————|
|🖥️🖥️🖥️|
|🧑‍🔧🤖👷|

##### Mod system design
> [Role wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-system-design#English)

- 🧑‍🔧 Mod architecture design
- 🤖 Batch refactoring

##### Feature design
> [Role wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Feature-design#English)

- 🧑‍🔧 Feature development
- 🤖 Assist feature development
- 👷 Feature development

##### Cross-version maintenance
> [Role wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Cross-version-maintenance#English)

- 🧑‍🔧 Porting complexity analysis
- 🤖 Porting research, porting implementation
- 👷 Porting operations

##### Mod compatibility
> [Role wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Mod-compatibility#English)

- 🧑‍🔧 Compatibility analysis
- 🤖 Compatibility research, compatibility implementation
- 👷 Build external compatibility mods

##### Technical debt whisperer

|📁📄📜|
|---|
|————————|
|🐒💩⚖️🖥️🖥️💩|
|🧑‍🦱🧑‍🦲🧑‍⚖️🧑‍🔧👷🤖|

- 🧑‍🦱🧑‍🦲 Decipher the code
- 🧑‍⚖️ Project design tradeoffs
- 🧑‍🔧 Refactor design, backward compatibility design
- 👷🤖 Compatibility implementation

##### Legacy project migration role
> [Role wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Legacy-project-migration-role#English)

|⚒️🪚📁📄📜|
|---|
|————————|
|⚖️⌨️🖥️|
|🧑‍⚖️🧑‍🔧🤖|

- 🧑‍⚖️ Project migration tradeoffs
- 🧑‍🔧 Explain migrated features
- 🤖 Batch refactoring

##### Art

|📄🖼️|
|---|
|————————|
|🖥️🖥️|
| |

#### Rendering role

|📁📄|
|---|
|————————|
|🖥️⌨️🖥️🖥️🐞|
|🧑‍⚖️🧑‍🔧🤖👨‍🔬👷|

##### Rendering development role

- 🧑‍⚖️ Review architecture changes
- 🧑‍🔧 Rendering feature design
- 🤖👨‍🔬 Rendering feature research, rendering feature implementation
- 👷 Test rendering features

##### Rendering optimization role

- 🧑‍⚖️ Review architecture changes
- 🧑‍🔧 Render optimization plan analysis, render anomaly troubleshooting
- 🤖👨‍🔬 Render optimization plan research, render optimization implementation
- 👷 Render performance benchmarking, render anomaly troubleshooting

#### Testing role

|📁📄|
|---|
|————————|
|⌨️🖥️|
|👷🤖|

##### Functional testing role
> [Role wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Functional-testing-role#English)

- 👷 Test whether features work properly, problem troubleshooting
- 🤖 Add test probes, analyze test logs

##### Performance optimization role

|📁📄|
|---|
|————————|
|⌨️🖥️|
|🧑‍🔧🤖|

- 🧑‍🔧 Performance benchmarking, problem troubleshooting
- 🤖 Optimization plan research, optimization implementation

### User documentation

#### Wiki role
> [Role wiki](https://github.com/XColorful/Custom-Gun-Continued/wiki/Wiki-role#English)

|📄📜|
|---|
|————————|
|⌨️⌨️🖥️|
|🧑‍💻🤖🧑‍🏫|

- 🧑‍💻 Write the wiki
- 🤖 Assist wiki writing

#### Instructor role

|📄📜|
|---|
|————————|
|🖥️🖥️|
|🧑‍🏫🤖|

- 🧑‍🏫 Study the wiki, produce wiki learning materials
- 🤖 Assist wiki study, assist wiki learning material production

### Community contributors

#### Project contributors

|📁📄📜|
|---|
|————————|
|🖥️🖥️⌨️🪄🐞⌨️⌨️|
|🧑‍🔧🤖😋🤔😫🤬😵‍💫|

#### Art creators

|📊🖼️|
|---|
|————————|
|🖥️🐞📜🖥️|
|🧑‍🎨😫😵‍💫🤖|

#### Modpack authors

|🌐📄📜📊🖼️📦|
|---|
|————————|
|🖥️🐞👀🖥️|
|🧑‍🎨😫🧑‍🦲🧑‍⚕️|

## Consumers

### Server

#### Operations staff

|🌐📄📜📦|
|---|
|————————|
|🪪🛡️🖥️|
|🧑‍💼🧑‍💼🧑‍💼|

### Client

#### Players

|🌐📦🔮|
|---|
|————————|
|⌨️🐞⌨️🪄⌨️🧠|
|😋😫🤬🤔😵‍💫🤪|
