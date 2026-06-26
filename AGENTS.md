# Weather App — AGENTS.md

## 项目概述

Kotlin Multiplatform + Compose Multiplatform 天气应用，逻辑和 UI 全共享，双端（Android / iOS）一套代码。
数据源：[Open-Meteo](https://open-meteo.com/)（免费、免 API Key）。

## 技术栈

| 维度 | 选择 | 版本 |
|------|------|------|
| 语言 | Kotlin（K2 编译器） | 2.4.0 |
| UI | Compose Multiplatform | 1.11.1 |
| 网络 | Ktor Client | 3.5.0 |
| 序列化 | kotlinx.serialization（`ignoreUnknownKeys = true`） | 1.11.0 |
| 异步 | kotlinx.coroutines + Flow | 1.11.0 |
| 导航 | Compose Navigation（多平台） | 2.9.2 |
| 架构 | Repository + ViewModel（StateFlow） | — |
| DI | 手动构造（可选 Koin） | — |

## 项目结构

```
weatherApp/
├── shared/                        # KMP 共享模块（聚合层）
│   ├── core/                      # 平台抽象（Platform、Dispatchers、Time）
│   │   └── src/{commonMain,androidMain,iosMain}/
│   ├── domain/                    # 领域模型、Repository 接口、异常定义、LocationProvider
│   │   └── src/{commonMain,androidMain,iosMain}/
│   ├── data/                      # 网络层 DTO、Repository 实现、缓存
│   │   └── src/commonMain/
│   ├── feature-weather/           # UI 组件、WeatherViewModel、主题
│   │   └── src/commonMain/
│   └── src/commonMain/            # App.kt、di/AppModule.kt（组装入口）
├── androidApp/                    # Android 入口（仅 MainActivity）
├── iosApp/                        # iOS 入口（仅 SwiftUI 壳，调用 Compose）
├── gradle/libs.versions.toml     # 版本目录（所有依赖版本在此管理）
└── AGENTS.md
```

**模块依赖方向：** `feature-weather` → `domain` / `data` → `core`（单向，编译器保证）。

## 编码规范

- **UI 只用 Compose Multiplatform**，不写 SwiftUI / XML。
- **业务逻辑只放 `commonMain`**；平台差异用 `expect`/`actual`。
- 状态管理：`ViewModel` + `StateFlow`，UI 用 `collectAsState()` 订阅。
- 网络请求：Ktor Client + kotlinx.serialization，JSON 配置 `ignoreUnknownKeys = true`。
- 先契约后实现，小步提交。

## 常用命令

```bash
# Android 构建（日常迭代最快）
./gradlew :androidApp:assembleDebug

# iOS 端编译校验（编译成 klib，不需要 Xcode SDK）
./gradlew :shared:compileKotlinIosArm64

# 运行 Android（需连接设备/模拟器）
./gradlew :androidApp:installDebug

# 全量构建（含 iOS framework 链接，需完整 Xcode 环境）
./gradlew build

# 清理
./gradlew clean
```

## 构建环境说明（重要）

本机暂未安装完整 Xcode（仅 Command Line Tools），`iphoneos` SDK 不可用，
因此 `./gradlew build` 会在 `linkDebugFrameworkIosArm64` 等 **iOS framework 链接**步骤失败。
这是环境限制，**与代码/依赖配置无关**。在装好 Xcode 之前，按下面方式验证：

- **Android**：`./gradlew :androidApp:assembleDebug`
- **iOS 编译**：`./gradlew :shared:compileKotlinIosArm64`（只编译到 klib，无需 Xcode SDK）
- iOS 真机/模拟器运行、framework 链接：待安装 Xcode 后再统一验证。

## 工作流

1. 改动后做验证：Android 用 `:androidApp:assembleDebug`，iOS 用 `:shared:compileKotlinIosArm64`；
   装好 Xcode 后以 `./gradlew build` 全量通过为准。
2. 先定义接口/数据类（契约），再写实现。
3. 小步提交，每个提交聚焦单一变更。
