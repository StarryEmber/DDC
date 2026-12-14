<!-- markdownlint-disable MD033 MD041 -->
<p align="center">
  <img alt="DDC" src="./docs/icon.png" width="128" height="128" />
</p>

<div align="center">

# DDC

<!-- prettier-ignore-start -->
<!-- markdownlint-disable-next-line MD036 -->
_Day Day Check · 手游月卡与每日任务的打卡提醒_
<!-- prettier-ignore-end -->

[![license](https://img.shields.io/github/license/StarryEmber/DDC)](https://github.com/StarryEmber/DDC/blob/main/LICENSE)
[![release](https://img.shields.io/github/v/release/StarryEmber/DDC?label=release)](https://github.com/StarryEmber/DDC/releases/latest)
[![platform](https://img.shields.io/badge/platform-Android%206%2B-blue)](https://github.com/StarryEmber/DDC)
[![apk](https://img.shields.io/badge/APK-80%20KB-lightgrey)](https://github.com/StarryEmber/DDC/releases/latest)
[![commit activity](https://img.shields.io/github/commit-activity/m/StarryEmber/DDC)](https://github.com/StarryEmber/DDC/commits/main)

纯 Java 写的 Android 小应用，不用 Gradle、不引 AndroidX，装完就是本地一个列表。

</div>

## 使用须知

这是一个**还在迭代**的小工具，功能按需要往里加，界面也会跟着版本调整。

它只做一件事：提醒你每天把几款手游的月卡领了、每日任务清了。**不做自动签到**，那要操控游戏本身，有风险。

遇到问题或者想加功能，来 [Issues](https://github.com/StarryEmber/DDC/issues) 说一声。

所有截图都是真机直接截的，只裁掉了顶部状态栏，没有补画。

## 下载

前往 [Releases](https://github.com/StarryEmber/DDC/releases/latest) 下载最新的 `DDC-x.y.apk`，传到手机上点开安装。

- 首次安装需要允许「安装未知应用」
- 首次启动会弹一次「此应用专为旧版 Android 系统打造」，点确定即可（`targetSdkVersion` 故意压低的代价）
- 覆盖安装不会丢数据

## 功能一览

- **多游戏**：想加几个加几个，名字、买卡日、天数、每天奖励都能填
- **两条独立的线**：每个游戏可以分别开「月卡」和「每日任务」，两个都开就显示两个按钮，互不影响
- **分开查看**：记录和统计都能在顶部切「全部 / 月卡 / 每日任务」，只看其中一类
- **打卡**：点「月卡」记为今日已领，点「任务」记为今日完成，再点一次取消
- **一屏看完**：今天还差几项、每张月卡剩几天、连续几天、漏了几天
- **本月记录**：31 格日历，做完了实心、漏了一部分半墨、全漏空心、今天底下一条黄
- **点格子补记**：点某一天，每个游戏都有「月卡 / 任务」两个可点的块，漏了的补上，记错的取消
- **按游戏看日历**：记录页顶部可以切「全部 / 单个游戏」，只看一个游戏的记录
- **查看前几个月**：记录页「上月 / 下月」翻月份，最多能往回看 12 个月；再早的月份空着，没数据
- **统计页**：全勤天数、漏签项数、完成率，以及每个游戏的完成率条；月卡和每日任务各占一行，连续天数分开算
- **定时通知**：每天固定时间（默认 21:00，可改）弹通知，正文分两行列出没做的
- **通知里直接打卡**：通知展开后有「月卡全领」「任务全做」，不用进 App
- **到期提醒**：月卡剩 3 天以内加重显示，过期写「月卡到期」
- **续 30 天**：长按菜单里，没过期顺延，过期了从今天重新起算
- **一键进游戏**：绑定应用后，每行有「进入」，点一下直接开游戏
- **拖动排序**：按住行首的三条短线上下拖，松手保存
- **从已安装应用导入**：勾选即添加，名字和包名自动带出
- **滚轮改时间**：改提醒时间用滚轮，滑一下自动吸附
- **明暗切换**：首页右上角一个半明半暗的圆点，点一下切深浅，选择会记住；不点就跟随系统
- **重启不丢**：开机后提醒自动重排

## 截图

| 打卡 | 记录 |
| --- | --- |
| ![打卡](docs/screen-light.png) | ![记录](docs/screen-records.png) |
| ![补记](docs/screen-day.png) | ![单游戏](docs/screen-game.png) |

| 按任务看记录 | 按月卡统计 |
| --- | --- |
| ![按任务看记录](docs/screen-records-task.png) | ![按月卡统计](docs/screen-stats-card.png) |

| 改提醒时间 | 深色 |
| --- | --- |
| ![滚轮](docs/screen-time.png) | ![深色](docs/screen-dark.png) |

| 统计 |
| --- |
| ![统计](docs/screen-stats.png) |

## 开发者指南

### 自己打包

不需要 Gradle，也不需要 Android Studio，只用到 aapt + javac + dx：

```bash
apt-get install -y openjdk-21-jdk-headless aapt zipalign apksigner android-sdk-platform-23
# dx.jar：从 build-tools r30 的 lib/dx.jar 取出来

./build.sh          # 产出 DDC.apk
```

可用环境变量覆盖路径：`ANDROID_JAR`、`DXJAR`、`OUT_APK`。

### 测试

算日期和连续天数的逻辑抽在 `Calc.java` 里，不依赖 Android，可以单独跑：

```bash
javac -encoding UTF-8 -d /tmp/ct src/com/dsh/monthcard/Calc.java tools/test/CalcTest.java
java -cp /tmp/ct CalcTest
```

覆盖跨零点、断签、刚添加、过期当天等 14 个用例。

### 目录结构

```
AndroidManifest.xml          包名 com.dsh.monthcard，minSdk 23 / targetSdk 25
src/com/dsh/monthcard/
  MainActivity.java          三个页面的界面（纯代码搭建，没有 layout xml）
  Ef.java                    主题：纸/墨/酸黄的配色、切角与斜线纹自绘部件
  MonthGrid.java             整月格子（自绘 View，点格子回调日期）
  WheelPicker.java           滚轮选择器
  Calc.java                  纯计算：日期换算、剩余天数、连续、漏签
  Store.java                 SharedPreferences 存 JSON
  Alarms.java                AlarmManager 排下一次提醒
  RemindReceiver.java        到点弹通知，处理通知上的打卡按钮
  BootReceiver.java          开机 / 更新后重排
res/                         图标、通知小图标、浅色与深色主题资源（values-night）
assets/fonts/                Saira 的两个静态实例 + OFL 许可证
build.sh                     打包脚本
tools/makeicon.py            生成图标（纯标准库，无 Pillow 依赖）
tools/makefonts.py           从可变字体切静态实例
tools/test/CalcTest.java     计算逻辑测试
```

### 踩过的坑

- **dexer**：新版 d8（R8 8.x）和 2.x 处理 javac 21 生成的匿名内部类时会直接
  `NullPointerException: String.length()`，所以这里用 build-tools r30 里的老 dx。
- **动态加视图**：往 ScrollView 里的 LinearLayout 动态加行，有时不重新布局，
  只显示第一行。整月格子最后改成自绘 `MonthGrid` 才稳定。
- **拖动松手崩溃**：在触摸回调里直接 `removeAllViews()` 重建列表，会导致
  `ViewGroup.dispatchDraw` 读到 null 子视图。改成 `post` 到下一个消息再重建。

## 真机验证

只在 **Android 16 / vivo** 上验证过，其他机型没测。

- 打卡、补记、切页、拖动排序、改时间、通知按钮都在这台机器上跑过
- `dumpsys alarm` 确认精确闹钟排到设定时刻（`RTC_WAKEUP`）
- 浅色、深色两套配色都看过

## 已知限制

- `targetSdkVersion=25`：故意压低，跳过「通知权限」「精确闹钟权限」两轮授权，
  代价是老系统提示和通知走系统默认渠道
- 国产 ROM 的后台限制可能吃掉闹钟，需要允许自启动 / 关闭电池优化
- 只能补录「开始记录之后」的日子
- 拖动排序没有边缘自动滚动
- 动效只做了按下反馈，没有入场序列

## 致谢

- 界面按 [endfield-ui](https://github.com/hhikr/endfield-ui-skill) 这个 skill 的设计规则重做，
  作者 [@hhikr](https://github.com/hhikr)：单一强调色、切角表示可点击、细线分区、宽体英文配粗体中文
- [Saira](https://github.com/google/fonts/tree/main/ofl/saira) 字体，SIL OFL 1.1，许可证随包放在 `assets/fonts/Saira-OFL.txt`
- 中文用系统黑体
- README 的结构参考了 [MaaEnd](https://github.com/MaaEnd/MaaEnd)

## 协议

[MIT](LICENSE) © 2026 StarryEmber

---

[![](https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white)](https://github.com/deepseek-ai/deepseek-harness)
