# AnyAuto

[![Download APK](https://img.shields.io/github/v/release/sweard/AnyAuto?label=download%20APK&logo=android&color=success)](https://github.com/sweard/AnyAuto/releases/latest)
[![Support on Ko-fi](https://img.shields.io/badge/support-Ko--fi-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/forsblomdev)

## 0.17.2 · 高德地图车联版与旋钮适配

- **车联界面**　自动模式优先打开高德车联版。若当前高德版本不兼容，可手动切回手机版。
- **智能焦点**　在平移模式下，旋转旋钮或左右拨动可按分区切换控件，上下拨动按位置跳转。「退出导航」和「取消」可分别选中。连续按下可重复缩放。
- **空闲唤醒**　停顿后可直接拨动或旋转旋钮唤醒焦点。读取频率随空闲时间降低，20 秒后停止轮询。
- **返回系统栏**　焦点到达边界后，朝 Android Auto 底栏或侧栏再拨一次即可释放焦点，不会点击当前控件。

旋转和唤醒依赖 Android Auto 版本及车机支持。已安装旧版 0.17.2 的 GitHub 用户请[手动下载通用 APK](https://github.com/sweard/AnyAuto/releases/download/v0.17.2/AnyAuto-0.17.2-universal.apk)（32 位和 64 位均适用）。

**Amap rotary controls.** On compatible hosts, turn or nudge the knob to wake smart focus and move between controls in Amap’s car layout. Nudge toward the Android Auto bar at the edge to release focus. Polling stops after 20 seconds of inactivity. If you already use the earlier GitHub build of 0.17.2, [install the replacement APK manually](https://github.com/sweard/AnyAuto/releases/tag/v0.17.2).

## Overview

<p align="center"><img src="docs/icon.svg" alt="AnyAuto icon" width="128"></p>

AnyAuto puts **ordinary phone apps on the Android Auto screen**: a browser, a video app,
Settings, or anything else with a launcher icon. You don't change the apps. AnyAuto runs them
on a car-sized virtual display and draws it onto the car screen. Touch screens work as you'd
expect, and cars with a rotary knob or a touchpad get a pointer.

AnyAuto follows the phone’s system language on both screens. The default is English,
with Simplified Chinese available for Chinese (Simplified) locales. Mirrored apps
keep their own language settings.

It uses [Shizuku](https://shizuku.rikka.app/), so you don't need root or a computer in the
car. No account, no analytics. The GitHub edition can check for updates when you open it.
The Play edition uses Google Play for updates.

**[Download the APK](https://github.com/sweard/AnyAuto/releases/latest)** from the latest release.

<p align="center"><img src="docs/screenshots/car-video.png" alt="YouTube playing Big Buck Bunny full screen on the Android Auto screen through AnyAuto, with AnyAuto's navigation bar (Back, Apps, Keyboard, Close, Hide) at the left" width="800"></p>

<p align="center"><em>YouTube on the Android Auto screen, with AnyAuto's navigation bar at the left.
Video: <a href="https://peach.blender.org/">Big Buck Bunny</a> © Blender Foundation, CC BY 3.0.</em></p>

<p align="center">
  <img src="docs/screenshots/phone-home.png" alt="AnyAuto's home screen: Shizuku is running, seven apps chosen for the car, each with a Try button" width="260">
  &nbsp;
  <img src="docs/screenshots/phone-picker.png" alt="Choose apps: search at the top, the apps in the car ticked, other apps below" width="260">
</p>

<p align="center">
  <img src="docs/screenshots/car-app.png" alt="Firefox showing a Wikipedia page on the Android Auto screen, with AnyAuto's navigation bar at the left" width="400">
  &nbsp;
  <img src="docs/screenshots/car-dashboard.png" alt="Android Auto's dashboard with the app in AnyAuto's card on the left and the media card on the right" width="400">
</p>

<p align="center"><em>The apps you chose, a browser on the car screen, and AnyAuto on the Android Auto dashboard.</em></p>

## What you need

- An Android phone with Android 10 or newer.
- **[Shizuku](https://shizuku.rikka.app/)**, installed and running. On Android 11 and newer it
  starts on the phone itself; Android 10 needs a computer after every reboot. On a rooted phone
  with Android 13 or older, start Shizuku with Wireless debugging, not with root. Shizuku forks
  work too, also ones with their own package name such as
  [Shevery](https://github.com/HmnDev-Tech/shevery).
- **[UnknownAuto](https://github.com/GitMag/UnknownAuto)**. Android Auto only runs car apps
  installed from Google Play, and UnknownAuto installs AnyAuto so that it counts as one.

## Install and set up

If you installed AnyAuto from Google Play, skip to step 3. For the GitHub edition,

1. Download **AnyAuto-&lt;version&gt;-universal.apk** from the
   [latest release](https://github.com/sweard/AnyAuto/releases/latest) on the phone.
2. Open UnknownAuto, tap **Load APK or XAPK…**, pick the APK and tap **Install**.
3. Start Shizuku: follow *Set up Shizuku* in
   [UnknownAuto's README](https://github.com/GitMag/UnknownAuto#set-up-shizuku-once). No
   computer is needed, but Shizuku has to be started again after every reboot.
4. Open AnyAuto, tap **Allow** on the Shizuku card and choose **Allow all the time**.
5. Tap **Choose apps** and tick the apps you want in the car.
6. If AnyAuto isn't in Android Auto's launcher, add it under Android Auto settings →
   *Customize launcher*.

AnyAuto's home screen shows a card whenever something still needs doing.

**Updates**

- The GitHub edition checks [sweard/AnyAuto](https://github.com/sweard/AnyAuto/releases)
  when you open it, at most once an hour. Turn off **Check for updates automatically** in
  the ⋮ menu to use manual checks only. When the update is ready, tap **Update**, then
  **Install** in UnknownAuto.
- The Play edition has no in-app APK updates. Use **⋮ → View on Google Play**.
- Both releases use `com.zole.anyauto`. Google Play signs installed APKs with its app signing
  key. If the certificate differs from the GitHub APK, Android blocks cross-channel updates.
  The two editions cannot be installed side by side in the same profile.

## Use

**On the phone:** **Try** next to an app opens it at car size on the phone, so you can check it
before a drive. The ⋮ menu has the settings and **Help**.

**In the car:** open AnyAuto and pick an app. AnyAuto's navigation bar runs down the side of the
car screen:

- **Back:** the app's Back.
- **Apps:** pick another app.
- **Keyboard:** opens or closes the keyboard for the selected text field. Tapping a text field
  opens it too.
- **Close:** closes the app, like swiping it away in Recents.
- **Hide:** the app gets the whole width. Android Auto's round button at the top brings the bar
  back.

The app fills the car screen edge to edge, also beside the media card in Android Auto's split
screen. Android Auto's round button floats over it and hides by itself after a few seconds; to
keep it out of the app's way, turn off ⋮ → **Full screen in the car**.

After adding Amap, choose **⋮ → Amap display mode** on the phone. **Auto** tries the
installed Amap app’s built-in UCar layout first and falls back to the regular phone
layout if the entry is missing or Android rejects the launch. **Car** requires UCar.
Choose **Phone** if the car layout opens but does not work on your version of Amap.
The choice applies the next time you open Amap in the car or tap **Try**. No separate
map app or CarLife connection is needed. For use while the phone is locked, select
**⋮ → Phone screen → Smart mode (experimental)**.

Apps made only for portrait (Bilibili and others) are stretched to fill the car screen on
Android 15 and newer. To have them upright in a column in the middle instead, turn off
⋮ → **Stretch portrait apps**. On Android 15 this is set app by app for the apps you chose, and
counts from the app's next start: if an app that was already open still stands in a column, tap
**Close** on the car screen and open it again.

Video blurry on a small car screen? Choose ⋮ → **Display resolution**, such as 720p or 1080p.
Apps then draw at that size and AnyAuto scales the picture down to the car screen, so YouTube and
other video apps pick a sharper quality. Buttons and text stay the same size. Higher resolutions
make the phone work harder. **Car native**, the default, draws at the car screen's own size.

Settings in ⋮: the bar on the left or right, full screen, stretching portrait apps, the display
resolution, the keyboard on the car screen or the phone, keeping the phone's screen on, and
pointer buttons for a knob.

### Cars without a touch screen

**Smart focus (Android 11+)**. Choose the global mode in **⋮ → Smart focus**.
The mode button next to each chosen app overrides it for that package. Select
**Follow global setting** to inherit future changes. An existing free-pointer choice for Amap
is retained as an override. Enable the accessibility service in Android settings
to use control selection.

* **Auto** (default) prefers the cyan outline. It uses the white ring when the
  service is disconnected or the app window has no usable controls after retries.
* **Smart focus** uses only the outline. If no target is found, pressing won't tap.
* **Free pointer** uses only the ring and skips control scanning.

Smart focus looks for editable fields and controls that expose a click action.
It groups nested copies of a button, prefers individual actions in a toolbar and
skips targets covered by controls in front. Left and right prefer the same row.
Up and down prefer the same column. A partial scan is retried before movement
and cannot authorize a tap. If an app exposes several actions as a single
control, switch to **Free pointer** to reach them individually.

On recognized Amap car screens, nudge left or right for the previous or next
control. This walks the left panel before the right one. Up and down still
move by position. Each route gets one stop for its duration and distance.
To end navigation, select the × and re-enter pan mode. Check the outline
before pressing. **Exit navigation** and **Cancel** have separate outlines
when Amap exposes both labels in the confirmation bar.

Enter pan mode (✥) to highlight the nearest control. Amap alone gives priority
to its search bar, including in a landscape side panel, and avoids starting
on the divider. Nudge the knob to move the highlight and press
to confirm. The Pointer arrows work too. In Try, use the D-pad and Enter.

On **Amap's car screen**, pressing a highlighted control such as + or −
temporarily replaces ✥ with a check mark. Press again to repeat. Moving the
highlight or confirming restarts the three-second timer. A change to the
window or controls, a phone keyboard or loss of host focus can end it early.
Search fields keep their normal keyboard behavior.

In pan mode, you can still click the last control. Nudge again toward the
Android Auto bar to release focus without clicking. For a side bar, use the
first control for left and the last for right. If the layout is unknown,
push down at the bottom. The car may need another push to reach the bar.
While the check mark is visible, a nudge toward the bar ends repeat mode.

On compatible hosts you can also turn the knob to step between Amap controls.
During active smart focus on Amap's car screen, Shizuku reads Android Auto's
projection diagnostics locally for movement, bar position and focus loss.
Polling slows as you pause and stops after 20 seconds. While pan mode is
idle, a listener filtered to Android Auto's UID and two log tags can trigger
a check for fresh movements. No diagnostic dump or log text is saved.
This depends on the host's log format. The desktop head unit tests used
Android Auto 18.1 at 160 and 220 dpi. If the host drops input, return focus
to the map and re-enter pan mode.

With **Keyboard → On the phone**, unlock the phone while parked before opening
Amap search. On Android 13+ smart focus tries to refocus the visible phone task
before tapping search. It retries once if the same editor still has focus and
the keyboard hasn't appeared. On Android 17+ switching keyboard location can
briefly interrupt the picture while AnyAuto recreates the virtual display.

After 10 seconds of inactivity in pan mode, the car toolbar offers **Confirm** for
up to 20 more seconds. This action checks the window and control bounds again.
Leaving pan mode alone after the timeout does not click anything. If the outline
disappears, select the control again.

Recovery is automatic while smart focus is enabled. On phone app start, car connection
or opening an app using focus, AnyAuto waits three seconds for Android to bind the service.
If it is still enabled but disconnected, Shizuku can temporarily remove and
restore this installation's service in the enabled accessibility services list.
Recovery skips free pointer mode and disabled services. If the system refuses
the restore or the list changes during recovery, manually re-enable the service
in Android settings.

A short read failure triggers two retries. A highlighted target must still match
in the same window at confirmation. If the window disappears, reopen the app from **Apps**. To move freely,
scroll at the edge, use the navigation bar or use continuous touchpad gestures,
choose **Free pointer**. You can switch back without granting access again
or turn off the accessibility service in that menu.

The service reads control bounds on demand only for the current app on AnyAuto's
virtual display. It skips password nodes. For Amap it also checks view IDs
and whether a candidate has a label. Only Amap checks for a phone keyboard
window, without reading its controls. Focus positions stay in memory and are
cleared on app changes. No view text is stored or sent.

With a rotary knob (such as BMW's iDrive) or a touchpad, select Android Auto's pan button
(✥, bottom right) and press it. In free pointer mode a ring appears on the app:

- **Move:** push the knob, or slide on the touchpad. Quick pushes the same way go further.
- **Click:** press the knob. For the next click, press the pan button again.
- **Scroll:** push past the top or bottom edge.
- **AnyAuto's bar:** push the ring into the bar and it lands on a button; up and down go from
  button to button.
- **Back:** the car's Back button. Android Auto's buttons at the top also get **Apps**.

After 10 seconds without the knob, the ring goes away. Pressing the pan button then clicks
nothing; press it again to get the ring back.

**No pan button?** Some wireless adapters tell Android Auto that the car has a touch screen, so
✥ never shows. Turn on ⋮ → **Pointer buttons (knob)** in AnyAuto. Android Auto's buttons at
the top then get **Pointer** (✥); push the knob up to reach them. Press Pointer, and they
become **Tap**, **Done** and four arrows: turn the knob to an arrow and press to move the ring
(quick presses go further), then press **Tap** to click there. An arrow at the edge scrolls, and
the ring goes into AnyAuto's bar like above. **Done** brings the usual buttons back. After
10 seconds without the knob, Android Auto puts the focus back on **Tap**.

## Good to know

- **The phone's screen:** on many phones the car screen runs on its own, and you can use the
  phone as usual. On some (Android 17 on a Pixel, for example) the car screen would sleep with
  the phone, so AnyAuto keeps the phone awake with its screen off. That's on purpose, and the
  phone goes back to normal when you leave AnyAuto. To use the phone meanwhile, turn on
  ⋮ → **Phone screen** → **Keep screen on**.
  **Smart mode** (experimental) leaves an unlocked phone alone. On a shared display group,
  after a secure lock it attempts to resume the car display and blank the phone panel.
  Press power once while the panel is dark and wait for the lock screen to authenticate.
  The car view may pause briefly and the phone may light up during transitions.
  Smart mode preserves your choice under **Keyboard**. With **On the phone**, unlock the
  phone while parked, then select the text field on the car screen. Lock the phone again
  to resume panel blanking. Devices with a separate car display group
  already let the phone sleep independently.
- **Apps on the car screen skip the phone's lock,** like Android Auto's own apps.
- **Some apps show black:** apps that protect their windows, such as banking apps, Netflix and
  other DRM video, and Chrome incognito tabs. YouTube works.
- **Portrait-only apps** show upright in a column in the middle on Android 14 and older. Android
  15 and newer stretch them to fill the car screen (⋮ → **Stretch portrait apps**). On Android 15
  AnyAuto does it with Android's own per-app compatibility option, which only affects screens that
  ignore an app's orientation, such as the car screen; turning the setting off takes it off again.
- **AnyAuto is listed as a navigation app** because only those get the whole car screen. It
  never starts navigation, so Google Maps keeps your directions.
- **GrapheneOS and some custom ROMs can't list AnyAuto.** Android Auto accepts a car app only
  when the install was started by Google's package installer (`com.google.android.packageinstaller`).
  These ROMs ship the AOSP installer (`com.android.packageinstaller`) instead, so the Google Play
  mark is ignored and *Unknown sources* doesn't cover this kind of app — AnyAuto never appears,
  and UnknownAuto can't fix it. Without root the only ways in are to put your own build on a
  Google Play internal-testing track, or to use a developer head unit (such as AAWireless's
  developer mode).

**Drive safely.** AnyAuto doesn't lock anything while the car is moving. Use video and other
distracting apps only when the car is parked, and follow the traffic laws where you drive.

## How it works

```
Android Auto (car screen)                AnyAuto app process              Shizuku process (shell user)
 NavigationTemplate surface ──Surface──▶ MirrorScreen ─▶ Mirror ──AIDL──▶ DisplayService
 taps, drags, flings, pinches, knob ───▶ Touch / pointer → MotionEvents ─▶ inject into the display
                                                                          VirtualDisplay (trusted, public,
                                                                          always unlocked, own focus)
                                                                          └─ any app, started on it
 Compositor (GL): the display's frames → the visible part of the car surface
```

- **Shizuku** gives AnyAuto's `DisplayService` the shell user's rights, which it needs to make a
  *trusted* virtual display that other apps can start on, and to inject input into it (like
  scrcpy's `--new-display`).
- **No video encoding:** the display draws straight into Android Auto's surface, through OpenGL,
  into the part of the car screen you can see.
- **Input:** Android Auto gives a navigation app gestures, not raw touches (a tap point, scroll
  distances, flings and pinch steps), and AnyAuto turns them back into touches. A knob or
  touchpad only reaches the app in Android Auto's pan mode, so AnyAuto draws its own pointer
  there.
- **Keyboard:** *local* opens the keyboard on the car screen. *Fallback display* routes it
  to the phone.
- **The phone's screen:** where the virtual display shares the phone's display group, AnyAuto
  keeps the phone awake and powers off only the phone's own panel.

## Build

With the plain Android SDK tools (no Gradle; build-tools 35 and the android-35 platform):

```
./build.sh            # build anyauto.apk
./build.sh install    # build, adb install -r, then open it (ANDROID_SERIAL picks the device)
```

The first build downloads the libraries into `libs/` and creates a signing key in `keys/`. An APK
you build yourself has your own key, so it can't update the release APK: uninstall that first.
The desktop head unit doesn't need UnknownAuto; a plain `adb install` is enough there.

`src/com/mag/anyauto/` holds the phone app and the Shizuku service, `src/com/mag/anyauto/car/`
the Android Auto side. Logs: `adb logcat -s AnyAuto AnyAuto.shell AnyAuto.car`.

### Release builds

Use JDK 21, Android SDK 36 and Build Tools 36.0.0. Set `JAVA_HOME` and `ANDROID_HOME`.
Both commands use committed sources from `HEAD` and the same private signing JSON.
Keep the key outside version control.

```sh
bash tools/build-play-aab.sh . /path/to/signing-key.json AnyAuto-0.17.2.aab
bash tools/build-play-aab.sh --github-apk . /path/to/signing-key.json AnyAuto-0.17.2-universal.apk
```

Use the actual version name in the output filenames. For GitHub, publish the universal
APK as `AnyAuto-<version>-universal.apk` under tag `v<version>`. The release builder
selects the update channel before compilation. Plain `./build.sh` builds use the local
channel with in-app updates disabled.

## Support

AnyAuto is free and stays free. If it got your apps into the car and you'd like to say
thanks, you can [buy me a coffee on Ko‑fi](https://ko-fi.com/forsblomdev).

## License

Copyright (C) 2026 GitMag

AnyAuto is free software: you can use, study, share and change it under the terms of the
[GNU General Public License, version 3](LICENSE). If you distribute AnyAuto or a modified
version of it, you must make its source code available under the same license.

The libraries built into the APK keep their own licenses: AndroidX and the Car App Library
(Apache-2.0), and the Shizuku API (Apache-2.0).
