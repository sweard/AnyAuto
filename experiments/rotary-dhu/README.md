# AnyAuto Debug 旋钮与底栏切换实验

[调试补丁](debug.patch) 基于 `3a2fa97`，对应 X9 Ultra 上测试的独立包 `com.zole.anyauto.debug`。补丁只在独立副本中使用。它会启用调试、切换包名和 Provider 标识，并使用 Android SDK 36。正式构建不会加载该目录。

## 在仓库根目录复现

需要 JDK 17 或更高版本、Python 3 和 Git。以下命令在临时目录还原测试源码并运行本地测试，无需连接设备。

```bash
set -eo pipefail
lab="$PWD/experiments/rotary-dhu"
work="$(mktemp -d)"
git archive 3a2fa97 | tar -x -C "$work"
(
  cd "$work"
  git apply "$lab/debug.patch"
  mkdir classes
  source_dir=src/com/mag/anyauto
  javac --release 17 -d classes "$source_dir"/{FocusTarget,PanExit,RotaryRows}.java "$lab"/{PanExitTest,Replay}.java
  java -ea -cp classes com.mag.anyauto.PanExitTest
  python3 "$lab/replay.py" | java -cp classes com.mag.anyauto.Replay
)
echo "$work"
```

如需生成独立 APK，可在上述临时目录执行 `./build.sh`。构建需要 Android SDK 36 和 Build Tools 36.0.0。已安装调试包的覆盖更新需要原调试密钥。仓库不包含密钥。

## DHU 记录与限制

2026-12-18 使用 Find X9 Ultra、Android Auto 18.1、DHU 2.0、800 × 480、160 dpi 和旋钮模式，在高德车联首页验证。

- 旋转通过 Shizuku 用户服务读取投屏服务的旋转日志。当前解析器依赖这版宿主的事件格式与每格重复次数。回放样本只包含数值和相对时间。未验证真实车机或长期耗电。
- 焦点已在底部才开始释放时，首次下拨已由宿主转为滚动回调，需要多拨一次。调试版改为向下移动落底时提前停止旋转读取、取消点击并暂时移除平移按钮 3.2 秒。这会影响落底后的立即确认与旋转。
- 三次从「路况」再次下拨后，底栏均取得焦点，未观察到误点。一次间隔约 4 秒。底栏旋转可切换启动器与麦克风。上拨回到地图，再上拨恢复青框，正反旋转可继续移动焦点。
- 交还焦点时中央箭头仍在，未收到自动退出平移回调。手动确认右下角平移按钮才收到退出回调。切换消息页会暂时遮住地图，未采用。
- 连续缩放问题仅复现。选中「＋」或「－」后，第一次按确认收到 `pan mode false` 并缩放一次，第二次按确认收到 `pan mode true` 并恢复青框，未再次缩放。尚未实现连续缩放。
