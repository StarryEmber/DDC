# DDC · Day Day Check

一个只管一件事的 Android 小应用：**提醒你每天把几款手游的月卡领了、每日任务清了。**
两页：今天要做什么、这个月做得怎么样。

```
变体：标准（yellow / neutral / standard / plain / standard / calm）
主视觉：今日待办的大数字看板，数字全部来自真实打卡数据
页面类型：总览（控制台），表单与对话框沿用同一套部件
```

![浅色主题](docs/screen-light.png)

## 它解决什么

几款手游的月卡、每日任务都得每天进游戏点一遍。漏一天，月卡的日奖励就白丢，月卡天数照走。
DDC 就是把这些「每天要做的小事」收在一屏里：今天还差几项、哪张月卡快到期、连续做了几天、漏了几天。

## 功能

- **自己加游戏**：名字、买卡日 + 买了多少天（自动算到期）、每天奖励（可留空）、绑定已安装的应用
- **两条独立线**：每个游戏可以分别开「月卡」和「每日任务」，两个都要就显示两个按钮，互不影响
- **打卡**：点「月卡」记为今日已领，点「任务」记为今日完成，再点一次取消
- **一屏看完**：今天还差几项、每张月卡剩几天、连续几天、漏了几天
- **定时通知**：每天固定时间（默认 21:00，可改）弹通知，正文分两行
  ```
  还有 2 项没做
  月卡：明日方舟
  任务：碧蓝航线
  ```
- **到期提醒**：月卡剩 3 天以内显示为墨色加重，过期写「月卡到期」；通知里会带一句「还剩 2 天，要续吗」
- **续 30 天**：长按菜单里，没过期顺延，过期了从今天重新起算
- **进游戏按钮**：绑定应用后，每行右上角有「进入」，点一下直接开游戏
- **通知里直接打卡**：通知展开后有「月卡全领」「任务全做」，不用进 App
- **两页**：底部切「打卡 / 记录」；记录页是一整个月的 31 格日历，完成实心、部分半墨、全漏空心、今天带黄条
- **点格子补记**：点某一天，每个游戏都有「月卡 / 任务」两个可点的块，漏了的补上，记错的取消
- **按游戏看日历**：记录页顶部可以切「全部 / 单个游戏」，只看一个游戏的记录
- **从已安装应用导入**：勾选即添加，名字和包名自动带出
- **重启不丢**：开机后提醒自动重排

## 安装

从 [Releases](https://github.com/StarryEmber/DDC/releases/latest) 下载最新 APK
（也可以直接拿仓库里的 `dist/` 目录），传到手机上点开安装。
首次安装需要允许「安装未知应用」；首次启动会弹一次「此应用专为旧版 Android 系统打造」，点确定即可。

> 只在 Android 16 的 vivo 上真机验证过，其他机型未测。

## 自己打包

不需要 Gradle，也不需要 Android Studio。依赖三样：

```bash
apt-get install -y openjdk-21-jdk-headless aapt zipalign apksigner android-sdk-platform-23
# dx.jar：从 build-tools r30 的 lib/dx.jar 取出来
```

然后：

```bash
./build.sh          # 产出 每日打卡.apk
```

可用环境变量覆盖路径：`ANDROID_JAR`、`DXJAR`、`OUT_APK`。

> **坑**：新版 d8（R8 8.x）和 2.x 处理 javac 21 生成的匿名内部类时都会直接
> `NullPointerException: String.length()`，所以这里用老的 dx。换 d8 之前先验证这一点。

## 测试

算日期和连续天数的逻辑抽在 `Calc.java` 里，不依赖 Android，可以单独跑：

```bash
javac -encoding UTF-8 -d /tmp/ct src/com/dsh/monthcard/Calc.java tools/test/CalcTest.java
java -cp /tmp/ct CalcTest
```

覆盖跨零点、断签、刚添加、过期当天等 14 个用例。

## 结构

```
AndroidManifest.xml          包名 com.dsh.monthcard，minSdk 23 / targetSdk 25
src/com/dsh/monthcard/
  MainActivity.java          全部界面（纯代码搭建，没有 layout xml）
  Calc.java                  纯计算：日期换算、剩余天数、连续、漏签
  Store.java                 SharedPreferences 存 JSON
  Alarms.java                AlarmManager 排下一次提醒
  RemindReceiver.java        到点弹通知，并排下一次
  BootReceiver.java          开机 / 更新后重排
  Ef.java                    主题：纸/墨/酸黄的配色、切角与斜线纹自绘部件
  MonthGrid.java             整月格子（自绘 View，点格子回调日期）
res/                         图标、通知小图标、浅色与深色主题资源（values-night）
assets/fonts/                Saira 的两个静态实例 + OFL 许可证
build.sh                     打包脚本
tools/makeicon.py            生成图标（纯标准库，无 Pillow 依赖）
tools/test/CalcTest.java     计算逻辑测试
```

## 已知限制

- `targetSdkVersion=25`：故意压低，跳过「通知权限」「精确闹钟权限」两轮授权。
  代价是老系统提示、以及通知走系统默认渠道。要上架或彻底去掉提示，需改成高 targetSdk
  并补权限申请逻辑。
- 国产 ROM 的后台限制可能吃掉闹钟，需要手动允许自启动 / 关闭电池优化。
- 不做自动签到：那要操控游戏本身，有风险，没实现。
- 动效只做了按下反馈，没有入场序列（用的是 `calm` 变体，本来就去掉入场）。
- 只能补录「开始记录之后」的日子；游戏是今天加的，所以 14 号之前点开都是空的。
- 空状态铺了斜线纹，但还没在真机上截过图。

## 真机验证（2026-12-14，Android 16 / vivo）

- 添加「碧蓝航线」（月卡 + 每日任务）、「明日方舟」（仅月卡），打卡与计数正常
- 「试一下通知」2 秒后弹出，文案与设计一致
- `dumpsys alarm` 确认精确闹钟排到 21:00:00（`RTC_WAKEUP`）
- 点游戏名能跳进已绑定的游戏
- v0.4 换成纸色 + 酸黄的界面后，浅色/深色两套都在这台机器上看过（深色是临时切系统主题验证的，已还原）
- v0.5 的导入对话框、买卡日日期选择器、本月格子都在这台机器上打开确认过
- v0.6 两页切换、底部标签栏、新图标（墨底 + 酸黄切角 + 墨色对勾）、应用名改成 DDC）都确认过
- v0.7 点 14 号弹出的明细、切到「碧蓝航线」的单人日历都确认过（单游戏里 14 号变成实心）
- v0.8 在 14 号的弹窗里点「明日方舟 · 月卡」补记，格子立刻由半墨变实心，汇总从「全勤 0 / 有漏 1」变成「全勤 1 / 有漏 0」；切回打卡页待办也变成 00

## 界面

浅色是主主题，深色是另一套完整配色（命令栏两套都是深色），跟随系统切换。

| 打卡 | 记录 |
| --- | --- |
| ![打卡](docs/screen-light.png) | ![记录](docs/screen-records.png) |
| 点某天补记 | 只看一个游戏 |
| ![明细](docs/screen-day.png) | ![单游戏](docs/screen-game.png) |

深色是同一套结构换色，跟随系统切换。

界面里的拉丁字体是 [Saira](https://github.com/google/fonts/tree/main/ofl/saira)（SIL OFL 1.1），
许可证随包放在 `assets/fonts/Saira-OFL.txt`；中文用系统黑体。界面规范参考了
「终末地风味」的一套设计规则：单一强调色、切角表示可点击、细线分区、宽体英文配粗体中文。

## License

MIT © 2026 StarryEmber
