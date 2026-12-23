# QSN-lite

QSN-lite 是一款轻量级 Android 地震监测与地震预警应用。应用聚合多个公开数据源，提供全球及区域地震列表、实时地震预警（EEW）推送、天气预警查询、数据源状态监控等功能，安装包体积小、无多余依赖，适合日常使用。

- 包名：`com.example.eew.testlite`
- 最低系统版本：Android 7.0（API 24）
- 目标系统版本：Android 15（API 35）
- 开发语言：Kotlin（原生 View + XML 布局）
- 当前版本：1.2.0（versionCode 6）

## 功能说明

### 地震列表

聚合以下数据源最近 24 小时 M2.5 以上的地震记录，支持下拉刷新、前后台不同刷新间隔、点击查看详情：

- USGS（美国地质调查局）
- CENC（中国地震台网）
- JMA（日本气象厅速报）
- EMSC（欧洲地中海地震中心）
- HKO（香港天文台）
- BMKG（印度尼西亚气象气候地球物理局）
- CWA（台湾中央气象署）
- KMA（韩国气象厅）
- GeoNet（新西兰地质灾害监测网）
- GFZ（德国地学研究中心）
- INGV（意大利国家地球物理与火山学研究所）
- AFAD（土耳其灾害应急管理局）
- JMA XML（日本气象厅 XML 速报）
- EMSC CMT（欧洲地中海地震中心震源机制解）
- J-RISQ 地震速報（日本实时震度速报）

其中 CENC / CWA / JMA / HKO / USGS / EMSC / BMKG / KMA / GeoNet / GFZ / INGV / AFAD 同时通过 Jian Project `/all` 聚合 WebSocket 实时推送（需在数据源控制面板配置访问凭证），与 HTTP 轮询结果自动去重合并；无凭证时仍按 HTTP 轮询工作。

地震详情页展示震级、深度、发震时间、经纬度、上报机构，并附带各数据源同一地震记录的横向对比，以及跳转原机构页面查看的入口。EMSC CMT 记录额外展示沙滩球、两个节面参数、DC/CLVD/ISO 分解与 P/T 轴；J-RISQ 记录展示最大计测震度、报次及推定震度分布图。

### 地震预警（EEW）

以前台服务方式运行，常驻一条静音状态通知，在后台持续监听以下预警源：

- JMA 紧急地震速报（WebSocket 实时推送 + HTTP 轮询）
- CENC 地震速报（WebSocket 实时推送 + HTTP 轮询）
- CWA 台湾中央气象署强震即时报（Wolfx HTTP 轮询）
- 四川省预警（HTTP 轮询）
- 福建省预警（HTTP 轮询）
- 重庆市预警（HTTP 轮询）
- Jian 聚合通道：CEA / CEA-PR / CWA-EEW / ShakeAlert（WebSocket 实时推送，需配置聚合源凭证，与 Wolfx 通道跨上游去重）
- GlobalQuake 预警：经 Pancakes API（`wss://api.aloys23.link/api/v1/alert/ws/quake/gq`）WebSocket 实时接收，展示定位质量（S/A/B/C/D，由定位误差与台站数汇总）与 MMI 烈度；GlobalQuake 震级阈值独立设置，不与地震情报阈值共用。数据来源于 Pancakes API，接口文档：https://wiki.aloys23.link/wiki/PancakesAPI/gq

收到预警后按用户设置弹出通知。预警接收设置支持按源独立开关（JMA / CENC / CEA / CEA-PR / CWA）、仅接收警报（速报不打扰）、地震情报通知及震级阈值（M3 / M4 / M5 / M6 可选）。

JMA 预警详情页展示震中、震级、最大震度、发震时间、发布时间、深度、报数、测定方法（PLUM 法 / Level 法 / IPF 单点 / 深层等自动判定），并可查看该地震在列表数据源中的对应记录。

### 天气预警

查询中央气象台发布的天气预警，支持按地区（全国 / 分省）筛选、无限滚动分页加载、点击查看预警详情页。

### 数据源控制面板

集中展示全部数据源的连接状态与延迟，提供一键测试连接、预警开关管理、刷新间隔配置入口，便于排查某一数据源异常。

### 自动检查更新

应用会从 GitHub Releases 自动拉取最新版本并提醒用户：

- **检查时机**：进入前台时检查一次；后台常驻服务每轮刷新时顺带检查（成功后 6 小时内不再重复请求，失败则 30 分钟后重试）
- **提醒方式**：主界面顶部出现蓝色更新横幅（可关闭），并在系统通知栏推送「新版本」通知（Android 13+ 需授予通知权限）
- **数据来源**：`https://api.github.com/repos/zhou18169621778-art/QSN-lite/releases/latest`，按版本号逐段比较远端与本地版本
- **手动检查**：数据源控制面板 → 高级功能 →「应用版本」，点击即可立即检查并跳转 Release 页面
- **静默降级**：网络不可用或接口异常时静默跳过，不影响其他功能

### 地图

主界面内置基于 osmdroid 的地图视图（高德瓦片），在列表旁直观展示震中位置。

## 数据来源与致谢

地震预警与部分地震列表数据由 [Wolfx 开放 API](https://wolfx.jp/zh/docs/open-api) 提供，地震列表另聚合 USGS、EMSC、HKO、BMKG、JMA、J-RISQ 等机构公开数据，EMSC CMT 来自 EMSC MTWS，天气预警来自中央气象台，地图瓦片来自高德地图。GlobalQuake 预警数据来源于 Pancakes API，接口文档见 <https://wiki.aloys23.link/wiki/PancakesAPI/gq>。感谢上述机构与项目提供公开数据服务。

## 构建方法

### 环境要求

- OpenJDK 17（Android Gradle Plugin 8.7.3 要求 Java 17）
- Android SDK（含 `platforms;android-35` 与 `build-tools;34.0.0`）
- Gradle 8.10.2（通过 Wrapper 使用，`gradle/wrapper/gradle-wrapper.properties` 已配置）

### 标准构建

```bash
./gradlew :app:assembleDebug
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk`，使用 debug 密钥签名，可直接安装。

ARM64 容器中如遇到 AAPT2 无法启动，可显式指定 SDK 内的 ARM64 版本：

```bash
./gradlew :app:assembleDebug \
  -Pandroid.aapt2FromMavenOverride=/opt/android-sdk/build-tools/34.0.0/aapt2
```

### Release 构建说明

`app/build.gradle.kts` 中已配置 `release` 构建类型（默认不启用混淆）。正式对外分发前，请自行配置签名信息（建议通过 `local.properties` 或环境变量注入 keystore 路径与密码，不要将签名文件提交到版本库），然后执行：

```bash
./gradlew :app:assembleRelease
```

发布包沿用 1.0 的 Android Debug 证书签名，以保证已安装 1.0 的设备可以直接覆盖升级；如需上架应用商店，请替换为正式签名证书。

## 项目结构

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/example/eew/testlite/
│   ├── MainActivity.kt            # 主界面：地震列表、地图、设置入口
│   ├── data/
│   │   ├── Earthquake.kt          # 地震记录数据模型与展示格式化
│   │   ├── EarthquakeCache.kt     # 地震列表内存缓存
│   │   ├── EarthquakeRepository.kt# 多源地震列表拉取与解析
│   │   ├── Eew.kt                 # 预警数据模型
│   │   ├── EewRepository.kt       # 多源 EEW 拉取与解析
│   │   ├── MomentTensor.kt        # 震源机制解模型与类型判定
│   │   ├── MomentTensorStore.kt   # 震源机制解缓存
│   │   ├── Settings.kt            # 用户设置读写
│   │   ├── SourceStatus.kt        # 数据源状态模型
│   │   ├── UpdateRepository.kt    # GitHub Release 更新检查与版本比较
│   │   ├── WeatherAlert.kt        # 天气预警数据模型
│   │   └── WeatherAlertRepository.kt
│   ├── service/
│   │   ├── EewService.kt          # 前台预警服务：监听、通知、阈值过滤
│   │   ├── EewWebSocketClient.kt  # Wolfx WebSocket 实时推送客户端
│   │   └── UpdateNotifier.kt      # 新版本提醒通知
│   └── ui/
│       ├── DetailActivity.kt      # 地震详情与多源对比
│       ├── EewDetailActivity.kt   # 预警详情
│       ├── SourcePanelActivity.kt  # 数据源控制面板
│       ├── WeatherAlertActivity.kt# 天气预警列表
│       ├── EarthquakeAdapter.kt   # 地震列表适配器
│       ├── Beachball.kt           # 震源机制解沙滩球渲染
│       ├── WeatherAlertAdapter.kt # 天气预警适配器
│       ├── AmapTileSource.kt      # 高德地图瓦片源
│       └── MapScrollView.kt       # 地图滚动容器
└── res/                           # 布局、字符串、主题、图标资源
```

## 更新日志

### 1.2.0（2026-12-23）

- 新增 JMA 海啸情报（VTSE）：聚合源列表展示海啸卡片（有威胁报文置顶）、预报区域与波高/到达时间详情，按有效期到期自动解除，支持解除/取消报；控制面板新增连接检测。
- 新增 GlobalQuake 预警（Pancakes API WebSocket）：展示定位质量（S/A/B/C/D）与 MMI 烈度，支持独立开关与独立震级阈值（默认 M3.0，不与地震情报阈值共用）。
- 移除主页顶部预警横幅，预警改由列表卡片与系统通知展示。
- 版本号更新为 1.2.0（versionCode 6）。

### 1.1.3（2026-11-05）

- 接入 Jian Project 预警源：CEA（中国地震预警网）、CEA-PR（省级分中心）、CWA-EEW（台湾强震即时警报）、ShakeAlert（美国）经 `/all` 实时推送，与 Wolfx 通道跨上游去重；新增 ShakeAlert 独立开关。
- 数据源控制面板的聚合源状态显示缓存条数，点击可查看各源事件明细。
- 主题升级为 Material Design 3，卡片、按钮、横幅统一 8dp 微圆角；修复震级色块因背景被整体替换而显示为直角的问题，详情页震级徽标改为圆角矩形。
- 版本号更新为 1.1.3（versionCode 5）。

### 1.1.2（2026-11-05）

- 接入 Jian Project `/all` 聚合数据源：常驻 WebSocket 实时接收地震速报，新增 KMA（韩国气象厅）、GeoNet（新西兰）、GFZ（德国）、INGV（意大利）、AFAD（土耳其）五个数据源，并为 CENC / CWA / JMA / HKO / USGS / EMSC / BMKG 提供实时更新；与 HTTP 轮询结果自动去重合并，断线按指数退避重连，事件本地缓存 24 小时。
- 数据源控制面板新增「Jian 聚合源访问凭证」与连接状态：支持粘贴 `lk_` 登录密钥当场换取长期 Token，或直接粘贴 `rt_` 长期 Token；访问令牌自动换发，凭证失效时停止重连避免触发 IP 封禁。
- 版本号更新为 1.1.2（versionCode 4）。

### 1.1.1（2026-10-20）

- 新增自动检查更新：进入前台与后台常驻服务都会从 GitHub Releases 拉取最新版本，发现新版本时展示横幅并推送通知。
- 数据源控制面板新增「应用版本」入口，可手动检查更新并跳转 Release 页面。
- 更新检查频率限流（成功 6 小时一次、失败 30 分钟重试），同一版本只提醒一次。

### 1.1（2026-10-17）

- 新增 Wolfx CWA 台湾强震即时报，接入实时轮询、独立开关、通知去重与数据源状态检测。
- 新增 EMSC MTWS 震源机制解：列表展示机制类型与 DC 占比，详情页绘制沙滩球并显示节面、DC/CLVD/ISO 与 P/T 轴。
- 新增 J-RISQ 地震速報 RSS：列表展示最大计测震度与报次，详情页加载推定震度分布图并支持跳转原速报。
- 数据源控制面板新增 CWA、EMSC CMT、J-RISQ 状态检测与 CWA 预警开关。
- 版本号更新为 1.1（versionCode 2）。

### 1.0（2026-10-05）

- 跟随 Wolfx 开放 API 变更，将 JMA / 四川 / 福建 / 重庆 EEW 解析中的震级字段由已废弃的 `Magunitude` 迁移至 `Magnitude`，旧字段保留为兼容回退。
- CENC 速报原本即使用 `Magnitude` 字段，无需改动。
- 首个公开发行版本。

## 开源协议

本项目基于 GNU Affero General Public License v3.0（AGPL-3.0）开源，完整条款见仓库根目录 `LICENSE` 文件，每个源码文件头部亦附有版权与协议声明。

这意味着：你可以自由使用、复制、修改与分发本项目（含通过网络提供服务的方式使用）；但如果你修改后分发或提供网络服务，必须同样以 AGPL-3.0 公开修改后的完整源代码，并保留原版权声明。
