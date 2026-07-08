# 城市收藏与多城市天气 Pager 设计

## 概述

将现有单城市天气页重构为 iOS 天气风格的多城市 Pager 模式，支持收藏城市管理、横滑切换城市、城市列表页，以及搜索添加新城市的预览弹层。

## 交互模型

### 主视图 — WeatherPagerScreen

- 全屏沉浸式，无顶部 AppBar
- `HorizontalPager` 横向滑动切换城市
  - Page 0：固定为"我的位置"（定位城市）
  - Page 1+：收藏的城市，按收藏顺序排列
- 底部居中：页面指示器（小圆点）
- 右下角：FAB 按钮（列表图标），进入城市列表页

### 首次启动与定位权限

- 首次进入触发定位权限申请
- 用户授权 → Page 0 显示当前位置天气
- 用户拒绝 → Page 0 降级显示默认城市（北京）天气 + 顶部可关闭的提示条"开启定位可查看当前位置天气"

### 城市列表页 — CityListScreen

- 全屏导航目的地（`navigate("city_list")`）
- 顶部：大标题"天气"（左）+ 设置按钮"⋯"（右，预留）
- 内容：垂直滚动的城市卡片列表
  - 第一张始终是"我的位置"（带副标题）
  - 每张卡片展示：城市名、更新时间、天气描述、当前温度、高/低温
  - 卡片背景根据天气状况有色调变化（复用 accentColor 体系）
- 底部悬浮搜索框（圆角、半透明背景）
- 点击已有城市卡片 → `popBackStack` 回到 Pager 并跳到对应页
- 手势返回 / 左上角返回 → 回到 Pager

### 搜索与添加新城市

- 城市列表页底部搜索框，聚焦后展开搜索结果
- 搜索结果来自 Open-Meteo Geocoding API（复用 `SearchCityUseCase`）
- 点击搜索结果 → 弹出 `ModalBottomSheet`
  - 内容：该城市完整天气详情（复用天气详情组件）
  - 左上角 ✕ → 关闭
  - 右上角 + → 收藏该城市，关闭 Sheet，列表刷新

### 收藏操作

- 收藏入口：仅在搜索预览弹层中（右上角 + 按钮）
- 取消收藏：城市列表页，长按或左滑删除（待定，MVP 可以先不做）
- "我的位置"不可取消收藏

## 导航结构

```
AppNavHost (NavHost)
├── "weather_pager" — WeatherPagerScreen（startDestination）
└── "city_list" — CityListScreen
    └── ModalBottomSheet — CityPreviewSheet（不进入 NavHost）
```

路由参数：
- `city_list` → 无参数
- 从列表返回 Pager 时，通过 `savedStateHandle` 传递目标页 index

## 数据层设计

### FavoriteCityRepository 扩展

新增观察接口：

```kotlin
interface FavoriteCityRepository {
    suspend fun favoriteCities(): List<CityResult>
    fun observeFavorites(): Flow<List<CityResult>>  // 新增
    suspend fun addFavorite(city: CityResult)
    suspend fun removeFavorite(city: CityResult)
}
```

实现：内部用 `MutableStateFlow<List<CityResult>>` 维护状态，每次 add/remove 后更新 Flow。

### 状态模型

```kotlin
sealed interface PagerCity {
    data class MyLocation(val coordinates: Coordinates?) : PagerCity
    data class Favorite(val city: CityResult) : PagerCity
}

data class CityWeatherState(
    val city: PagerCity,
    val weather: WeatherUiState,  // Loading / Success / Error
)

data class WeatherPagerState(
    val pages: List<CityWeatherState>,
    val currentPage: Int,
    val locationDenied: Boolean,
    val showLocationBanner: Boolean,  // 降级提示条是否可见
)
```

### ViewModel 拆分

| ViewModel | 职责 |
|-----------|------|
| `WeatherPagerViewModel` | Pager 状态管理：定位 + 收藏列表、每页天气状态、页面切换 |
| `CityListViewModel` | 城市列表：加载各城市天气摘要（并发）、搜索、预览城市天气、添加收藏 |

### 天气加载策略

- Pager：当前页立即加载，`beyondBoundsPageCount = 1` 预加载相邻页
- 每个城市的天气独立为 `Map<PagerCity, WeatherUiState>`，互不影响
- 城市列表页进入时并发加载所有城市的当前天气（Open-Meteo 无 rate limit）

### 收藏变更的数据流

```
用户点击收藏 → FavoriteCityRepository.addFavorite()
             → observeFavorites() 发射新列表
             → WeatherPagerViewModel.collect → pages 追加新页
             → 触发新城市天气加载
```

## 组件设计

### 复用现有组件（无需改动）

- `CurrentWeatherHeroCard` — Pager 每页 / 预览弹层
- `DailyForecastCard` — Pager 每页 / 预览弹层
- `WeatherLoadingSkeleton` — 页面加载中
- `WeatherErrorPanel` — 加载失败

### 复用但需调整

- `WeatherSearchBar` → 移到城市列表页底部，改为悬浮样式
- `WeatherSearchResults` → 城市列表页内，覆盖在搜索框上方展开

### 新增组件

| 组件 | 说明 |
|------|------|
| `CityWeatherCard` | 城市列表页的卡片（城市名 + 天气摘要） |
| `PagerIndicator` | 底部小圆点页面指示器 |
| `LocationDeniedBanner` | 定位降级时的顶部提示条（可关闭） |
| `CityPreviewSheet` | ModalBottomSheet 容器（天气预览 + 收藏按钮） |

## 模块归属

| 改动 | 所属模块 |
|------|---------|
| `FavoriteCityRepository.observeFavorites()` | `domain` |
| `FavoriteCityRepositoryImpl` 实现 Flow | `data` |
| `WeatherPagerViewModel`, `CityListViewModel` | `feature-weather` |
| 所有新增 UI 组件与导航 | `feature-weather` |
| `App.kt` 改为 `AppNavHost` 入口 | `shared` (根) |

## 不做的事（MVP 边界）

- 城市卡片排序/拖拽重排
- 左滑删除收藏
- 设置页面内容
- 天气通知/小组件
- 城市卡片的天气背景图片
