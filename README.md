# Weather App

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.11.1-4285F4)](https://www.jetbrains.com/compose-multiplatform/)
[![KMP](https://img.shields.io/badge/Kotlin%20Multiplatform-Android%20%7C%20iOS-brightgreen)](https://kotlinlang.org/docs/multiplatform.html)
[![minSdk](https://img.shields.io/badge/minSdk-29-blue)](androidApp/)
[![iOS](https://img.shields.io/badge/iOS-14.0+-black?logo=apple&logoColor=white)](iosApp/)
[![Open-Meteo](https://img.shields.io/badge/Data-Open--Meteo-orange)](https://open-meteo.com/)
[![GitHub Repo](https://img.shields.io/badge/GitHub-chenyongda2018%2Fweather-181717?logo=github)](https://github.com/chenyongda2018/weather)
[![GitHub stars](https://img.shields.io/github/stars/chenyongda2018/weather?style=social)](https://github.com/chenyongda2018/weather)

基于 **Kotlin Multiplatform** 与 **Compose Multiplatform** 的跨平台天气应用。业务逻辑与 UI 全部放在 `shared` 模块，Android / iOS 共用一套代码。

天气数据来自 [Open-Meteo](https://open-meteo.com/)（免费、无需 API Key）。

**仓库地址：** [github.com/chenyongda2018/weather](https://github.com/chenyongda2018/weather)

---

## 目录

- [功能](#功能)
- [截图](#截图)
- [技术栈](#技术栈)
- [架构概览](#架构概览)
- [项目结构](#项目结构)
- [环境要求](#环境要求)
- [快速开始](#快速开始)
- [构建说明](#构建说明)
- [数据与缓存策略](#数据与缓存策略)
- [API 与数据源](#api-与数据源)
- [权限](#权限)
- [开发约定](#开发约定)
- [参与贡献](#参与贡献)
- [致谢](#致谢)

---

## 功能

- 查看当前天气与未来几天预报（温度、天气状况、风速）
- 城市搜索（Open-Meteo Geocoding API）
- 定位获取当前位置天气（Android `LocationManager` / iOS CoreLocation）
- 本地缓存最近一次天气，**缓存优先、后台刷新**；无网络时展示离线数据并标注缓存时间
- 亮/暗色主题（Material 3）

## 截图

<p align="center">
  <img src="docs/screenshots/android-main-dark.png" alt="Android 主界面：定位天气与未来几天预报" width="360" />
</p>

<p align="center"><i>Android · 暗色主题 · 搜索 / 定位 / 当前天气 / 多日预报</i></p>

<!-- 欢迎补充 iOS 截图、城市搜索、离线缓存等场景 -->

## 技术栈

| 维度 | 选型 | 版本 |
|------|------|------|
| 语言 | Kotlin（K2） | 2.4.0 |
| UI | Compose Multiplatform | 1.11.1 |
| 网络 | Ktor Client | 3.5.0 |
| 序列化 | kotlinx.serialization | 1.11.0 |
| 异步 | kotlinx.coroutines + Flow | 1.11.0 |
| 权限 | moko-permissions | 0.20.1 |
| 本地缓存 | multiplatform-settings | 1.3.0 |
| 架构 | Repository + ViewModel（StateFlow） | — |

**平台引擎：** Android 使用 OkHttp（Ktor）；iOS 使用 Darwin（Ktor）。

## 架构概览

```
┌─────────────────────────────────────────────────────────┐
│                    WeatherScreen (Compose)              │
│              collectAsState ← WeatherViewModel          │
└─────────────────────────┬───────────────────────────────┘
                          │
          ┌───────────────┼───────────────┐
          ▼               ▼               ▼
   WeatherRepository  GeocodingRepo   LocationProvider
          │               │          (expect/actual)
          ▼               ▼               │
   Flow<WeatherResult>  searchCity   Coordinates
          │
    ┌─────┴─────┐
    ▼           ▼
 WeatherCache  Ktor → Open-Meteo API
 (settings)    (forecast + geocoding)
```

**数据流（天气加载）：**

1. ViewModel 订阅 `WeatherRepository.getWeather()` 返回的 `Flow`
2. Repository 先读本地缓存并发射（`fromCache = true`）
3. 后台请求网络，成功后写缓存并再次发射（`fromCache = false`）
4. 网络失败但有缓存 → 保持离线展示；无缓存 → 错误态 + 重试

## 项目结构

```
weather/
├── shared/                              # KMP 共享模块（聚合层）
│   ├── core/                            # 平台抽象（Platform、Dispatchers、Time）
│   ├── domain/                          # 领域模型、Repository 接口、异常、LocationProvider
│   ├── data/                            # Ktor 网络、DTO、Repository 实现、本地缓存
│   ├── feature-weather/                 # WeatherScreen、WeatherViewModel、主题
│   └── src/commonMain/                  # App.kt、di/AppModule.kt（组装入口）
├── androidApp/                          # Android 入口（MainActivity）
├── iosApp/                              # iOS 壳工程（ComposeUIViewController）
└── gradle/libs.versions.toml            # 依赖版本目录
```

### 模块说明

| 模块 | 职责 | 依赖 |
|------|------|------|
| `shared:core` | `expect`/`actual` 平台抽象（时间、I/O 调度器） | — |
| `shared:domain` | 领域模型、Repository 接口、`LocationProvider` 契约 | `core` |
| `shared:data` | Ktor 网络、DTO、Repository 实现、本地缓存 | `core`、`domain` |
| `shared:feature-weather` | `WeatherScreen`、`WeatherViewModel`、`AppTheme` | `core`、`domain`、`data` |
| `shared`（聚合） | `App.kt` 组装入口，聚合导出所有子模块 | 全部子模块 |

依赖方向单向：`feature-weather` → `domain` / `data` → `core`，由 Gradle 编译器保证不可反向依赖。
平台差异通过 `expect`/`actual` 隔离，commonMain 不直接依赖平台 API。

## 环境要求

| 平台 | 要求 |
|------|------|
| Android | JDK 11+，Android SDK（`minSdk 29`，`compileSdk 36`） |
| iOS | Xcode 14+（真机/模拟器运行与 framework 链接）；仅编译 klib 时可不装完整 Xcode |
| 构建 | Gradle Wrapper（项目自带） |

## 快速开始

### 克隆与构建

```bash
git clone https://github.com/chenyongda2018/weather.git
cd weather

# Android Debug 包（日常开发推荐）
./gradlew :androidApp:assembleDebug

# 安装到已连接的设备/模拟器
./gradlew :androidApp:installDebug
```

### iOS

**仅校验 Kotlin 编译（无需 Xcode SDK）：**

```bash
./gradlew :shared:compileKotlinIosArm64
```

**在模拟器/真机运行：** 用 Xcode 打开 `iosApp/iosApp.xcodeproj`，选择目标设备后 Run。  
最低部署版本：**iOS 14.0**。

### 其他常用命令

```bash
# 全量构建（需完整 Xcode 环境，见下方说明）
./gradlew build

# 清理
./gradlew clean
```

## 构建说明

若本机**未安装完整 Xcode**（仅有 Command Line Tools），`./gradlew build` 可能在 iOS framework 链接步骤失败（`iphoneos` SDK 不可用）。这是环境限制，与依赖配置无关。

在装好 Xcode 之前，请用以下命令验证：

| 目标 | 命令 |
|------|------|
| Android | `./gradlew :androidApp:assembleDebug` |
| iOS 编译 | `./gradlew :shared:compileKotlinIosArm64` |

## 数据与缓存策略

1. 请求天气时，若本地有**同一坐标**的缓存，先展示缓存（UI 标注「离线数据」及相对时间）。
2. 同时在后台请求网络；成功则更新界面并写回缓存。
3. 无网络且无缓存时，展示错误信息与重试按钮。

缓存基于 [multiplatform-settings](https://github.com/russhwolf/multiplatform-settings) 序列化存储；schema 变更或脏数据时自动降级为缓存未命中，避免升级后崩溃。

## API 与数据源

本项目使用 [Open-Meteo](https://open-meteo.com/) 公开 API，**无需注册或 API Key**。

| 用途 | 端点 |
|------|------|
| 天气预报 | `https://api.open-meteo.com/v1/forecast` |
| 城市搜索 | `https://geocoding-api.open-meteo.com/v1/search` |

JSON 解析统一配置 `ignoreUnknownKeys = true`。天气代码（WMO WW code）在客户端映射为中文描述（晴、多云、雨等）。

## 权限

| 平台 | 权限 | 用途 |
|------|------|------|
| Android | `INTERNET`、`ACCESS_FINE/COARSE_LOCATION` | 网络请求、定位 |
| iOS | `NSLocationWhenInUseUsageDescription` | 使用期间定位 |

运行时权限由 [moko-permissions](https://github.com/icerockdev/moko-permissions) 在 commonMain 统一申请（Compose `BindEffect` 绑定生命周期）。

## 开发约定

- UI 仅使用 **Compose Multiplatform**，不使用 SwiftUI / Android XML Layout。
- 业务逻辑放在 **commonMain**；平台差异用 **expect/actual**。
- 状态管理：**ViewModel + StateFlow**，UI 通过 `collectAsState()` 订阅。
- 先定义契约（接口、数据类），再写实现；改动后执行上述构建命令验证。

更细的协作约定见 [`.cursor/rules/kmp-compose-conventions.mdc`](.cursor/rules/kmp-compose-conventions.mdc)。

## 参与贡献

欢迎 Issue 与 Pull Request。

1. Fork [本仓库](https://github.com/chenyongda2018/weather)
2. 创建特性分支：`git checkout -b feature/your-feature`
3. 提交改动并确保构建通过：
   - Android：`./gradlew :androidApp:assembleDebug`
   - iOS：`./gradlew :shared:compileKotlinIosArm64`
4. 推送分支并发起 Pull Request

提交前请保持**小步、聚焦单一目标**，便于审查与回滚。

## 致谢

- [Open-Meteo](https://open-meteo.com/) — 天气与地理编码数据
- [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html)
- [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/)
- [moko-permissions](https://github.com/icerockdev/moko-permissions) — 跨平台运行时权限
- [multiplatform-settings](https://github.com/russhwolf/multiplatform-settings) — 跨平台键值存储
