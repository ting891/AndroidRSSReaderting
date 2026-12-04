# AndroidRSSReaderting

Android 课程设计：**B3 RSS 阅读器（主 App）** + **P6 备份与恢复（伴生模块）**。

## 模块结构

| 模块 | 角色 | 说明 |
| --- | --- | --- |
| `:app` | 主 App（2 学分） | 订阅源管理、RSS/Atom 解析、离线缓存、已读未读、后台刷新、全文检索 |
| `:backup` | 伴生模块（1 学分） | 备份快照、JSON 导入/导出、FileProvider 分享、定时快照，与主 App 通过约定 JSON 交换数据 |

## 主 App 功能

- **订阅源管理**：添加 / 删除（二次确认并同步清理缓存） / 单源刷新；显示每个源已缓存篇数与未读数；支持 OPML 批量导入导出。
- **XML 解析**：OkHttp 拉取，`XmlPullParser` 兼容 RSS 2.0 与 Atom 1.0，解析标题、链接、作者、日期、摘要、正文；清洗源内 HTML 标签碎片。
- **离线缓存**：Room 数据库持久化订阅源与文章（含正文/摘要）；无网络时顶部横幅提示并降级为只读缓存，刷新给出明确提示。
- **已读 / 未读**：进入详情自动标记已读；列表未读圆点、未读数量提示，支持「仅未读」筛选、一键「全部标为已读」。
- **网络状态感知**：`NetworkMonitor` 通过系统回调 + 轻量 HTTP 探测判断真实可达性，避免「有链路无网络」误判。
- **后台刷新**：WorkManager 每 6 小时周期刷新全部订阅源。
- **全文检索**：按标题、摘要、正文关键字搜索。
- **收藏**：详情页星标收藏，收藏列表集中查看。
- **阅读体验**：详情页可调正文字号（A- / A+），支持系统分享文章标题与链接。
- **图文排版**：从 `enclosure` / `media:content` / `media:thumbnail` / 正文首个 `<img>` 提取封面，Coil 加载；无图文章用品牌色渐变 + 标题首字占位。
- **个人账户（本地）**：底部「我的」页展示头像、昵称（可修改）、文章/已读/收藏/订阅源四项统计；支持深浅色模式切换、全局阅读字号、外网连通性检测、导出备份 JSON、清理已读缓存。昵称与主题存 SharedPreferences，无需登录、数据不出本机。
- **联网能力**：下拉刷新全部订阅源；订阅源页内置 6 个推荐源（爱范儿/少数派/36氪/阮一峰/Solidot/人民网时政），一键订阅时真实发起 HTTP 请求校验并拉取首屏文章；网络探测采用「系统回调 + HEAD/GET 双探测 + 双地址轮询」，可用性判断更贴近实际。
- **底部横向导航**：首页 / 收藏 / 订阅源 / 我的四个 Tab，选中项胶囊高亮；详情页隐藏导航条全屏阅读。
- **正文朗读（TTS）**：详情页「朗读全文」调用系统 `TextToSpeech`，按句切分逐段播报，支持暂停/继续与 0.8x/1.0x/1.2x 语速；无中文语音包时给出明确降级提示，离开页面自动释放引擎（`queries` 声明 TTS_SERVICE 满足 Android 11+ 包可见性）。
- **阅读统计**：`articles` 表新增 `readAt`（Room v2→v3 迁移），按本地时区聚合近 7 天每日阅读量，「我的」页用 Compose `Canvas` 手绘柱状图（含参考线、柱顶数值、星期标签），不依赖第三方图表库。
- **界面**：文章列表 → 文章详情 → 订阅源管理、收藏列表，Navigation Compose 导航；含加载态 / 空态 / 错误态。

## 伴生模块（:backup）功能

- 生成带时间戳的历史备份快照。
- 通过系统文件选择器（SAF）导入 JSON 备份并校验。
- FileProvider 分享当前备份文件。
- WorkManager 每 12 小时定时生成快照。
- 与主 App 约定同一 JSON 结构（`BackupDto`）：主 App 可导出 `backup.json`，伴生模块导入后查看/再备份；恢复数据由主 App 的导入接口完成。

## 技术栈

- Kotlin + Jetpack Compose + Material3
- MVVM：ViewModel + StateFlow + 协程
- Room（KSP 注解处理）
- WorkManager
- OkHttp + XmlPullParser
- Gson（备份序列化）
- Navigation Compose

## 构建环境

- AGP 9.3.0 / Gradle 9.5.0 / Kotlin 2.2.10
- compileSdk 37，minSdk 24，JDK 11 字节码（运行于 JBR 25）

## 运行

```bash
# 命令行构建 Debug APK
./gradlew :app:assembleDebug
./gradlew :backup:assembleDebug
```

产物：
- `app/build/outputs/apk/debug/app-debug.apk`
- `backup/build/outputs/apk/debug/backup-debug.apk`

> `local.properties` 为本地 SDK 路径配置，不纳入版本控制。
