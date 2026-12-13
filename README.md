# DDC · Day Day Check

一个只管一件事的 Android 小应用：**提醒你每天把几款手游的月卡领了、每日任务清了。**

![界面预览](docs/preview.png)

## 它解决什么

几款手游的月卡、每日任务都得每天进游戏点一遍。漏一天，月卡的日奖励就白丢，月卡天数照走。
DDC 就是把这些「每天要做的小事」收在一屏里：今天还差几项、哪张月卡快到期、连续做了几天、漏了几天。

## 功能

- **自己加游戏**：名字、月卡还剩几天、每天奖励（可留空）、绑定已安装的游戏
- **两条独立线**：每个游戏可以分别开「月卡」和「每日任务」，两个都要就显示两个按钮，互不影响
- **打卡**：点「月卡」记为今日已领，点「任务」记为今日完成，再点一次取消
- **一屏看完**：今天还差几项、每张月卡剩几天、连续几天、漏了几天
- **定时通知**：每天固定时间（默认 21:00，可改）弹通知，正文分两行
  ```
  还有 2 项没做
  月卡：明日方舟
  任务：碧蓝航线
  ```
- **到期提醒**：月卡剩 3 天以内转橙色，过期标红；通知里会带一句「还剩 2 天，要续吗」
- **续 30 天**：长按菜单里，没过期顺延，过期了从今天重新起算
- **一键进游戏**：绑定应用后点游戏名直接跳转
- **重启不丢**：开机后提醒自动重排

## 安装

从 [Releases](https://github.com/StarryEmber/DDC/releases/latest) 下载 `DDC-0.2.apk`
（也可以直接拿仓库里的 [dist/DDC-0.2.apk](dist/DDC-0.2.apk)），传到手机上点开安装。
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
./build.sh          # 产出 月卡签到.apk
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
res/                         图标与通知小图标
build.sh                     打包脚本
tools/makeicon.py            生成图标（纯标准库，无 Pillow 依赖）
tools/mock.py                按实际尺寸画界面预览图
tools/test/CalcTest.java     计算逻辑测试
```

## 已知限制

- `targetSdkVersion=25`：故意压低，跳过「通知权限」「精确闹钟权限」两轮授权。
  代价是老系统提示、以及通知走系统默认渠道。要上架或彻底去掉提示，需改成高 targetSdk
  并补权限申请逻辑。
- 国产 ROM 的后台限制可能吃掉闹钟，需要手动允许自启动 / 关闭电池优化。
- 不做自动签到：那要操控游戏本身，有风险，没实现。
- 界面目前是 demo 风格（深色底 + 蓝色强调色），换主题改 `MainActivity` 顶部几个颜色常量即可。

## 真机验证（2026-12-14，Android 16 / vivo）

- 添加「碧蓝航线」（月卡 + 每日任务）、「明日方舟」（仅月卡），打卡与计数正常
- 「试一下通知」2 秒后弹出，文案与设计一致
- `dumpsys alarm` 确认精确闹钟排到 21:00:00（`RTC_WAKEUP`）
- 点游戏名能跳进已绑定的游戏

## License

MIT © 2026 StarryEmber
