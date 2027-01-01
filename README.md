<div align="center">

<img src="docs/images/icon.svg" width="92" alt="岁岁念的青绿色折页图标">

# 岁岁念

**岁岁年年，不忘所念。**

给家人记生日的 Android 小工具。公历和农历都能记，提醒跟着家人的习惯走。

[下载 v0.1.4 安装包](https://github.com/huanghaocheng30/SuiSuiNian/releases/download/v0.1.4/SuiSuiNian-0.1.4.apk) · [更新记录](https://github.com/huanghaocheng30/SuiSuiNian/releases) · [反馈问题](https://github.com/huanghaocheng30/SuiSuiNian/issues)

Android 8.0 及以上　·　离线使用　·　无需登录　·　[MIT](LICENSE)

</div>

只记得身份证上的日期，但家里人习惯过农历生日？填入完整的公历出生日期，岁岁念就能算出农历生日和今年对应的公历日期。只知道长辈过「腊月初六」，也可以把年份留空，先把日子记下来。

<p align="center">
  <img src="docs/images/home.png" width="31%" alt="首页按下次生日排序，每人只出现一次">
  <img src="docs/images/edit.png" width="31%" alt="编辑家人，查看自动换算的农历生日">
  <img src="docs/images/settings.png" width="31%" alt="系统日历同步、生日提醒和本地备份设置">
</p>

## 第一次使用

1. 从 [Releases](https://github.com/huanghaocheng30/SuiSuiNian/releases/latest) 下载以 `.apk` 结尾的安装包，在手机上打开。已有旧版时直接覆盖安装，升级前建议先导出备份。
2. 点首页右上角的「＋」，填入称呼，选择「填公历」「填农历」或「分别填」。出生年份未知时，只记录已知的月日，补全年份后可以换算。
3. 选择平时过哪个生日。保存后允许读写日历，在系统日历中打开「岁岁念 · 家人生日」。
4. 在「设置」修改默认提醒。也可以单独为某位家人设置时间。建议先用测试记录设置一次几分钟后的提醒，确认锁屏时能收到通知。

## 首页和日历各显示什么

**首页每人只出现一次**，包括顶部卡片。生日当天显示「就是今天」，过后自动换成下一次。只知道一种日期时，就用那种日期。

首页先显示最近的一位家人和接下来的三位，点「再看」可展开其余生日。点「待确认的生日」可查看需要补充或核对的资料。也可以在「家人」页按称呼或关系搜索。

| 过生日习惯 | 两种日期都已知时的首页 | 默认提醒 |
| --- | --- | --- |
| 主要过农历 | 下次农历生日 | 农历 |
| 主要过公历 | 下次公历生日 | 公历 |
| 两个都过 | 下次公历生日 | 两者 |
| 暂时不知道 | 下次公历生日 | 两者 |

**系统日历保留今年和明年的全部已知生日**，包括今年已过的日期。同一个人的两种生日重合时合并为一条。应用会在启动时和后台定期检查跨年更新，只清理自己创建的过期日程。后台任务的执行时间由手机系统决定。

比如示例中的爸爸出生于公历 1971 年 9 月 24 日，对应农历八月初六。选择「主要过农历」后，2027 年的日历会同时标记 9 月 6 日和 9 月 24 日，只在农历生日设置提醒。2028 年两种生日都在 9 月 24 日，日历只显示一条。

**特殊日期可以单独确认。** 没有对应闰月时暂用普通月，农历当月没有三十时暂用廿九，平年将 2 月 29 日暂定在 2 月 28 日。向家人确认后，在编辑页点当年日期即可调整，原始生日不变。

## 提醒和权限

- 默认在提前 7 天的 09:00、提前 1 天的 18:00 和生日当天 08:00 提醒。每组可设 1 到 5 个时间，提前天数为 0 到 365。
- 默认由系统日历发通知。生日以 1 分钟的空闲日程写入，方便安排当天的提醒。当天有提醒时日程从最晚一次提醒开始，否则从 09:00 开始。
- 如果日历有标记却没弹通知，先检查系统日历的通知权限。也可以在「设置 → 提醒方式」切换为「岁岁念」，允许通知和准时提醒，并检查后台运行限制。切换并同步成功后，系统日历只保留标记。
- 两种提醒方式都需要日历读写权限。未授权时仍可在本机保存和查看生日。不同厂商的系统日历和省电策略可能影响同步和通知时间。

## 数据与备份

应用没有申请联网权限。家人资料保存在应用私有目录中，授权后日历和通知也会显示相应的生日信息。请留意手机的日历共享和锁屏通知设置。

在「设置 → 导出备份」保存 JSON 文件。备份包含头像、备注、礼物记录和提醒设置，**没有加密**，请妥善保管，不要上传到公开仓库或问题反馈中。恢复会替换现有资料。卸载或换手机前请先导出，重新安装后建议先恢复资料再授权日历。

## 从源码构建

需要 JDK 17、Android SDK 36 和 Build Tools 36.0.0。设置 `JAVA_HOME` 和 `ANDROID_HOME`，使用仓库中的 Gradle Wrapper 构建。

```sh
./gradlew :app:assembleDebug :app:lintDebug
```

Windows 下使用 `.\gradlew.bat`。调试包位于 `app/build/outputs/apk/debug/app-debug.apk`。自建包的签名与 Releases 版本不同，建议用模拟器测试，避免卸载后丢失资料。

在 PowerShell 7 中运行 `./tests/run.ps1` 检查日期换算、首页选择、提醒与备份恢复。脚本首次运行会下载测试用的 org.json 并校验文件。[GitHub Actions](https://github.com/huanghaocheng30/SuiSuiNian/actions/workflows/android.yml) 在主分支更新或提交拉取请求时运行检查、构建和 Android Lint。

Windows 本地签名可先运行 `.\gradlew.bat :app:assembleRelease`，再运行 `.\package-local.ps1`。签名脚本将密钥和由当前 Windows 用户加密的密码保存在用户目录的 `.android/suisuinian` 下。后续升级需要相同签名，请在迁移电脑前妥善备份签名材料。

## 许可证

项目代码采用 [MIT 许可证](LICENSE)。农历换算使用 [lunar-java 1.8.2](https://github.com/6tail/lunar-java)，遵循[原作者的 MIT 许可证](app/licenses/LICENSE-lunar.txt)。Gradle Wrapper 遵循 [Apache License 2.0](gradle/wrapper/LICENSE)。
