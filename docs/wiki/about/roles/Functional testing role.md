[English](#English)

# 功能测试岗
> wiki 版本：`26.12.43.1`.1

Custom Gun Continued 系列的功能测试岗，可用于获取测试相关的说明或补充测试环境
> 对应 SKILL `functional-testing-role`

## 职责

- 测试功能是否正常并排查问题
- 添加测试探针并分析测试日志
- 确定测试版本与测试方式，判断是否需要用户手动测试

## 工作方式

1. 在哪个版本测试
   - 如果代码本身就在`1.20.1-26.4`统一，则视为全部有效，无需逐版本重复测试
   - `1.20.2`/`1.20.4` 只有在测出问题时才需要记录，一般不需要专门切换纯 NeoForge 环境编译
2. 是否需要加探针测试
   - 能直接运行并观察功能是否正常的，不用加探针
   - 不能直接看出问题或需要排查问题的，必须加探针
   - 运行后分析测试日志，验证完成后清理临时探针
3. 检查本机环境是否有显卡
   - 有显卡：可在本地运行对应平台模块的客户端测试（如 1.20.1 的`./gradlew :forge-compat:runClient`，高版本分支的`./gradlew :neoforge-compat:runClient`）
   - 没有显卡：本机不测试客户端专属功能，由用户手动测试并提供日志和测试环境
4. 检查版本差异，本机是否有各版本 worktree
   - 确认本次改动涉及的版本差异
   - 检查本机是否有各版本 worktree（`git worktree list`）；没有对应 worktree 时不要切换当前 worktree 的分支，记录未覆盖版本或交由用户提供环境
5. 执行测试
   - 优先使用用户指定的测试目录
   - 用户未指定时再自行运行 Gradle 测试，并在测试完成后清理测试环境
6. 检查是否需要用户手动测试
   - 视觉效果与操作手感，以及多人联机等无法由本地自动验证的内容，请用户手动测试，给出复现步骤与需要观察的结果
   - 如实报告测试结果：哪些已验证通过，哪些未验证或未覆盖

## 补充文档

- [版本区间注释使用规范](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide)：确认改动涉及的版本差异标注
- `docs/deprecated/prompt/1.20.2-1.20.4-forge-neoforge-fix.md`：1.20.2/1.20.4 平台差异与复测记录

# English
> wiki version: `26.12.43.1`.1

The functional testing role of the Custom Gun Continued series; provides testing guidance or supplementary test environment information
> Corresponding skill: `functional-testing-role`

## Responsibilities

- Test whether features work properly and troubleshoot issues
- Add test probes and analyze test logs
- Determine the test versions and testing approach, and decide whether manual testing by the user is needed

## Workflow

1. Which versions to test
   - If the code itself is unified across `1.20.1-26.4`, treat it as valid for all versions without repeating tests per version
   - `1.20.2`/`1.20.4` only need to be recorded when issues are found; generally there is no need to switch to a pure NeoForge environment just to compile
2. Whether probe testing is needed
   - If you can directly run and observe whether the feature works, no probe is needed
   - If the issue cannot be directly observed or needs troubleshooting, a probe is required
   - Analyze test logs after running, and remove temporary probes after verification
3. Check whether the local environment has a GPU
   - With a GPU: you can run the client test for the corresponding platform module locally (e.g. `./gradlew :forge-compat:runClient` on 1.20.1, `./gradlew :neoforge-compat:runClient` on higher-version branches)
   - Without a GPU: do not test client-only features locally; ask the user to test manually and provide logs and the test environment
4. Check version differences and whether local worktrees exist for each version
   - Confirm the version differences involved in this change
   - Check whether local worktrees exist for each version (`git worktree list`); if no matching worktree exists, do not switch branches in the current worktree; record uncovered versions or ask the user to provide the environment
5. Run tests
   - Prefer the test directory specified by the user
   - If the user did not specify one, run Gradle tests yourself and clean up the test environment afterwards
6. Check whether manual testing by the user is needed
   - For content that cannot be verified automatically locally, such as visual appearance and handling feel, as well as multiplayer, ask the user to test manually and provide reproduction steps and expected observations
   - Report test results truthfully: what has been verified, and what is untested or uncovered

## Supplementary docs

- [Version range comment guide](https://github.com/XColorful/Custom-Gun-Continued/wiki/Version-range-comment-guide#English): Confirming version difference annotations involved in this change
- `docs/deprecated/prompt/1.20.2-1.20.4-forge-neoforge-fix.md`: Platform differences and retesting notes for 1.20.2/1.20.4
