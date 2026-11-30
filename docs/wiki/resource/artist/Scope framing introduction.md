[English](#English)

# 瞄具取景说明
> wiki 版本：`26.11.39`.0

本文的取景字段定义在 [配件显示](https://github.com/XColorful/Custom-Gun-Continued/wiki/Attachment-display)。

面向瞄具资源作者：`scope_view_fov`、`scope_view_index` 与 `scope_zoom_scale` 的取景关系。

## 问题

开镜时画面由两套**独立**的 FOV 组成：
- **世界 pass**：由 `scope_zoom_scale` 决定，决定世界的放大倍率
- **手部 pass**：由 `scope_view_fov` 决定，决定枪械/瞄具模型在屏幕上的取景

目镜（ocular）在屏幕上的大小，由它的模型角尺寸与 `scope_view_fov` 的比值决定：
- 目镜角尺寸 ≈ `2·atan(R/d)`，`R` 为目镜半径，`d` 为眼点（模型里的 `scope_view` 节点）到目镜的轴向距离
- 屏幕占比 ≈ `tan(atan(R/d)) / tan(scope_view_fov/2)`，`1.0` 表示刚好占满
- 占比小：目镜只占中间一小块，镜身和镜外内容露得多
- 占比大：上下占满，镜身周围一圈被挤出屏幕

`scope_zoom_scale` 只改世界放大，不改变这个占比。

> 三者按视场一一对应：`scope_view_index` 选择每个视场使用的 `scope_view` 节点，`scope_view_fov` 与 `scope_zoom_scale` 是该视场的取景与倍率。

## 实际放大倍率

- 手部 pass 与眼距**不改变世界画面的渲染 FOV**：改 `scope_view_fov` 或移动 `scope_view` 只影响枪械/瞄具模型的投影（手部模型可能遮住屏幕的一部分），世界仍按 `scope_zoom_scale` 渲染
- 世界 pass 的 FOV 只由 `scope_zoom_scale` 决定：`worldFov = 2·atan(tan(基础 FOV/2) / scope_zoom_scale)`
- 因此**真实世界倍率就是 `scope_zoom_scale`**（相对开镜前的自身 FOV），不需要再结合三个值计算
- `scope_view_fov` / 眼距只决定"放大后的画面被框在多大一块里"（目镜占比），不改变画面本身的放大

> 若看到 `scope_zoom_scale · tan(scope_view_fov/2)/tan(70°/2)` 这类式子，它是手部/世界两套投影的**比值**（用于让模型与世界的投影对齐），**不是**世界倍率；不要反过来用它"补偿" `scope_view_fov` 对 `scope_zoom_scale` 的修改。

要改倍率：只改 `scope_zoom_scale`；要改取景/目镜占比：改 `scope_view_fov` 或眼距。

## 两个旋钮

- `scope_view_fov`：调大 → 瞄具模型整体变小，目镜占比变小、外圈露出；调小 → 占比变大、占满屏幕
- 眼距：把对应的 `scope_view` 节点沿视轴后移（eye relief）→ 目镜角尺寸变小、占比变小，同时透视被压平（dolly zoom），更接近正射

两者都只改取景；保持 `scope_zoom_scale` 不变，世界倍率就不变。

## 保持占比不变

占比不变量：
```
tan(scope_view_fov/2) × d = 常数
```
- 眼点后移 `D` 后应填的 `scope_view_fov`：`fov' = 2·atan(tan(fov/2)·d/(d+D))`
- 把 `scope_view_fov` 改成 `target` 时，眼点要移动的 z 偏移量：`D = d·(tan(fov/2)/tan(target/2) − 1)`（Blockbench：−Z 为 N/前，+Z 为后；正=+Z 后移，负=−Z 前移）

`d = z_eye - z_ocular`，`D` 与 `d` 同单位即可。后移 + 收窄 FOV 且保持占比 = dolly zoom：取景不变，透视更平。

## 准心补偿

坐标统一用 Blockbench 的 z：−Z 为 N/前，+Z 为后；`z_eye`、`z_ocular`、`z_reticle` 分别为眼点（`scope_view`）、目镜、准心（division）的 z。后移眼点（`z_eye += D`，D 为带符号 z 增量）并按上面的公式收窄 FOV 后，准心如果比目镜更深（`z_reticle < z_ocular`），会被放大：
```
k = ((z_eye - z_ocular + D) / (z_eye - z_ocular)) * ((z_eye - z_reticle) / (z_eye - z_reticle + D))
```
要保持原来的屏幕大小与位置（横向不变），准心新的 z 为：
```
z_after = z_reticle + D * (z_reticle - z_ocular) / (z_eye - z_ocular)
```
沿 z 的偏移量：
```
z_shift = z_after - z_reticle = D * (z_reticle - z_ocular) / (z_eye - z_ocular)
```
准心比目镜深时 `z_shift` 为负，即向 −Z（N/前）移动；反之向 +Z。准心通常离眼点很远（z 常在 −50 左右），算出的 `z_shift` 可能很大；若轴向移动不现实，改用缩放 division（系数 `1/k`）更合适。

## Python

改脚本末尾的输入后直接运行：

```python
import math

# ===== 在这里填入 Blockbench 里的数值（都是移动前的当前值）=====
# 后面的 [n] 表示该值参与哪些结果；只想要某个结果时，填它用到的输入即可，其余 print 可注释掉
fov = 70.0             # [1][2][3] 当前手部 FOV（scope_view_fov）
target_fov = 80.0      # [2] 想改成的目标手部 FOV
eye_relief = 1.0       # [1][5][6] 眼点沿 z 的移动量（+ = +Z 后移，− = −Z 前移）
z_eye = 4.0            # [1][2][3][4][5][6] 眼点(scope_view)的 z
z_ocular = 2.5         # [1][2][3][4][5][6] 目镜的 z
z_reticle = -50.0      # [5][6] 准心(division)的 z
ocular_radius = 0.5    # [3][4] 目镜半径（模型单位）
target_fraction = 1.0  # [4] 目标目镜屏幕占比（1.0=占满）
# =============================================

eye_distance = z_eye - z_ocular  # 眼点到目镜的轴向距离，自动计算


def fov_after_eye_relief(fov, eye_distance, eye_relief):
    """眼点后移 eye_relief 后，保持目镜屏幕占比应填的 scope_view_fov。"""
    return 2 * math.degrees(math.atan(
        math.tan(math.radians(fov / 2)) * eye_distance / (eye_distance + eye_relief)
    ))


def eye_relief_for_fov(fov, eye_distance, target_fov):
    """把 scope_view_fov 改成 target_fov 时，保持占比需要的眼点移动量（正=后移，负=前移）。"""
    return eye_distance * (
        math.tan(math.radians(fov / 2)) / math.tan(math.radians(target_fov / 2)) - 1
    )


def ocular_screen_fraction(ocular_radius, eye_distance, fov):
    """目镜在屏幕竖直方向的占比估算：1.0=占满，<1=露出周围，>1=被挤出屏幕。"""
    return math.tan(math.atan(ocular_radius / eye_distance)) / math.tan(math.radians(fov / 2))


def fov_for_ocular_fraction(ocular_radius, eye_distance, fraction):
    """想让目镜占屏幕 fraction 时，应填的 scope_view_fov。"""
    return 2 * math.degrees(math.atan(
        math.tan(math.atan(ocular_radius / eye_distance)) / fraction
    ))


def reticle_z_after_eye_relief(z_eye, z_ocular, z_reticle, eye_relief):
    """Blockbench（−Z 为 N/前，+Z 为后）：眼点后移后，准心应收敛到的 z。eye_relief 正=+Z 后移。"""
    return z_reticle + eye_relief * (z_reticle - z_ocular) / (z_eye - z_ocular)


def reticle_z_shift_for_eye_relief(z_eye, z_ocular, z_reticle, eye_relief):
    """准心沿 z 的偏移量（−Z 为 N/前）；比目镜深时为负，即向 −Z 移动。"""
    return eye_relief * (z_reticle - z_ocular) / (z_eye - z_ocular)


if __name__ == "__main__":
    print("[1] 眼点移动 eye_relief 后应填的 scope_view_fov（度）=", fov_after_eye_relief(fov, eye_distance, eye_relief))
    print("[2] 把 scope_view_fov 改成 target_fov 所需的眼点 z 偏移量=", eye_relief_for_fov(fov, eye_distance, target_fov))
    print("[3] 当前目镜在屏幕竖直方向的占比=", ocular_screen_fraction(ocular_radius, eye_distance, fov))
    print("[4] 让目镜占 target_fraction 时应填的 scope_view_fov（度）=", fov_for_ocular_fraction(ocular_radius, eye_distance, target_fraction))
    print("[5] 准心补偿后的 z（Blockbench）=", reticle_z_after_eye_relief(z_eye, z_ocular, z_reticle, eye_relief))
    print("[6] 准心沿 z 的偏移量（负=向 -Z/N）=", reticle_z_shift_for_eye_relief(z_eye, z_ocular, z_reticle, eye_relief))
```

用法：
- 顶部直接填 `z_eye` / `z_ocular` / `z_reticle` / `eye_relief` / `fov` / `target_fov` 等（都是移动前的当前值）；脚本自动算 `eye_distance = z_eye - z_ocular`
- 输入后的 `[n]` 与结果前的 `[n]` 对应；只想要某个结果时，填它用到的输入即可（其余 print 可注释掉）
- `fov_after_eye_relief` / `eye_relief_for_fov`：改一个量、保持占比不变
- `ocular_screen_fraction` / `fov_for_ocular_fraction`：查看当前占比、或定目标占比
- `reticle_z_after_eye_relief`：直接给出准心补偿后的 z（−Z 为 N/前）
- `reticle_z_shift_for_eye_relief`：准心沿 z 的偏移量（−Z 为 N/前，比目镜深时为负）

## 指导意义

1. 先定世界倍率 `scope_zoom_scale`，再调取景 `scope_view_fov` 与眼距；不要用 `scope_zoom_scale` 调取景
2. 想让目镜占满上下：减小 `scope_view_fov` 或拉近眼距
3. 想让目镜外圈可见：增大 `scope_view_fov` 或后移眼点
4. 改 `scope_view_fov` 后，用公式把眼距配回去，否则占比会跟着变
5. 后移眼点 + 收窄 FOV（保持占比）能压平透视、更接近正射；只改 FOV 只是缩放取景
6. 后移眼点后，准心按 `shift = D·(d_r−d_o)/d_o` 沿视轴补偿，否则准心会被放大

# English
> wiki version: `26.11.39`.0

The framing fields are defined in [Attachment display](https://github.com/XColorful/Custom-Gun-Continued/wiki/Attachment-display#English).

For scope asset authors: how `scope_view_fov`, `scope_view_index` and `scope_zoom_scale` relate.

## The problem

When aiming, the frame comes from two **independent** FOVs:
- **World pass**: set by `scope_zoom_scale`; it is the world magnification
- **Hand pass**: set by `scope_view_fov`; it frames the gun/scope model on screen

How large the ocular looks on screen is the ratio of its model-space angular size to `scope_view_fov`:
- Angular size ≈ `2·atan(R/d)`, where `R` is the ocular radius and `d` the axial distance from the eye (the `scope_view` node) to the ocular
- Screen fraction ≈ `tan(atan(R/d)) / tan(scope_view_fov/2)`; `1.0` means it just fills the screen
- Small fraction: the ocular is a small disc, lots of scope body / outside world shows
- Large fraction: it fills top-to-bottom and the ring around the scope is pushed off-screen

`scope_zoom_scale` only changes world magnification; it does not change this fraction.

> The three line up per view: `scope_view_index` picks the `scope_view` node for each view; `scope_view_fov` and `scope_zoom_scale` are that view's framing and magnification.

## Actual magnification

- The hand pass and eye distance **do not change the world pass's render FOV**: changing `scope_view_fov` or moving `scope_view` only changes how the gun/scope model is projected (the model may occlude part of the screen); the world still renders from `scope_zoom_scale`
- The world pass FOV is set only by `scope_zoom_scale`: `worldFov = 2·atan(tan(base FOV/2) / scope_zoom_scale)`
- So the **actual world magnification is `scope_zoom_scale`** (relative to the pre-aim FOV); no three-value combination is involved
- `scope_view_fov` / eye distance only decide how large a window that magnified image is framed into (the ocular screen share); they do not change the image's magnification

> A formula like `scope_zoom_scale · tan(scope_view_fov/2)/tan(70°/2)` is the **ratio of the hand-pass and world-pass projections** (used to align model and world projection), **not** the world magnification; do not invert it to "compensate" `scope_zoom_scale` for a `scope_view_fov` change.

To change magnification: change only `scope_zoom_scale`. To change framing / ocular share: change `scope_view_fov` or eye distance.

## Two knobs

- `scope_view_fov`: larger → the whole scope model shrinks, the ocular takes less screen, the outer ring shows; smaller → it grows and fills the screen
- Eye distance: moving the matching `scope_view` node back along the sight axis (eye relief) shrinks the ocular's angular size and its screen share, and flattens perspective (dolly zoom), closer to orthographic

Both only change the framing; keep `scope_zoom_scale` fixed and world magnification stays the same.

## Keeping the fraction constant

Invariant:
```
tan(scope_view_fov/2) × d = constant
```
- After moving the eye back by `D`: `fov' = 2·atan(tan(fov/2)·d/(d+D))`
- To change `scope_view_fov` to `target`, move the eye by: `D = d·(tan(fov/2)/tan(target/2) − 1)` (Blockbench: −Z is N/forward, +Z is back; positive = +Z back, negative = −Z forward)

`d = z_eye - z_ocular`; `D` just needs the same unit. Moving back while narrowing FOV to keep the fraction is a dolly zoom: same framing, flatter perspective.

## Reticle compensation

Coordinates use Blockbench's z: −Z is N/forward, +Z is back; `z_eye`, `z_ocular`, `z_reticle` are the z of the eye (`scope_view`), the ocular, and the reticle (division). After moving the eye back (`z_eye += D`, D is a signed z delta) and narrowing the FOV as above, the reticle is magnified if it sits deeper than the ocular (`z_reticle < z_ocular`):
```
k = ((z_eye - z_ocular + D) / (z_eye - z_ocular)) * ((z_eye - z_reticle) / (z_eye - z_reticle + D))
```
To keep its original screen size and position (lateral unchanged), the new reticle z is:
```
z_after = z_reticle + D * (z_reticle - z_ocular) / (z_eye - z_ocular)
```
The z shift is:
```
z_shift = z_after - z_reticle = D * (z_reticle - z_ocular) / (z_eye - z_ocular)
```
When the reticle is deeper than the ocular, `z_shift` is negative, i.e. it moves toward −Z (N/forward); otherwise toward +Z. The reticle is usually far from the eye (z often around −50), so `z_shift` can be large; if moving it that far is impractical, scaling the division by `1/k` is a better fit.

## Python

Edit the inputs at the bottom and run:

```python
import math

# ===== Fill in the Blockbench values here (all current, pre-move) =====
# The [n] tags show which results use each value; to compute only some results, fill just their inputs (comment out the rest)
fov = 70.0             # [1][2][3] current hand FOV (scope_view_fov)
target_fov = 80.0      # [2] target hand FOV
eye_relief = 1.0       # [1][5][6] eye move along z (+ = +Z back, - = -Z forward)
z_eye = 4.0            # [1][2][3][4][5][6] z of the eye (scope_view)
z_ocular = 2.5         # [1][2][3][4][5][6] z of the ocular
z_reticle = -50.0      # [5][6] z of the reticle (division)
ocular_radius = 0.5    # [3][4] ocular radius (model units)
target_fraction = 1.0  # [4] target vertical screen fraction (1.0 = fills)
# =====================================================================

eye_distance = z_eye - z_ocular  # eye-to-ocular distance, computed automatically


def fov_after_eye_relief(fov, eye_distance, eye_relief):
    """scope_view_fov to use after moving the eye back, keeping the ocular screen fraction."""
    return 2 * math.degrees(math.atan(
        math.tan(math.radians(fov / 2)) * eye_distance / (eye_distance + eye_relief)
    ))


def eye_relief_for_fov(fov, eye_distance, target_fov):
    """Eye move to switch scope_view_fov to target_fov while keeping the fraction (positive = back)."""
    return eye_distance * (
        math.tan(math.radians(fov / 2)) / math.tan(math.radians(target_fov / 2)) - 1
    )


def ocular_screen_fraction(ocular_radius, eye_distance, fov):
    """Estimated vertical screen fraction of the ocular: 1.0 = fills, <1 = shows surroundings, >1 = cropped."""
    return math.tan(math.atan(ocular_radius / eye_distance)) / math.tan(math.radians(fov / 2))


def fov_for_ocular_fraction(ocular_radius, eye_distance, fraction):
    """scope_view_fov to use so the ocular covers the given screen fraction."""
    return 2 * math.degrees(math.atan(
        math.tan(math.atan(ocular_radius / eye_distance)) / fraction
    ))


def reticle_z_after_eye_relief(z_eye, z_ocular, z_reticle, eye_relief):
    """Blockbench (-Z is N/forward, +Z is back): reticle z after the eye move. eye_relief positive = +Z back."""
    return z_reticle + eye_relief * (z_reticle - z_ocular) / (z_eye - z_ocular)


def reticle_z_shift_for_eye_relief(z_eye, z_ocular, z_reticle, eye_relief):
    """Reticle z shift (-Z is N/forward); negative when the reticle is deeper than the ocular."""
    return eye_relief * (z_reticle - z_ocular) / (z_eye - z_ocular)


if __name__ == "__main__":
    print("[1] scope_view_fov after the eye move (deg) =", fov_after_eye_relief(fov, eye_distance, eye_relief))
    print("[2] eye z shift to change scope_view_fov to target_fov =", eye_relief_for_fov(fov, eye_distance, target_fov))
    print("[3] current vertical screen fraction of the ocular =", ocular_screen_fraction(ocular_radius, eye_distance, fov))
    print("[4] scope_view_fov for target_fraction (deg) =", fov_for_ocular_fraction(ocular_radius, eye_distance, target_fraction))
    print("[5] compensated reticle z (Blockbench) =", reticle_z_after_eye_relief(z_eye, z_ocular, z_reticle, eye_relief))
    print("[6] reticle z shift (negative = -Z/N) =", reticle_z_shift_for_eye_relief(z_eye, z_ocular, z_reticle, eye_relief))
```

Usage:
- Fill `z_eye` / `z_ocular` / `z_reticle` / `eye_relief` / `fov` / `target_fov` etc. at the top (all current, pre-move); the script computes `eye_distance = z_eye - z_ocular`
- Input `[n]` tags match the result `[n]` tags; to compute only some results, fill just their inputs (comment out the rest)
- `fov_after_eye_relief` / `eye_relief_for_fov`: change one value while keeping the fraction
- `ocular_screen_fraction` / `fov_for_ocular_fraction`: inspect the current fraction or set a target one
- `reticle_z_after_eye_relief`: the compensated reticle z directly (−Z is N/forward)
- `reticle_z_shift_for_eye_relief`: the reticle z shift (−Z is N/forward; negative when deeper than the ocular)

## Guidelines

1. Decide world magnification `scope_zoom_scale` first, then tune framing with `scope_view_fov` and eye distance; do not use `scope_zoom_scale` for framing
2. To make the ocular fill top-to-bottom: lower `scope_view_fov` or move the eye closer
3. To reveal the ring around the ocular: raise `scope_view_fov` or move the eye back
4. After changing `scope_view_fov`, compensate the eye distance with the formulas, or the fraction changes
5. Moving the eye back plus narrowing the FOV (keeping the fraction) flattens perspective toward orthographic; changing FOV alone only rescales framing
6. After moving the eye back, shift the reticle along the sight axis by `D·(d_r−d_o)/d_o`, or it will be magnified
