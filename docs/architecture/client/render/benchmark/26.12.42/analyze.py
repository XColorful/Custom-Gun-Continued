# -*- coding: utf-8 -*-
"""解析 26.12.42（CGC / TaCZ / TaCZ+AR Lite 有 Oculus / TaCZ+AR Lite 无 Oculus）的 Afterburner 数据。

数据来源（1.20.1 / Forge 47.4.23，四端都不开光影包）：
- `cgc1 (1..5).txt`   CGC 26.12.42（含 Oculus + Embeddium），4 步
- `cgc3 (1..5).txt`   CGC 26.12.42（无 Oculus / Embeddium；`cgc3 (4)` 缺第 1 步，第 1 步 n=4）
- `tacz1 (1..5).txt`  TaCZ 1.2.0-hotfix2，同一 4 步协议（含 Oculus）
- `tacz3 (1..5).txt`  TaCZ + TaCZ-AR-lite 0.3.0（含 Oculus）
- `tacz4 (1..5).txt`  TaCZ + TaCZ-AR-lite 0.3.0（无 Oculus，仍有 Embeddium；AR Lite 被 Embeddium 拦截，未激活）
- `tacz5 (1..5).txt`  TaCZ + TaCZ-AR-lite 0.3.0（无 Oculus、无 Embeddium；AR Lite 激活）
- 测试环境与采集步骤见 `标准.txt`

4 步：空快捷栏 / 第一人称 tacz:ak47 / 切换槽位（快捷栏 1 显示枪械物品槽贴图）/ 清空快捷栏。
第 5 次测试严格保证第 1、2 步之间间隔超过 1 分钟。

口径：帧时间 = 1000 / FPS；均值为重复样本的均值 ± 1 样本标准差。
每个数据文件 = 一次独立的游戏启动 + 进档，跨文件差异含进程级噪声。
「单枪渲染帧时间」= 同一文件内（第 2 步帧时间 − 第 1 步帧时间），即归因到枪械渲染的那部分；
配对差与「均值之差」在线性均值上相等，标准差按配对样本计算（消除了启动间基线漂移）。
「第 1、2 步间隔」= 第 1 步结束（完成时间戳）到第 2 步开始（完成时间戳 − 录制时长）之间的秒数。
"""
import os
import re
import statistics
import sys
import datetime
import math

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
    ("CGC 26.12.42（纯净渲染器）", "cgc3", "#c05a8a"),
    ("TaCZ 1.2.0", "tacz1", "#2f6db3"),
    ("TaCZ + AR Lite（含 Oculus）", "tacz3", "#2f8f6b"),
    ("TaCZ + AR Lite（无 Oculus）", "tacz4", "#d08a2e"),
    ("TaCZ + AR Lite（纯净渲染器）", "tacz5", "#7a4fa0"),
]


def parse_ts(s):
    return datetime.datetime.strptime(s, "%d-%m-%Y, %H:%M:%S")


def parse_af(path):
    with open(path, encoding="utf-8-sig", errors="replace") as f:
        text = f.read()
    out = []
    for m in AF_REC.finditer(text):
        ts, proc, frames, secs, avg, mn, mx, low1, low01 = m.groups()
        if proc.lower() != "javaw.exe":
            continue
        out.append({
            "ts": parse_ts(ts), "frames": int(frames), "seconds": float(secs),
            "fps": float(avg), "min": float(mn), "max": float(mx),
            "low1": float(low1), "low01": float(low01),
        })
    return out


def group_files(prefix):
    files = sorted(
        (f for f in os.listdir(BASE) if re.fullmatch(prefix + r" \(\d+\)\.txt", f)),
        key=lambda f: int(re.search(r"\((\d+)\)", f).group(1)))
    per_step = [[] for _ in STEPS]
    runs = []
    pairs = []
    for name in files:
        recs = parse_af(os.path.join(BASE, name))
        if len(recs) == len(STEPS):
            step_recs = recs
        elif len(recs) == len(STEPS) - 1 and recs[0]["fps"] < 1200:
            # 缺第 1 步：首条记录是持枪（第 2 步），后两条为切换槽位 / 清空
            step_recs = [None] + recs
            print(f"  [缺第 1 步] {name}：第 2–4 步照常计入，第 1 步 / 配对增量跳过")
        else:
            raise ValueError(f"{name}: unexpected record count {len(recs)}")
        for i in range(len(STEPS)):
            if step_recs[i] is not None:
                step_recs[i]["file"] = name
                per_step[i].append(step_recs[i])
        if any(x is None for x in step_recs):
            continue
        pairs.append(step_recs)
        r1, r2 = step_recs[0], step_recs[1]
        # 第 1 步结束 -> 第 2 步开始
        gap = (r2["ts"] - r1["ts"]).total_seconds() - r2["seconds"]
        e2e = (r2["ts"] - r1["ts"]).total_seconds()
        n = int(re.search(r"\((\d+)\)", name).group(1))
        runs.append({
            "run": n, "file": name, "gap": gap, "e2e": e2e,
            "fps1": r1["fps"], "fps2": r2["fps"],
            "inc": 1000.0 / r2["fps"] - 1000.0 / r1["fps"],
            "low1": r2["low1"], "low01": r2["low01"],
        })
    return per_step, runs, pairs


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


def pearson(x, y):
    mx, my = statistics.mean(x), statistics.mean(y)
    num = sum((a - mx) * (b - my) for a, b in zip(x, y))
    den = math.sqrt(sum((a - mx) ** 2 for a in x) * sum((b - my) ** 2 for b in y))
    return num / den if den else float("nan")


def _rank(v):
    s = sorted(range(len(v)), key=lambda i: v[i])
    r = [0.0] * len(v)
    i = 0
    while i < len(s):
        j = i
        while j + 1 < len(s) and v[s[j + 1]] == v[s[i]]:
            j += 1
        for k in range(i, j + 1):
            r[s[k]] = (i + j) / 2 + 1
        i = j + 1
    return r


def spearman(x, y):
    return pearson(_rank(x), _rank(y))


def fmt(s):
    return (f"{s['fps']:7.1f} ± {s['fps_sd']:5.1f} FPS | {s['ft']:6.4f} ± {s['ft_sd']:6.4f} ms | "
            f"1% low {s['low1']:6.1f} ± {s['low1_sd']:4.1f} | 0.1% low {s['low01']:6.1f} | n={s['n']}")


def se(s, key):
    return (s[key] / (s["n"] ** 0.5)) if s["n"] > 1 else 0.0


def combo(*terms):
    return sum(x * x for x in terms) ** 0.5


def main():
    results = {}
    all_runs = []
    for label, prefix, _ in ENDS:
        per_step, runs, pairs = group_files(prefix)
        results[prefix] = (per_step, runs, pairs)
        print(f"\n## {label}")
        for name, recs in zip(STEPS, per_step):
            print(f"  {name:<16} {fmt(stats(recs))}")
        inc, inc_sd, vals = paired_delta(pairs)
        print(f"  单枪渲染增量      {inc:6.4f} ± {inc_sd:6.4f} ms  （各文件：{', '.join(f'{v:.4f}' for v in vals)}）")
        print("  每次运行：")
        fps2 = [r["fps2"] for r in runs]
        med = statistics.median(fps2)
        mean = statistics.mean(fps2)
        sd = statistics.stdev(fps2)
        for r in runs:
            r["end"] = label
            r["prefix"] = prefix
            r["dev_med_pct"] = 100.0 * (r["fps2"] - med) / med
            r["z"] = (r["fps2"] - mean) / sd if sd else 0.0
            print(f"    ({r['run']}) 间隔 {r['gap']:5.1f}s（端到端 {r['e2e']:3.0f}s） "
                  f"空手 {r['fps1']:6.1f} -> 持枪 {r['fps2']:6.1f} FPS，增量 {r['inc']:.4f} ms，"
                  f"偏离中位 {r['dev_med_pct']:+5.1f}%，z={r['z']:+.2f}")
            all_runs.append(r)

    c, cg3, t, a_oc, a_no, a_clean = (results[p][0] for p in ("cgc1", "cgc3", "tacz1", "tacz3", "tacz4", "tacz5"))
    cp, cg3p, tp, aocp, anop, acp = (results[p][2] for p in ("cgc1", "cgc3", "tacz1", "tacz3", "tacz4", "tacz5"))
    cs = [stats(x) for x in c]
    cg3s = [stats(x) for x in cg3]
    ts = [stats(x) for x in t]
    aos = [stats(x) for x in a_oc]
    ans = [stats(x) for x in a_no]
    acs = [stats(x) for x in a_clean]

    c_inc, c_inc_sd, _ = paired_delta(cp)
    cg3_inc, cg3_inc_sd, _ = paired_delta(cg3p)
    t_inc, t_inc_sd, _ = paired_delta(tp)
    ao_inc, ao_inc_sd, ao_vals = paired_delta(aocp)
    an_inc, an_inc_sd, an_vals = paired_delta(anop)
    ac_inc, ac_inc_sd, ac_vals = paired_delta(acp)
    c_med, cg3_med, t_med, ao_med, an_med, ac_med = (
        median_delta(x) for x in (cp, cg3p, tp, aocp, anop, acp))

    print("\n## 第一人称 ak47（第 2 步）六端对照")
    for label, s in (("CGC", cs[1]), ("CGC（纯净渲染器）", cg3s[1]), ("TaCZ", ts[1]),
                     ("AR Lite（含 Oculus）", aos[1]), ("AR Lite（无 Oculus）", ans[1]),
                     ("AR Lite（纯净渲染器）", acs[1])):
        print(f"  {label:<24} {s['fps']:7.1f} ± {s['fps_sd']:5.1f} FPS | {s['ft']:.4f} ± {s['ft_sd']:.4f} ms | "
              f"1% low {s['low1']:6.1f} ± {s['low1_sd']:4.1f}")

    def compare(name, s, inc, inc_sd):
        se_fps = combo(se(s, "fps_sd"), se(ts[1], "fps_sd"))
        print(f"  {name}: 持枪帧 {s['fps'] - ts[1]['fps']:+.1f} FPS（{abs(s['fps'] - ts[1]['fps']) / se_fps:.1f}σ），"
              f"帧时间 {s['ft'] - ts[1]['ft']:+.4f} ms，单枪增量 {inc:.4f} ± {inc_sd:.4f} ms，"
              f"相对 TaCZ 成本倒数 {t_inc / inc:.2f}×")

    compare("CGC−TaCZ", cs[1], c_inc, c_inc_sd)
    compare("CGC(纯净)−TaCZ", cg3s[1], cg3_inc, cg3_inc_sd)
    compare("AR(Oculus)−TaCZ", aos[1], ao_inc, ao_inc_sd)
    compare("AR(无 Oculus)−TaCZ", ans[1], an_inc, an_inc_sd)
    compare("AR(纯净)−TaCZ", acs[1], ac_inc, ac_inc_sd)
    se_an = combo(se(ans[1], "fps_sd"), se(aos[1], "fps_sd"))
    print(f"  AR(无 Oculus)−AR(有 Oculus): 持枪帧 {ans[1]['fps'] - aos[1]['fps']:+.1f} FPS"
          f"（{abs(ans[1]['fps'] - aos[1]['fps']) / se_an:.1f}σ），空手 {ans[0]['fps'] - aos[0]['fps']:+.1f} FPS")
    se_ca = combo(se(cs[1], "fps_sd"), se(acs[1], "fps_sd"))
    print(f"  CGC−AR(纯净): 持枪帧 {cs[1]['fps'] - acs[1]['fps']:+.1f} FPS（{abs(cs[1]['fps'] - acs[1]['fps']) / se_ca:.1f}σ），"
          f"帧时间 {cs[1]['ft'] - acs[1]['ft']:+.4f} ms，单枪增量 {c_inc - ac_inc:+.4f} ms")
    se_ca = combo(se(cg3s[1], "fps_sd"), se(acs[1], "fps_sd"))
    print(f"  CGC(纯净)−AR(纯净): 持枪帧 {cg3s[1]['fps'] - acs[1]['fps']:+.1f} FPS（{abs(cg3s[1]['fps'] - acs[1]['fps']) / se_ca:.1f}σ），"
          f"帧时间 {cg3s[1]['ft'] - acs[1]['ft']:+.4f} ms，单枪增量 {cg3_inc - ac_inc:+.4f} ± "
          f"{combo(cg3_inc_sd / 2, ac_inc_sd / (5 ** 0.5)):.4f} ms")
    se_cc = combo(se(cg3s[1], "fps_sd"), se(cs[1], "fps_sd"))
    print(f"  CGC(纯净)−CGC(带模组): 持枪帧 {cg3s[1]['fps'] - cs[1]['fps']:+.1f} FPS（{abs(cg3s[1]['fps'] - cs[1]['fps']) / se_cc:.1f}σ），"
          f"单枪增量 {cg3_inc:.4f} vs {c_inc:.4f} ms（{cg3_inc - c_inc:+.4f}），"
          f"1% low {cg3s[1]['low1']:.1f} vs {cs[1]['low1']:.1f}")
    print(f"  1% low 帧 CGC/CGC纯净/TaCZ/AR纯净 {cs[1]['low1']:.1f} / {cg3s[1]['low1']:.1f} / "
          f"{ts[1]['low1']:.1f} / {acs[1]['low1']:.1f}（CGC纯净/AR纯净 {cg3s[1]['low1'] / acs[1]['low1']:.2f}×）")
    print(f"  配对中位数            CGC {c_med:.4f} / CGC纯净 {cg3_med:.4f} / TaCZ {t_med:.4f} / AR(O) {ao_med:.4f} / "
          f"AR(无O) {an_med:.4f} / AR(纯净) {ac_med:.4f} ms；"
          f"成本倒数 CGC {t_med / c_med:.2f}× / CGC纯净 {t_med / cg3_med:.2f}× / AR(含O) {t_med / ao_med:.2f}× / "
          f"AR(无O) {t_med / an_med:.2f}× / AR(纯净) {t_med / ac_med:.2f}×")
    print(f"  持枪帧变异系数        CGC {cs[1]['fps_sd'] / cs[1]['fps'] * 100:.2f}% / "
          f"CGC纯净 {cg3s[1]['fps_sd'] / cg3s[1]['fps'] * 100:.2f}% / "
          f"TaCZ {ts[1]['fps_sd'] / ts[1]['fps'] * 100:.2f}% / AR(纯净) {acs[1]['fps_sd'] / acs[1]['fps'] * 100:.2f}%")

    # 第 1、2 步间隔分析
    print("\n## 第 1、2 步间隔与性能")
    gaps = [r["gap"] for r in all_runs]
    print(f"  间隔（第1步结束→第2步开始）：min {min(gaps):.1f} / 中位 {statistics.median(gaps):.1f} / max {max(gaps):.1f} s")
    for key, label in (("fps2", "持枪帧数"), ("inc", "单枪渲染增量"), ("fps1", "空手帧数"),
                       ("dev_med_pct", "持枪帧偏离本端中位"), ("low1", "持枪 1% low"), ("low01", "持枪 0.1% low")):
        y = [r[key] for r in all_runs]
        print(f"  gap vs {label:<12}: Pearson {pearson(gaps, y):+.3f}，Spearman {spearman(gaps, y):+.3f}（n={len(all_runs)}）")
    clean = [r for r in all_runs if abs(r["z"]) < 1.5]
    g2 = [r["gap"] for r in clean]
    print(f"  剔除 |z|≥1.5 的点后（n={len(clean)}）：gap vs 持枪帧偏离中位 "
          f"Pearson {pearson(g2, [r['dev_med_pct'] for r in clean]):+.3f}，"
          f"Spearman {spearman(g2, [r['dev_med_pct'] for r in clean]):+.3f}")
    for label, prefix, _ in ENDS:
        sub = [r for r in all_runs if r["prefix"] == prefix]
        print(f"  {label:<26} gap {[round(r['gap'], 1) for r in sub]} | "
              f"fps2 {[round(r['fps2'], 1) for r in sub]} | "
              f"Pearson(gap,fps2) {pearson([r['gap'] for r in sub], [r['fps2'] for r in sub]):+.3f} "
              f"Spearman {spearman([r['gap'] for r in sub], [r['fps2'] for r in sub]):+.3f}")
    print(f"  持枪帧 >= 端中位 +10% 的离群点：")
    for r in all_runs:
        if r["dev_med_pct"] >= 10:
            print(f"    {r['prefix']} ({r['run']}): {r['fps2']:.1f} FPS（{r['dev_med_pct']:+.1f}%），"
                  f"间隔 {r['gap']:.1f}s，增量 {r['inc']:.4f} ms，z={r['z']:+.2f}")
    print("  第 5 次（严格间隔 >1 分钟）与 1–4 次：")
    for label, prefix, _ in ENDS:
        sub = [r for r in all_runs if r["prefix"] == prefix]
        r5 = [r for r in sub if r["run"] == 5][0]
        rest = [r for r in sub if r["run"] != 5]
        print(f"    {label:<26} 其余 {len(rest)} 次持枪均 {statistics.mean(r['fps2'] for r in rest):.1f}，"
              f"第5次 {r5['fps2']:.1f}（间隔 {r5['gap']:.1f}s）；"
              f"其余增量均 {statistics.mean(r['inc'] for r in rest):.4f}，第5次 {r5['inc']:.4f}")

    plot(cs, cg3s, ts, aos, ans, acs,
         (c_inc, c_inc_sd, c_med), (cg3_inc, cg3_inc_sd, cg3_med), (t_inc, t_inc_sd, t_med),
         (ao_inc, ao_inc_sd, ao_med), (an_inc, an_inc_sd, an_med), (ac_inc, ac_inc_sd, ac_med))
    plot_intervals(all_runs)


def setup_font():
    for f in (r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"):
        if os.path.exists(f):
            font_manager.fontManager.addfont(f)
    plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "DejaVu Sans"]
    plt.rcParams["axes.unicode_minus"] = False
    plt.rcParams["axes.spines.top"] = False
    plt.rcParams["axes.spines.right"] = False


def plot(cs, cg3s, ts, aos, ans, acs, cinfo, cg3info, tinfo, aoinfo, aninfo, acinfo):
    setup_font()
    fig, axes = plt.subplots(3, 1, figsize=(14, 16.4))
    fig.suptitle("六端对照 · Afterburner · n=5 · 不开光影", fontsize=14, x=0.02, ha="left")

    colors = [e[2] for e in ENDS]
    series = [cs, cg3s, ts, aos, ans, acs]

    def grouped(ax, xlabel, title, use_ft=False, fmt="{:.1f}"):
        n = len(STEPS)
        width = 0.14
        for k, (stats_list, color) in enumerate(zip(series, colors)):
            for i in range(n):
                s = stats_list[i]
                val = s["ft"] if use_ft else s["fps"]
                err = s["ft_sd"] if use_ft else s["fps_sd"]
                off = (k - 2.5) * width
                ax.barh(i + off, val, width * 0.92, xerr=err, color=color,
                        capsize=1.2, error_kw=dict(lw=0.5))
                ax.annotate(fmt.format(val), (val, i + off), xytext=(2, 0),
                            textcoords="offset points", va="center", fontsize=5.8)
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
        ax.set_xlim(0, top * 1.34)
        ax.set_xlabel(xlabel, fontsize=9)
        ax.set_title(title, loc="left", fontsize=11)
        ax.grid(axis="x", alpha=0.25)
        for i in range(1, n):
            ax.axhline(i - 0.5, color="#dddddd", lw=0.6, zorder=0)

    grouped(axes[0], "帧数 (FPS)", "A. 四步帧数（越高越好）")
    grouped(axes[1], "帧时间 (ms)", "B. 四步帧时间（越低越好）", use_ft=True, fmt="{:.3f}")

    ax = axes[2]
    perf = [
        ("空手基线帧数", cs[0]["fps"] / ts[0]["fps"], cg3s[0]["fps"] / ts[0]["fps"],
         aos[0]["fps"] / ts[0]["fps"], acs[0]["fps"] / ts[0]["fps"]),
        ("第一人称整帧", cs[1]["fps"] / ts[1]["fps"], cg3s[1]["fps"] / ts[1]["fps"],
         aos[1]["fps"] / ts[1]["fps"], acs[1]["fps"] / ts[1]["fps"]),
        ("第一人称 1% low", cs[1]["low1"] / ts[1]["low1"], cg3s[1]["low1"] / ts[1]["low1"],
         aos[1]["low1"] / ts[1]["low1"], acs[1]["low1"] / ts[1]["low1"]),
        ("单枪渲染成本倒数（中位数）", tinfo[2] / cinfo[2], tinfo[2] / cg3info[2],
         tinfo[2] / aoinfo[2], tinfo[2] / acinfo[2]),
    ]
    ys = np.arange(len(perf))
    h = 0.19
    plot_series = [(colors[0], "CGC（Oculus+Embeddium）", 1), (colors[1], "CGC（纯净渲染器）", 2),
                   (colors[3], "AR Lite（含 Oculus）", 3), (colors[5], "AR Lite（纯净渲染器）", 4)]
    for k, (color, label, idx) in enumerate(plot_series):
        off = (k - 1.5) * h
        ax.barh(ys + off, [p[idx] for p in perf], h, color=color, label=label)
        for y, p in zip(ys, perf):
            v = p[idx]
            ax.annotate(f"{v:.2f}×", (v, y + off), xytext=(2, 0),
                        textcoords="offset points", va="center", fontsize=6.5)
    ax.axvline(1.0, color=colors[2], ls="--", lw=1.2)
    ax.annotate("TaCZ 1.00×", (1.0, -1.05), xytext=(4, 0), textcoords="offset points",
                va="center", fontsize=9, color=colors[2])
    ax.set_yticks(ys)
    ax.set_yticklabels([p[0] for p in perf], fontsize=10)
    ax.set_ylim(len(perf) - 0.5, -1.3)
    ax.set_xlim(0, max(max(p[1], p[2], p[3], p[4]) for p in perf) * 1.35)
    ax.set_xlabel("相对 TaCZ 1.2.0 的性能（倍，越高越好）", fontsize=9)
    ax.set_title("C. 相对性能（TaCZ = 1.00×；含 Oculus 与纯净环境的关键端；单枪渲染成本倒数用配对增量中位数）",
                 loc="left", fontsize=11)
    ax.grid(axis="x", alpha=0.25)
    ax.legend(loc="lower right", frameon=False, fontsize=7.5)

    fig.legend(handles=[Patch(color=c, label=e[0]) for e, c in zip(ENDS, colors)],
               loc="upper right", ncol=3, frameon=False, fontsize=8)
    fig.tight_layout(rect=[0, 0, 1, 0.93])
    out = os.path.join(BASE, "测试数据总览-1-六端对比.png")
    fig.savefig(out, dpi=130)
    plt.close(fig)
    print(f"\n图已生成：{out}")


def plot_intervals(all_runs):
    setup_font()
    colors = {e[1]: e[2] for e in ENDS}
    labels = {e[1]: e[0] for e in ENDS}
    fig, axes = plt.subplots(3, 1, figsize=(12, 13.0), gridspec_kw={"height_ratios": [1, 1, 1]})
    fig.suptitle(f"第 1、2 步间隔与性能 / 离群点（n={len(all_runs)}，间隔 = 第 1 步结束 → 第 2 步开始）",
                 fontsize=14, x=0.02, ha="left")

    gaps = [r["gap"] for r in all_runs]
    r1 = pearson(gaps, [r["fps2"] for r in all_runs])
    rho1 = spearman(gaps, [r["fps2"] for r in all_runs])
    ax = axes[0]
    for prefix, color in colors.items():
        sub = [r for r in all_runs if r["prefix"] == prefix]
        ax.scatter([r["gap"] for r in sub], [r["fps2"] for r in sub], s=46, color=color,
                   label=labels[prefix], zorder=3)
    for r in all_runs:
        if r["dev_med_pct"] >= 10:
            ax.annotate(f"{r['prefix']} ({r['run']})：{r['fps2']:.1f} FPS / {r['gap']:.1f}s",
                        (r["gap"], r["fps2"]), xytext=(6, 4), textcoords="offset points", fontsize=8)
    ax.set_xlabel("第 1、2 步间隔 (s)", fontsize=9)
    ax.set_ylabel("第一人称 ak47 帧数 (FPS)", fontsize=9)
    ax.set_title(f"A. 间隔 vs 持枪帧数（Pearson {r1:+.2f}，Spearman {rho1:+.2f}）", loc="left", fontsize=11)
    ax.grid(alpha=0.25)
    ax.legend(fontsize=6.5, frameon=False, ncol=3)

    ax = axes[1]
    for prefix, color in colors.items():
        sub = [r for r in all_runs if r["prefix"] == prefix]
        ax.scatter([r["gap"] for r in sub], [r["dev_med_pct"] for r in sub], s=46, color=color,
                   label=labels[prefix], zorder=3)
    for r in all_runs:
        if r["dev_med_pct"] >= 10:
            ax.annotate(f"{r['prefix']} ({r['run']})：{r['dev_med_pct']:+.1f}% / {r['gap']:.1f}s",
                        (r["gap"], r["dev_med_pct"]), xytext=(6, -12), textcoords="offset points", fontsize=8)
    ax.axhline(0, color="#999999", lw=0.8, ls="--")
    ax.set_xlabel("第 1、2 步间隔 (s)", fontsize=9)
    ax.set_ylabel("持枪帧数偏离本端中位 (%)", fontsize=9)
    r2 = pearson(gaps, [r["dev_med_pct"] for r in all_runs])
    rho2 = spearman(gaps, [r["dev_med_pct"] for r in all_runs])
    ax.set_title(f"B. 间隔 vs 持枪帧数偏离中位（Pearson {r2:+.2f}，Spearman {rho2:+.2f}）", loc="left", fontsize=11)
    ax.grid(alpha=0.25)

    ax = axes[2]
    runs = sorted({r["run"] for r in all_runs})
    width = 0.11
    for k, (label, prefix, color) in enumerate(ENDS):
        sub = {r["run"]: r for r in all_runs if r["prefix"] == prefix}
        present = [n for n in runs if n in sub]
        vals = [sub[n]["dev_med_pct"] for n in present]
        xs = [runs.index(n) + (k - 2.5) * width for n in present]
        bars = ax.bar(xs, vals, width * 0.92, color=color, label=label)
        for x, n, v in zip(xs, present, vals):
            note = f"{sub[n]['gap']:.0f}s"
            ax.annotate(note, (x, v if v >= 0 else 0), xytext=(0, 3 if v >= 0 else -11),
                        textcoords="offset points", ha="center", fontsize=6)
    ax.axhline(0, color="#666666", lw=0.9)
    ax.set_xticks(range(len(runs)))
    ax.set_xticklabels([f"第 {n} 次" + ("" if n != 5 else "\n（严格 >1 min）") for n in runs], fontsize=9)
    ax.set_ylabel("持枪帧数偏离本端中位 (%)", fontsize=9)
    ax.set_title("C. 各端各次持枪帧偏离中位（柱上数字 = 第 1、2 步间隔秒数；离群点在第 3/4 次而非第 5 次）",
                 loc="left", fontsize=11)
    ax.grid(axis="y", alpha=0.25)
    ax.legend(fontsize=7, frameon=False, ncol=2, loc="upper left")

    fig.tight_layout(rect=[0, 0, 1, 0.95])
    out = os.path.join(BASE, "测试数据总览-2-间隔与性能.png")
    fig.savefig(out, dpi=130)
    plt.close(fig)
    print(f"图已生成：{out}")


if __name__ == "__main__":
    main()
