# -*- coding: utf-8 -*-
"""解析 26.12.42（CGC 26.12.42 / TaCZ 1.2.0 / TaCZ + AR Lite 0.3.0）的 Afterburner 数据。

数据来源（1.20.1 / Forge 47.4.23，三端都不开光影包）：
- `cgc1 (1..4).txt`   CGC 26.12.42，4 步
- `tacz1 (1..4).txt`  TaCZ 1.2.0-hotfix2，同一 4 步协议
- `tacz3 (1..4).txt`  TaCZ 1.2.0-hotfix2 + TaCZ-AR-lite 0.3.0，同一 4 步协议
- 测试环境与采集步骤见 `标准.txt`

4 步：空快捷栏 / 第一人称 tacz:ak47 / 切换槽位（快捷栏 1 显示枪械物品槽贴图）/ 清空快捷栏。

口径：帧时间 = 1000 / FPS；均值为重复样本的均值 ± 1 样本标准差。
每个数据文件 = 一次独立的游戏启动 + 进档，跨文件差异含进程级噪声。
「单枪渲染帧时间」= 同一文件内（第 2 步帧时间 − 第 1 步帧时间），即归因到枪械渲染的那部分；
配对差与「均值之差」在线性均值上相等，标准差按配对样本计算（消除了启动间基线漂移）。
"""
import os
import re
import statistics
import sys

import matplotlib
matplotlib.use("Agg")
import numpy as np
from matplotlib import font_manager
import matplotlib.pyplot as plt
from matplotlib.patches import Patch

sys.stdout.reconfigure(encoding="utf-8")

BASE = os.path.dirname(os.path.abspath(__file__))

AF_REC = re.compile(
    r"(\d{2}-\d{2}-\d{4}, \d{2}:\d{2}:\d{2}) (\S+) benchmark completed, (\d+) frames rendered in ([\d.]+) s\s*\n"
    r"\s*Average framerate\s*:\s*([\d.]+) FPS\s*\n"
    r"\s*Minimum framerate\s*:\s*([\d.]+) FPS\s*\n"
    r"\s*Maximum framerate\s*:\s*([\d.]+) FPS\s*\n"
    r"\s*1% low framerate\s*:\s*([\d.]+) FPS\s*\n"
    r"\s*0\.1% low framerate\s*:\s*([\d.]+) FPS")

STEPS = ["空手（基准）", "第一人称 ak47", "切换槽位", "清空快捷栏"]
ENDS = [
    ("CGC 26.12.42", "cgc1", "#b8442f"),
    ("TaCZ 1.2.0", "tacz1", "#2f6db3"),
    ("TaCZ + AR Lite 0.3.0", "tacz3", "#2f8f6b"),
]


def parse_af(path):
    with open(path, encoding="utf-8-sig", errors="replace") as f:
        text = f.read()
    out = []
    for m in AF_REC.finditer(text):
        ts, proc, frames, secs, avg, mn, mx, low1, low01 = m.groups()
        if proc.lower() != "javaw.exe":
            continue
        out.append({
            "ts": ts, "frames": int(frames), "seconds": float(secs),
            "fps": float(avg), "min": float(mn), "max": float(mx),
            "low1": float(low1), "low01": float(low01),
        })
    return out


def group_files(prefix):
    files = sorted(
        (f for f in os.listdir(BASE) if re.fullmatch(prefix + r" \(\d+\)\.txt", f)),
        key=lambda f: int(re.search(r"\((\d+)\)", f).group(1)))
    per_step = [[] for _ in STEPS]
    pairs = []
    for name in files:
        recs = parse_af(os.path.join(BASE, name))
        if len(recs) < len(STEPS):
            raise ValueError(f"{name}: only {len(recs)} records")
        for i in range(len(STEPS)):
            recs[i]["file"] = name
            per_step[i].append(recs[i])
        pairs.append(recs)
    return per_step, pairs


def stats(recs):
    if not recs:
        return None
    fps = [r["fps"] for r in recs]
    ft = [1000.0 / r["fps"] for r in recs]
    low1 = [r["low1"] for r in recs]
    low01 = [r["low01"] for r in recs]
    low1_ft = [1000.0 / v for v in low1]
    sd = statistics.stdev if len(recs) > 1 else (lambda _: 0.0)
    return {
        "n": len(recs),
        "fps": statistics.mean(fps), "fps_sd": sd(fps),
        "ft": statistics.mean(ft), "ft_sd": sd(ft),
        "low1": statistics.mean(low1), "low1_sd": sd(low1),
        "low1_ft": statistics.mean(low1_ft), "low1_ft_sd": sd(low1_ft),
        "low01": statistics.mean(low01), "low01_sd": sd(low01),
        "fps_vals": fps, "ft_vals": ft,
    }


def paired_delta(pairs, a=1, b=0):
    d = [1000.0 / recs[a]["fps"] - 1000.0 / recs[b]["fps"] for recs in pairs]
    sd = statistics.stdev(d) if len(d) > 1 else 0.0
    return statistics.mean(d), sd, d


def median_delta(pairs, a=1, b=0):
    d = [1000.0 / recs[a]["fps"] - 1000.0 / recs[b]["fps"] for recs in pairs]
    return statistics.median(d)


def fmt(s):
    return (f"{s['fps']:7.1f} ± {s['fps_sd']:5.1f} FPS | {s['ft']:6.4f} ± {s['ft_sd']:6.4f} ms | "
            f"1% low {s['low1']:6.1f} ± {s['low1_sd']:4.1f} | 0.1% low {s['low01']:6.1f} | n={s['n']}")


def se(s, key):
    return (s[key] / (s["n"] ** 0.5)) if s["n"] > 1 else 0.0


def combo(*terms):
    return sum(x * x for x in terms) ** 0.5


def main():
    results = {}
    for label, prefix, _ in ENDS:
        results[prefix] = group_files(prefix)
        per_step, pairs = results[prefix]
        print(f"\n## {label}")
        for name, recs in zip(STEPS, per_step):
            print(f"  {name:<16} {fmt(stats(recs))}")
        inc, inc_sd, vals = paired_delta(pairs)
        print(f"  单枪渲染增量      {inc:6.4f} ± {inc_sd:6.4f} ms  （各文件：{', '.join(f'{v:.4f}' for v in vals)}）")

    c, t, a = (results[p][0] for p in ("cgc1", "tacz1", "tacz3"))
    cp, tp, ap = (results[p][1] for p in ("cgc1", "tacz1", "tacz3"))
    cs = [stats(x) for x in c]
    ts = [stats(x) for x in t]
    as_ = [stats(x) for x in a]

    c_inc, c_inc_sd, _ = paired_delta(cp)
    t_inc, t_inc_sd, _ = paired_delta(tp)
    a_inc, a_inc_sd, a_vals = paired_delta(ap)
    c_med, t_med, a_med = (median_delta(x) for x in (cp, tp, ap))

    print("\n## 第一人称 ak47（第 2 步）三端对照")
    for label, s in (("CGC 26.12.42", cs[1]), ("TaCZ 1.2.0", ts[1]), ("TaCZ + AR Lite", as_[1])):
        print(f"  {label:<16} {s['fps']:7.1f} ± {s['fps_sd']:5.1f} FPS | {s['ft']:.4f} ± {s['ft_sd']:.4f} ms | "
              f"1% low {s['low1']:6.1f} ± {s['low1_sd']:4.1f}")

    se_ct = combo(se(cs[1], "fps_sd"), se(ts[1], "fps_sd"))
    se_at = combo(se(as_[1], "fps_sd"), se(ts[1], "fps_sd"))
    print(f"  持枪帧 CGC−TaCZ        {cs[1]['fps'] - ts[1]['fps']:+.1f} FPS（{abs(cs[1]['fps'] - ts[1]['fps']) / se_ct:.1f}σ，"
          f"整帧 {ts[1]['ft'] / cs[1]['ft']:.2f}×，帧时间 {cs[1]['ft'] - ts[1]['ft']:+.4f} ms）")
    print(f"  持枪帧 AR Lite−TaCZ    {as_[1]['fps'] - ts[1]['fps']:+.1f} FPS（{abs(as_[1]['fps'] - ts[1]['fps']) / se_at:.1f}σ）")
    excl = [v for v in as_[1]["fps_vals"] if v < 700]
    print(f"  AR Lite 持枪帧剔除 728.3 离群   均值 {statistics.mean(excl):.1f} ± {statistics.stdev(excl):.1f} FPS，"
          f"中位数 {statistics.median(as_[1]['fps_vals']):.1f}（TaCZ 中位数 {statistics.median(ts[1]['fps_vals']):.1f}）")
    print(f"  1% low 帧 CGC/TaCZ     {cs[1]['low1']:.1f} / {ts[1]['low1']:.1f}（{cs[1]['low1'] / ts[1]['low1']:.2f}×）")

    print("\n## 单枪渲染帧时间（持枪 − 空手，配对）")
    se_inc_ct = combo(c_inc_sd / 2, t_inc_sd / 2)
    se_inc_at = combo(a_inc_sd / 2, t_inc_sd / 2)
    print(f"  CGC       {c_inc:.4f} ± {c_inc_sd:.4f} ms；比 TaCZ 成本 {t_inc / c_inc:.2f}×（−{100 * (1 - c_inc / t_inc):.1f}%），"
          f"差 {c_inc - t_inc:+.4f} ± {se_inc_ct:.4f} ms（{abs(c_inc - t_inc) / se_inc_ct:.1f}σ）")
    print(f"  TaCZ      {t_inc:.4f} ± {t_inc_sd:.4f} ms")
    print(f"  AR Lite   {a_inc:.4f} ± {a_inc_sd:.4f} ms（各文件 {', '.join(f'{v:.4f}' for v in a_vals)}）；"
          f"剔除离群 {statistics.mean([v for v in a_vals if v > 0.7]):.4f} ms，"
          f"比 TaCZ 成本 {t_inc / statistics.mean([v for v in a_vals if v > 0.7]):.2f}×")
    print(f"  持枪整帧倍数 CGC/TaCZ {ts[1]['ft'] / cs[1]['ft']:.2f}×；AR Lite/TaCZ {ts[1]['ft'] / as_[1]['ft']:.2f}×（均值口径）")
    print(f"  配对中位数        CGC {c_med:.4f} / TaCZ {t_med:.4f} / AR Lite {a_med:.4f} ms；"
          f"成本倒数 CGC {t_med / c_med:.2f}× / AR Lite {t_med / a_med:.2f}×")

    plot(cs, ts, as_, c_inc, c_inc_sd, t_inc, t_inc_sd, a_inc, a_inc_sd, (c_med, t_med, a_med))


def setup_font():
    for f in (r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"):
        if os.path.exists(f):
            font_manager.fontManager.addfont(f)
    plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "DejaVu Sans"]
    plt.rcParams["axes.unicode_minus"] = False
    plt.rcParams["axes.spines.top"] = False
    plt.rcParams["axes.spines.right"] = False


def plot(cs, ts, as_, c_inc, c_inc_sd, t_inc, t_inc_sd, a_inc, a_inc_sd, meds):
    setup_font()
    fig, axes = plt.subplots(3, 1, figsize=(12, 13.2))
    fig.suptitle("CGC 26.12.42 / TaCZ 1.2.0 / TaCZ + AR Lite 0.3.0（Afterburner，n=4，不开光影）",
                 fontsize=14, x=0.02, ha="left")

    colors = [e[2] for e in ENDS]
    series = [cs, ts, as_]

    def grouped(ax, keys, xlabel, title, use_ft=False, fmt="{:.1f}"):
        n = len(STEPS)
        width = 0.25
        for k, (stats_list, color) in enumerate(zip(series, colors)):
            for i in range(n):
                s = stats_list[i]
                val = s["ft"] if use_ft else s["fps"]
                err = s["ft_sd"] if use_ft else s["fps_sd"]
                off = (k - 1) * width
                ax.barh(i + off, val, width * 0.92, xerr=err, color=color,
                        capsize=2, error_kw=dict(lw=0.8))
                ax.annotate(fmt.format(val), (val, i + off), xytext=(4, 0),
                            textcoords="offset points", va="center", fontsize=8)
        ax.set_yticks(range(n))
        ax.set_yticklabels(STEPS, fontsize=10)
        ax.invert_yaxis()
        top = 0.0
        for stats_list in series:
            for i in range(n):
                s = stats_list[i]
                v = s["ft"] if use_ft else s["fps"]
                e = s["ft_sd"] if use_ft else s["fps_sd"]
                top = max(top, v + e)
        ax.set_xlim(0, top * 1.32)
        ax.set_xlabel(xlabel, fontsize=9)
        ax.set_title(title, loc="left", fontsize=11)
        ax.grid(axis="x", alpha=0.25)
        for i in range(1, n):
            ax.axhline(i - 0.5, color="#dddddd", lw=0.6, zorder=0)

    grouped(axes[0], None, "帧数 (FPS)", "A. 四步帧数（越高越好）")
    grouped(axes[1], None, "帧时间 (ms)", "B. 四步帧时间（越低越好）", use_ft=True, fmt="{:.3f}")

    ax = axes[2]
    perf = [
        ("空手基线帧数", cs[0]["fps"] / ts[0]["fps"], as_[0]["fps"] / ts[0]["fps"]),
        ("第一人称整帧", cs[1]["fps"] / ts[1]["fps"], as_[1]["fps"] / ts[1]["fps"]),
        ("第一人称 1% low", cs[1]["low1"] / ts[1]["low1"], as_[1]["low1"] / ts[1]["low1"]),
        ("单枪渲染成本倒数（中位数）", meds[1] / meds[0], meds[1] / meds[2]),
    ]
    ys = np.arange(len(perf))
    h = 0.36
    ax.barh(ys - h / 2, [p[1] for p in perf], h, color=colors[0], label="CGC 26.12.42")
    ax.barh(ys + h / 2, [p[2] for p in perf], h, color=colors[2], label="TaCZ + AR Lite 0.3.0")
    for y, (label, cv, av) in zip(ys, perf):
        ax.annotate(f"{cv:.2f}×", (cv, y - h / 2), xytext=(4, 0),
                    textcoords="offset points", va="center", fontsize=9)
        ax.annotate(f"{av:.2f}×", (av, y + h / 2), xytext=(4, 0),
                    textcoords="offset points", va="center", fontsize=9)
    ax.axvline(1.0, color=colors[1], ls="--", lw=1.2)
    ax.annotate("TaCZ 1.00×", (1.0, -0.72), xytext=(4, 0), textcoords="offset points",
                va="center", fontsize=9, color=colors[1])
    ax.set_yticks(ys)
    ax.set_yticklabels([p[0] for p in perf], fontsize=10)
    ax.set_ylim(len(perf) - 0.5, -0.95)
    ax.set_xlim(0, max(max(p[1], p[2]) for p in perf) * 1.35)
    ax.set_xlabel("相对 TaCZ 1.2.0 的性能（倍，越高越好）", fontsize=9)
    ax.set_title("C. 相对性能（TaCZ = 1.00×；单枪渲染成本倒数 = TaCZ 配对增量中位数 / 本端，避免离群点）",
                 loc="left", fontsize=11)
    ax.grid(axis="x", alpha=0.25)
    ax.legend(loc="lower right", frameon=False, fontsize=9)

    fig.legend(handles=[Patch(color=c, label=e[0]) for e, c in zip(ENDS, colors)],
               loc="upper right", ncol=3, frameon=False, fontsize=10)
    fig.tight_layout(rect=[0, 0, 1, 0.945])
    out = os.path.join(BASE, "测试数据总览-1-三端对比.png")
    fig.savefig(out, dpi=130)
    plt.close(fig)
    print(f"\n图已生成：{out}")


if __name__ == "__main__":
    main()
