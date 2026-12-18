# 高德车联首页返回键与 Android Auto 平移按钮动态定位

[独立调试补丁](debug.patch) 基于 `5a17e29`，完整还原实测的 `com.zole.anyauto.debug`（0.17.2，23）。它包含实验版的旋钮处理、诊断日志和调试构建配置，仅应用到临时源码副本。正式构建不加载这个目录。

在高德车联首页进入平移模式后，按 DHU 的退格键（`dpad back`）尝试退出平移。搜索、路线等子页继续向高德转发返回键。焦点在车机底栏时，宿主可能自行处理返回键。

## 在仓库根目录复现

需要 Bash、Git、JDK 17 或更高版本及 Python 3。以下测试不连接手机。

```bash
set -eo pipefail
lab="$PWD/experiments/dynamic-pan"
work="$(mktemp -d)"
git archive 5a17e292870e6e4f8df8ea37bbe9e49c06455bca | tar -x -C "$work"
(
  cd "$work"
  git apply "$lab/debug.patch"
  mkdir classes
  src=src/com/mag/anyauto
  rotary=experiments/rotary-dhu
  javac --release 17 -d classes "$src"/{FocusTarget,StepOrder,UcarTargets,SmartFocus,PanExit,RepeatWindow,RotaryRows,PanIcon}.java \
    tests/{UcarTargetsTest,SmartFocusTest}.java "$rotary"/{PanExitTest,Replay}.java "$lab"/*.java
  for test in PanIconRegression BackPageTest UcarTargetsTest SmartFocusTest PanExitTest RepeatTest; do
    java -ea -cp classes "com.mag.anyauto.$test"
  done
  python3 "$rotary/replay.py" | java -ea -cp classes com.mag.anyauto.Replay
)
echo "$work"
```

可在临时目录运行 `java -cp classes com.mag.anyauto.PanIconTest /path/to/window.png` 检查自备导航窗口截图。构建调试 APK 使用临时目录的 `./build.sh`，需要 Android SDK 36 和 Build Tools 36.0.0。覆盖安装需要相同的调试密钥。仓库不含密钥、截图或 APK。

## DHU 验证

2026-12-18 使用 Find X9 Ultra、Android Auto 18.1、DHU 2.0 旋钮模式和高德车联首页。

### 方法

- `PanWindow` 在首页按返回时通过 Shizuku 查找投屏服务当前有焦点的导航模板，核对调试版组件、窗口名称、所属 UID、逻辑屏和合成屏。只读该窗口的像素，不读手机主屏，不保存图像。再次核对窗口后才允许发送触摸。
- `PanIcon` 在导航窗口内查找四向箭头、圆形背景和焦点环的组合。不假设左右位置，不按整屏宽高比例换算。图标不可见、多个候选、窗口变化或识别超时时不点，最多重试一次。
- DHU 截图用于对照，运行中的调试版不依赖电脑识别图像。成功要求收到 `pan mode false`，地图不跳页，青框及中央四箭头消失，随后左转可切换车机按钮。

### 结果

| DHU | 导航窗口 | 整屏按钮中心 | 调试版窗口内坐标 | 首页返回 |
| --- | --- | --- | --- | --- |
| 800×480，160 dpi | 800×400 | (756, 356) | (756, 356) | 19:34:04.504 返回，19:34:05.054 退出，约 550 ms |
| 1280×720，220 dpi | 1170×720 | (1219, 659) | (1109, 659) | 19:32:43.911 返回，19:32:44.417 退出，约 506 ms |
| 1280×720，160 dpi | 1190×700 | 进入前 (130, 660) | 进入后图标隐藏 | 19:33:19 返回，两次未命中，未点击，仍在平移 |

宽屏 160 dpi 下，焦点有时会切到侧栏，只有收到应用返回回调的轮次才计入上表。能通过 DHU 画面定位进入前的左下角图标，但图标在平移时被隐藏。刷新工具栏、[保持按钮可见的标记](https://developer.android.com/reference/androidx/car/app/model/Action#FLAG_IS_PERSISTENT)和按下后取消手势都未能让按钮可靠重现。最终包不使用取消手势、不沿用历史坐标，未找到按钮时拦截退出引起的误点。不要把青框消失当作成功退出。

本地通过 [图标回归测试](PanIconRegression.java)、BackPageTest、UcarTargetsTest、SmartFocusTest、PanExitTest、RepeatTest 和六组旋转记录回放。仅验证当前 Android Auto 版本和上述 DHU 配置。需要 Shizuku 和智能焦点，依赖宿主诊断格式、窗口可读权限及按钮外观。未验证奥迪实车。仅适合调试。

当次实测 APK 的 SHA-256 为 `96e521d11f2273f2510efa1bfcc40e83f1e81d4edd1e8d8a2ee7b22a0b6b19b4`。
