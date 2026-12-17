[English](#English)

# 移植复杂度与移植成本
> wiki 版本：`26.12.42`.0

> 待完成

指出跨版本开发中的移植成本问题

## 移植复杂度

符号定义：
- `0`：无操作
- `1`：一次性操作
- `F`：`.java`文件数
- `V`：逐版本 cherry pick 次数
- `m`：仅包含有`F`的 Merge 次数
- `M`：未来 Merge 次数
- `C`：未来 Merge 冲突次数
- `N`：总内容数

> - 对于`查找替换`，显而易见，其本身就支持从`O(N)`次人工改动优化为“每 Merge 执行一次”`O(1)`修改，并可进一步 CI 自动化执行，从而`O(N)`实际被优化为`O(M)`
> - 对于一次性功能（无后续更新），引入`O(1 * V)`的`import`变动后，`O(M)`通常为`0`，`O(C)`通常为`0`
> - 对于无冲突 Merge，可用脚本一键合并并推送，此时`O(M)`为`1`
> - 移植复杂度不包含开发功能本身需要的操作

## 移植成本

# English
> wiki version: `26.12.42`.0

> TODO

Points out porting cost issues in cross-version development.

## Port complexity

Symbol definitions:
- `0`: no operation
- `1`: one-time operation
- `F`: number of `.java` files
- `V`: number of per-version cherry picks
- `m`: number of merges that include only `F`
- `M`: number of future merges
- `C`: number of future merge conflicts
- `N`: total number of items

> - For `Find and replace`, it is obvious that it can be optimized from `O(N)` manual edits to an `O(1)` edit executed once per merge, and can further be automated in CI, so `O(N)` is actually optimized to `O(M)`.
> - For one-off features (with no subsequent updates), after introducing `O(1 * V)` `import` changes, `O(M)` is usually `0` and `O(C)` is usually `0`.
> - For conflict-free merges, a script can merge and push in one click, in which case `O(M)` is `1`.
> - Port complexity does not include the operations required to develop the feature itself.

## Port cost
