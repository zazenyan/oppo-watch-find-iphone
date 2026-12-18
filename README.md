<p align="center">
  <img src="docs/icon.png" width="110" alt="OPPO手表查找iPhone 图标" />
</p>

<h1 align="center">OPPO手表查找iPhone</h1>

<p align="center">
  一款极简、开源、仅 <b>37 KB</b> 的 OPPO 手表应用：通过 Wi-Fi / 独立 eSIM 一键让你的 iPhone <b>穿透静音模式强响 30 秒</b>，零苹果开发者账号、零后台耗电。
</p>

---

## ✨ 为什么做这个？

OPPO Watch（如 OPPO Watch X）与 iPhone 跨生态搭配使用时，无法直接调用苹果私有的 `Find My` 蓝牙协议来查找手机。

本项目采用 **OPPO 手表 + [Bark](https://github.com/Finb/Bark) + 苹果官方 APNs 推送通道** 的方案：

* **穿透静音与勿扰模式**：利用 iOS 的「重要警告（Critical Alerts）」+ 持续响铃（`call=1`），即使 iPhone 开了静音开关也能最大音量狂响 30 秒。
* **不受蓝牙距离限制**：手表连 Wi-Fi 或开启独立 eSIM 流量即可触发，手机忘在客厅、沙发缝、车里都能 1 秒叫响。
* **极简双模式**：
  * `强响30s · 穿透静音`（默认）：`level=critical&volume=10&call=1&sound=alarm`
  * `轻响一声 · 不穿透`：`level=timeSensitive&sound=minuet`
* **零 iPhone 后台耗电**：走苹果官方系统级推送通道，iPhone 端无需常驻后台。
* **极轻量圆屏适配**：纯原生 Android 编写，无任何第三方依赖，APK 仅 **37 KB**，纯黑 OLED 背景，专为圆形表盘设计。

---

## 📱 已验证设备

* **手表**：OPPO Watch X 第一代（国行 eSIM 版，型号 `OWW231`，ColorOS Watch / Android 11，API 30）
* **理论兼容**：所有 Android 10+（API 29+）且支持 ADB 侧载安装 APK 的 OPPO Watch / Wear OS 智能手表
* **手机**：任意 iOS 14+ iPhone

---

## 🚀 全流程安装与配置教程

### 第一步：在 iPhone 上安装并配置 Bark

1. 打开 iPhone 的 **App Store**，搜索并免费安装 **Bark - Custom Notifications**（开源无广告）。
2. 打开 Bark，点击 **允许通知** 并完成设备注册。
3. **开启穿透静音（重要）**：进入 iPhone 的 `设置 -> 通知 -> Bark`，打开 **「重要警告（Critical Alerts）」** 开关。
4. 回到 Bark 首页，复制你的专属推送地址中的 **Key**（形如 `https://api.day.app/你的Key/` 中间那串 22 位字符）。

> ⚠️ **隐私提醒**：请妥善保管你的 Bark Key，不要公开发布到网上（拿到 Key 的人可以给你的手机发推送）。若不慎泄露，在 Bark 中重置或重装即可作废旧 Key。

---

### 第二步：OPPO 手表开启 ADB 调试

1. 在手表上进入 `设置 -> 关于手表 -> 版本信息`，连续点击 **「版本号」** 5~7 次，直到提示进入开发者模式。
2. 返回 `设置 -> 其他设置 -> 开发者选项`，打开 **「USB 调试」**（或同一 Wi-Fi 下开启 **「无线调试」**）。
3. 将手表放到原装磁吸充电底座并连接电脑 USB，在手表下拉通知栏把 USB 模式切换为 **「文件传输」**，并在手表弹窗中勾选并点击 **「始终允许 USB 调试」**。
4. 在电脑终端运行 `adb devices`，看到类似 `xxxxxx device` 即表示连接成功。

---

### 第三步：安装手表 App 并写入你的 Bark Key

提供 **两种方式**（任选其一）：

#### 方式 A：直接安装通用 APK + 一条 ADB 命令配置 Key（最省事，无需编译）

1. 前往本仓库右侧的 **[Releases 页面](https://github.com/zazenyan/oppo-watch-find-iphone/releases/latest)** 下载通用安装包 `find-iphone-watch.apk`，安装到手表：
   ```bash
   adb install -r find-iphone-watch.apk
   ```
2. 执行下面这条命令，把 `你的BarkKey` 替换成第一步复制的 Key（会自动保存在手表本地，后续无需重复设置）：
   ```bash
   adb shell am start -n com.watchmemo.findiphone/.MainActivity --es bark_key 你的BarkKey
   ```
   *(如果你使用自建 Bark 服务器，可改为传入完整地址：`--es bark_url https://你的域名/你的Key`)*
3. 手表屏幕上会自动打开 **「找iPhone」** 并提示 `Bark Key 已保存!`，直接点橙色大按钮测试即可！

#### 方式 B：从源码一键编译（macOS / Linux）

无需安装 Gradle，只需本地有 **JDK 11+** 和 **Android SDK**（Android Studio 自带即可）：

```bash
git clone https://github.com/zazenyan/oppo-watch-find-iphone.git
cd oppo-watch-find-iphone

# 1. 配置你自己的 Bark 地址（config.env 已被 .gitignore 忽略，不会泄露）
cp config.env.example config.env
# 编辑 config.env，把 YOUR_BARK_KEY 替换成你自己的 Key

# 2. 一键编译并签名（约 2 秒完成）
bash build.sh

# 3. 安装到手表并打开
adb install -r build/apk/find-iphone-watch.apk
adb shell am start -n com.watchmemo.findiphone/.MainActivity
```

---

## 🔔 使用与常见问题

### 1. 手机响起来之后怎么停响？
* 按一下 iPhone 侧边的 **电源键或音量键**，立刻静音停响；
* 或者点一下锁屏上的 Bark 通知；
* 即使不操作，单次响铃 **30 秒后也会自动停止**。

### 2. 点按钮提示「发送失败，请检查手表网络」怎么办？
* 确认手表当前已连接 **Wi-Fi**、已开启 **独立 eSIM 蜂窝网络**，或通过蓝牙共享了手机网络。

### 3. 为什么不用纯蓝牙找 iPhone？
* iOS 不向第三方 Android 手表开放苹果私有的 `Find My` 蓝牙寻物协议；
* 用蓝牙模拟媒体遥控器不仅需要提前配对占用蓝牙通道，还无法穿透静音模式，远不如 Bark + APNs 稳定。

### 4. 对 iPhone 安全吗？
* Bark 是 App Store 正规上架的开源推送软件，仅拥有通知权限，无法读取相册、通讯录、定位等任何隐私数据；
* 本手表 App 源码完全开源（仅一个 `MainActivity.java`），无任何统计埋点或第三方 SDK，点击按钮时只向你配置的 Bark 地址发送一次标准 HTTPS GET 请求。

---

## 📂 项目结构

```text
.
├── app/src/main/
│   ├── AndroidManifest.xml                          # 应用清单与网络/震动权限
│   ├── java/com/watchmemo/findiphone/
│   │   └── MainActivity.java                        # 圆屏 UI、双模式切换与 Bark 请求逻辑
│   └── res/mipmap-xxhdpi/
│       ├── ic_launcher.png                          # 手机+感叹号圆形应用图标
│       └── ic_launcher_round.png
├── docs/icon.png                                    # README 预览图标
├── MakeIcon.java                                    # 图标生成脚本（纯 Java Graphics2D）
├── build.sh                                         # 无 Gradle 极速编译脚本
├── config.env.example                               # 本地 Bark Key 配置模板
└── LICENSE                                          # MIT 开源协议
```

---

## 📄 开源协议

本项目基于 [MIT License](LICENSE) 开源，欢迎 Star、Fork 或二次改造！
