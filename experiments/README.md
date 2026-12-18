# AnyAuto 旋钮与智能焦点实验

这些实验独立于正式构建。使用完整 Git 克隆，准备 Bash、Python 3.9+ 和 JDK 17+。构建 APK 还需要 Android SDK 36 和 Build Tools 36.0.0，可用 `ANDROID_HOME` 和 `JAVA_HOME` 指定位置。以下命令从仓库根目录运行。

## 独立样例

在对应目录执行 `bash build.sh`。脚本从历史提交导出依赖源码到临时目录，并在本地生成调试密钥。请妥善保管密钥，覆盖安装时需要相同签名。

| 目录 | 实验 | 源码基线 |
| --- | --- | --- |
| [rotary-lab](rotary-lab) | 旋钮事件和系统输入校准 | `e9e14f9` |
| [rotary-step-lab](rotary-step-lab) | 左右遍历、上下空间跳转、分区与按钮拆分 | `e9e14f9` |
| [rotary-list-lab](rotary-list-lab) | 原生列表回调 | `3a2fa97` |
| [rotary-reset-lab](rotary-reset-lab) | 三项列表复位 | `3a2fa97` |
| [rotary-rail-lab](rotary-rail-lab) | 不同导航栏位置的焦点交还 | `3a2fa97` |

两个列表样例读取 [home.csv](rotary-step-lab/x9u-zones/home.csv) 中的控件矩形。分区补丁只在独立副本使用，`debug.py` 会更改该副本的包名和构建设置。

```bash
lab="$PWD/experiments/rotary-step-lab/x9u-zones"
work="$(mktemp -d)"
git archive e9e14f9 src res build.sh AndroidManifest.xml tools | tar -x -C "$work"
git -C "$work" apply "$lab/zones-debug.patch"
cp -R "$lab"/{check,test.sh,debug.py} "$work/"
(cd "$work" && bash test.sh && python3 debug.py)
```

## 还原 AnyAuto Debug

[restore.sh](rotary-log-lab/restore.sh) 在新目录中按顺序应用补丁，复用 [rotary-dhu](rotary-dhu) 和 [dynamic-pan](dynamic-pan) 两份基线。调试包名为 `com.zole.anyauto.debug`，带有诊断日志及实验入口，仅供测试。

```bash
work="$(mktemp -d)"
bash experiments/rotary-log-lab/restore.sh rotate-wake-debug "$work/app"
echo "$work/app"
```

| 可选版本 | 内容 |
| --- | --- |
| `debug`、`pan-debug` | 旋转读取、底栏交还 |
| `zoom-debug`、`repeat-debug`、`back-debug` | 原生缩放按钮、连续确认、首页返回 |
| `dynamic-debug`、`rail-debug` | 平移图标定位、导航栏方向 |
| `cpu-debug`、`wake-debug`、`rotate-wake-debug` | 轮询开销、空闲后拨动及旋转唤醒 |

## 离线检查

```bash
cd experiments/rotary-log-lab
python3 -B -m unittest test_dhu_focus
python3 -B verify.py
bash test-rotate-wake.sh
bash test-reader.sh
```

以上检查覆盖 DHU 输入焦点判断、68 次旋转回放、调试版唤醒及正式代码的自适应轮询。依赖原始截图或日志的 `PanMemoTest.java`、`CheckScreens.swift` 和 `rotary-reset-lab/verify.py` 需重新采集数据。仓库不含这些记录。

## DHU 输入焦点

仅在静止测试环境使用。先启用 Android Auto 音响主机服务器，退出占用该端口的 DHU。在仓库根目录执行以下命令，将 `ANDROID_SERIAL` 设为目标设备序列号。

```bash
adb -s "${ANDROID_SERIAL:?Set ANDROID_SERIAL first}" forward tcp:5299 tcp:5277
python3 -B experiments/rotary-log-lab/dhu_focus.py --serial "$ANDROID_SERIAL" --output "$(mktemp -d)"
adb -s "$ANDROID_SERIAL" forward --remove tcp:5299
```

手动进入调试版的平移模式。输入 `state` 查看状态，`l`、`r` 模拟旋转，`L`、`R`、`u`、`d` 模拟拨动，`ms85 L r` 测试先左拨再右旋，`quit` 退出。检测到调试版可见但失焦时，脚本尝试一次 `focus video on` 并重新检查。状态不明时跳过该组输入。`toolbar` 前缀跳过地图检查，仅供操作原生工具栏。

`controllers/` 保存早期手动控制脚本，部分支持点击和返回，未做窗口检查。`emu-wake.py` 仅适用于隔离模拟器。DHU 结果不能代表实车表现。
