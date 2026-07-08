# City Favorites & Multi-City Weather Pager Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refactor the single-city weather screen into an iOS-Weather-style horizontal Pager with a fixed "My Location" page, favorited city pages, a city list screen with live weather summaries, and a search-to-preview bottom sheet for adding new cities.

**Architecture:** Compose Navigation NavHost with two destinations (`weather_pager`, `city_list`). WeatherPagerScreen uses HorizontalPager; CityListScreen uses ModalBottomSheet for search previews. Two new ViewModels replace the existing WeatherViewModel. FavoriteCityRepository gains a `Flow`-based observation API to propagate favorites changes reactively.

**Tech Stack:** Kotlin 2.4, Compose Multiplatform 1.11.1, Compose Navigation 2.9.2 (already in version catalog, not yet wired), Material3, Koin 4.2.2, Ktor 3.5.0, moko-permissions 0.20.1, multiplatform-settings 1.3.0, kotlinx.coroutines 1.11.0.

**Verify command (run after each task):** `./gradlew :androidApp:assembleDebug`

---

## File Structure

### New Files

| File | Responsibility |
|------|---------------|
| `shared/feature-weather/.../presentation/model/PagerCity.kt` | `PagerCity` sealed interface + `CityWeatherState` + `WeatherPagerState` state models |
| `shared/feature-weather/.../presentation/WeatherPagerViewModel.kt` | Pager state: location + favorites list, per-page weather, page switching |
| `shared/feature-weather/.../presentation/CityListViewModel.kt` | City list: concurrent weather loading, search, preview, add favorite |
| `shared/feature-weather/.../presentation/WeatherPagerScreen.kt` | HorizontalPager + FAB + PagerIndicator |
| `shared/feature-weather/.../presentation/CityListScreen.kt` | City list + floating search bar + ModalBottomSheet preview |
| `shared/feature-weather/.../presentation/components/CityWeatherCard.kt` | City list card (name + weather summary) |
| `shared/feature-weather/.../presentation/components/PagerIndicator.kt` | Dot indicator |
| `shared/feature-weather/.../presentation/components/LocationDeniedBanner.kt` | Dismissible banner |
| `shared/feature-weather/.../presentation/navigation/AppNavHost.kt` | NavHost with two routes |

(All `...` paths expand to `src/commonMain/kotlin/com/yongda/weatherapp`)

### Modified Files

| File | Change |
|------|--------|
| `shared/domain/.../domain/repository/FavoriteCityRepository.kt` | Add `observeFavorites(): Flow<List<CityResult>>` |
| `shared/data/.../data/repository/FavoriteCityRepositoryImpl.kt` | Implement Flow with internal `MutableStateFlow` |
| `shared/domain/.../domain/di/DomainModule.kt` | Register new UseCases if needed |
| `shared/data/.../data/di/DataModule.kt` | No change needed (already registered) |
| `shared/feature-weather/.../presentation/di/FeatureWeatherModule.kt` | Register new ViewModels, remove old WeatherViewModel |
| `shared/src/commonMain/.../App.kt` | Replace `WeatherScreen()` with `AppNavHost()` |
| `shared/feature-weather/build.gradle.kts` | Add `navigation-compose` dependency |
| `shared/build.gradle.kts` | Add `navigation-compose` dependency |
| `shared/domain/src/commonTest/.../WeatherUseCaseTest.kt` | Update `InMemoryFavoriteCityRepository` to implement `observeFavorites()` |

### Retained Files (no changes needed)

| File | Used by |
|------|---------|
| `WeatherUiComponents.kt` — `CurrentWeatherHeroCard`, `DailyForecastCard`, `WeatherContentPanel`, `OfflineBanner`, `WeatherErrorPanel` | Pager pages + preview sheet |
| `WeatherLoadingSkeleton.kt` | Pager page loading state |
| `WeatherIcon.kt` | All weather display |
| `Theme files` (AppTheme, Color, Spacing, WeatherSemantic, Type) | All screens |

### Files to Delete

| File | Reason |
|------|--------|
| `shared/feature-weather/.../presentation/WeatherScreen.kt` | Replaced by `WeatherPagerScreen.kt` + `AppNavHost.kt` |
| `shared/feature-weather/.../presentation/WeatherViewModel.kt` | Replaced by `WeatherPagerViewModel.kt` + `CityListViewModel.kt` |

---

## Task 1: Add navigation-compose dependency to feature-weather and shared modules

**Files:**
- Modify: `shared/feature-weather/build.gradle.kts:27-43`
- Modify: `shared/build.gradle.kts:37-53`

- [ ] **Step 1: Add navigation-compose to feature-weather module**

In `shared/feature-weather/build.gradle.kts`, add inside `commonMain.dependencies`:

```kotlin
implementation(libs.navigation.compose)
```

Add it after the existing `implementation(libs.compose.ui)` line. The full `commonMain.dependencies` block becomes:

```kotlin
commonMain.dependencies {
    api(projects.shared.domain)
    implementation(projects.shared.core)
    implementation(libs.koin.core)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.navigation.compose)
    implementation(libs.compose.components.resources)
    implementation(libs.compose.uiToolingPreview)
    implementation(libs.androidx.lifecycle.viewmodelCompose)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.moko.permissions.compose)
    implementation(libs.moko.permissions.location)
}
```

- [ ] **Step 2: Add navigation-compose to shared root module**

In `shared/build.gradle.kts`, add inside `commonMain.dependencies`:

```kotlin
implementation(libs.navigation.compose)
```

Add it after the existing `implementation(libs.compose.ui)` line.

- [ ] **Step 3: Verify build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL (navigation-compose resolves from version catalog `navigationCompose = "2.9.2"`)

- [ ] **Step 4: Commit**

```bash
git add shared/feature-weather/build.gradle.kts shared/build.gradle.kts
git commit -m "chore: add navigation-compose dependency to feature-weather and shared modules"
```

---

## Task 2: Extend FavoriteCityRepository with observeFavorites() Flow

**Files:**
- Modify: `shared/domain/src/commonMain/kotlin/com/yongda/weatherapp/domain/repository/FavoriteCityRepository.kt`
- Modify: `shared/data/src/commonMain/kotlin/com/yongda/weatherapp/data/repository/FavoriteCityRepositoryImpl.kt`
- Modify: `shared/domain/src/commonTest/kotlin/com/yongda/weatherapp/domain/usecase/WeatherUseCaseTest.kt`

- [ ] **Step 1: Add observeFavorites() to the domain interface**

Replace the full content of `FavoriteCityRepository.kt`:

```kotlin
package com.yongda.weatherapp.domain.repository

import com.yongda.weatherapp.domain.model.CityResult
import kotlinx.coroutines.flow.Flow

/** 收藏城市仓库契约。 */
interface FavoriteCityRepository {
    fun observeFavorites(): Flow<List<CityResult>>
    suspend fun favoriteCities(): List<CityResult>
    suspend fun addFavorite(city: CityResult)
    suspend fun removeFavorite(city: CityResult)
}
```

- [ ] **Step 2: Implement observeFavorites() in FavoriteCityRepositoryImpl**

Replace the full content of `FavoriteCityRepositoryImpl.kt`:

```kotlin
package com.yongda.weatherapp.data.repository

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.Settings
import com.russhwolf.settings.serialization.decodeValueOrNull
import com.russhwolf.settings.serialization.encodeValue
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.hasSameIdentityAs
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
private data class FavoriteCityList(
    val cities: List<CityResult>,
)

@OptIn(ExperimentalSettingsApi::class, ExperimentalSerializationApi::class)
class FavoriteCityRepositoryImpl(
    settingsFactory: () -> Settings = { Settings() },
) : FavoriteCityRepository {

    private val settings: Settings by lazy(settingsFactory)
    private val _favorites = MutableStateFlow<List<CityResult>>(emptyList())
    private var initialized = false

    private fun ensureInitialized() {
        if (!initialized) {
            _favorites.value = loadFromSettings()
            initialized = true
        }
    }

    override fun observeFavorites(): Flow<List<CityResult>> {
        ensureInitialized()
        return _favorites.asStateFlow()
    }

    override suspend fun favoriteCities(): List<CityResult> {
        ensureInitialized()
        return _favorites.value
    }

    override suspend fun addFavorite(city: CityResult) {
        ensureInitialized()
        val current = _favorites.value
        if (current.any { it.hasSameIdentityAs(city) }) return
        val updated = current + city
        saveToSettings(updated)
        _favorites.value = updated
    }

    override suspend fun removeFavorite(city: CityResult) {
        ensureInitialized()
        val updated = _favorites.value.filterNot { it.hasSameIdentityAs(city) }
        saveToSettings(updated)
        _favorites.value = updated
    }

    private fun loadFromSettings(): List<CityResult> =
        runCatching {
            settings.decodeValueOrNull(FavoriteCityList.serializer(), KEY_FAVORITE_CITIES)?.cities
        }.getOrNull().orEmpty()

    private fun saveToSettings(cities: List<CityResult>) {
        settings.encodeValue(
            serializer = FavoriteCityList.serializer(),
            key = KEY_FAVORITE_CITIES,
            value = FavoriteCityList(cities),
        )
    }

    private companion object {
        const val KEY_FAVORITE_CITIES = "favorite_cities"
    }
}
```

- [ ] **Step 3: Update InMemoryFavoriteCityRepository in test to implement observeFavorites()**

In `WeatherUseCaseTest.kt`, replace the `InMemoryFavoriteCityRepository` inner class:

```kotlin
private class InMemoryFavoriteCityRepository(
    initialFavorites: List<CityResult> = emptyList(),
) : FavoriteCityRepository {
    private val _favorites = kotlinx.coroutines.flow.MutableStateFlow(initialFavorites.toList())

    override fun observeFavorites(): kotlinx.coroutines.flow.Flow<List<CityResult>> =
        _favorites.asStateFlow()

    override suspend fun favoriteCities(): List<CityResult> = _favorites.value

    override suspend fun addFavorite(city: CityResult) {
        _favorites.value = _favorites.value + city
    }

    override suspend fun removeFavorite(city: CityResult) {
        _favorites.value = _favorites.value.filterNot { it.hasSameIdentityAs(city) }
    }
}
```

Add this import at the top of the test file:

```kotlin
import kotlinx.coroutines.flow.asStateFlow
```

- [ ] **Step 4: Run tests**

Run: `./gradlew :shared:domain:allTests`
Expected: All existing tests PASS (the behavior hasn't changed, only the internal storage mechanism)

- [ ] **Step 5: Run full build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add shared/domain/src/commonMain/kotlin/com/yongda/weatherapp/domain/repository/FavoriteCityRepository.kt \
       shared/data/src/commonMain/kotlin/com/yongda/weatherapp/data/repository/FavoriteCityRepositoryImpl.kt \
       shared/domain/src/commonTest/kotlin/com/yongda/weatherapp/domain/usecase/WeatherUseCaseTest.kt
git commit -m "feat: add observeFavorites() Flow to FavoriteCityRepository"
```

---

## Task 3: Create state models (PagerCity, CityWeatherState, WeatherPagerState)

**Files:**
- Create: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/model/PagerCity.kt`

- [ ] **Step 1: Create the state models file**

```kotlin
package com.yongda.weatherapp.presentation.model

import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.model.WeatherInfo

sealed interface PagerCity {
    data class MyLocation(val coordinates: Coordinates?) : PagerCity
    data class Favorite(val city: CityResult) : PagerCity
}

sealed interface CityWeatherUiState {
    data object Loading : CityWeatherUiState
    data class Success(
        val weather: WeatherInfo,
        val fromCache: Boolean,
        val timestamp: Long,
    ) : CityWeatherUiState
    data class Error(val message: String) : CityWeatherUiState
}

data class CityWeatherState(
    val city: PagerCity,
    val weatherState: CityWeatherUiState,
)

data class WeatherPagerState(
    val pages: List<CityWeatherState> = emptyList(),
    val currentPage: Int = 0,
    val locationDenied: Boolean = false,
    val showLocationBanner: Boolean = false,
)

fun PagerCity.displayName(): String = when (this) {
    is PagerCity.MyLocation -> "我的位置"
    is PagerCity.Favorite -> city.name
}

fun PagerCity.coordinates(): Coordinates? = when (this) {
    is PagerCity.MyLocation -> coordinates
    is PagerCity.Favorite -> city.coordinates
}
```

- [ ] **Step 2: Verify build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/model/PagerCity.kt
git commit -m "feat: add PagerCity state models for multi-city pager"
```

---

## Task 4: Create WeatherPagerViewModel

**Files:**
- Create: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/WeatherPagerViewModel.kt`

- [ ] **Step 1: Create WeatherPagerViewModel**

```kotlin
package com.yongda.weatherapp.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yongda.weatherapp.domain.location.LocationException
import com.yongda.weatherapp.domain.location.LocationProvider
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository
import com.yongda.weatherapp.domain.usecase.GetWeatherUseCase
import com.yongda.weatherapp.presentation.model.CityWeatherState
import com.yongda.weatherapp.presentation.model.CityWeatherUiState
import com.yongda.weatherapp.presentation.model.PagerCity
import com.yongda.weatherapp.presentation.model.WeatherPagerState
import com.yongda.weatherapp.presentation.model.coordinates
import dev.icerock.moko.permissions.DeniedAlwaysException
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.RequestCanceledException
import dev.icerock.moko.permissions.location.LOCATION
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val BEIJING_LAT = 39.9042
private const val BEIJING_LON = 116.4074

class WeatherPagerViewModel(
    private val permissionsController: PermissionsController,
    private val getWeather: GetWeatherUseCase,
    private val favoriteCityRepository: FavoriteCityRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(WeatherPagerState())
    val state: StateFlow<WeatherPagerState> = _state.asStateFlow()

    private val weatherJobs = mutableMapOf<Int, Job>()

    init {
        observeFavorites()
        requestLocationAndLoad()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            favoriteCityRepository.observeFavorites().collect { favorites ->
                _state.update { current ->
                    val myLocation = current.pages.firstOrNull()
                        ?: CityWeatherState(
                            city = PagerCity.MyLocation(null),
                            weatherState = CityWeatherUiState.Loading,
                        )
                    val favoritePages = favorites.map { city ->
                        current.pages.find {
                            it.city is PagerCity.Favorite && it.city.city == city
                        } ?: CityWeatherState(
                            city = PagerCity.Favorite(city),
                            weatherState = CityWeatherUiState.Loading,
                        )
                    }
                    val newPages = listOf(myLocation) + favoritePages
                    current.copy(
                        pages = newPages,
                        currentPage = current.currentPage.coerceAtMost(
                            (newPages.size - 1).coerceAtLeast(0),
                        ),
                    )
                }
                loadWeatherForNewPages()
            }
        }
    }

    private fun requestLocationAndLoad() {
        viewModelScope.launch {
            try {
                permissionsController.providePermission(Permission.LOCATION)
                val coords = locationProvider.currentLocation()
                _state.update { current ->
                    val updated = current.pages.toMutableList()
                    if (updated.isNotEmpty()) {
                        updated[0] = updated[0].copy(city = PagerCity.MyLocation(coords))
                    }
                    current.copy(pages = updated, locationDenied = false, showLocationBanner = false)
                }
                loadWeatherForPage(0)
            } catch (_: DeniedAlwaysException) {
                handleLocationDenied()
            } catch (_: DeniedException) {
                handleLocationDenied()
            } catch (_: RequestCanceledException) {
                handleLocationDenied()
            } catch (_: LocationException) {
                handleLocationDenied()
            }
        }
    }

    private fun handleLocationDenied() {
        val fallback = Coordinates(BEIJING_LAT, BEIJING_LON)
        _state.update { current ->
            val updated = current.pages.toMutableList()
            if (updated.isNotEmpty()) {
                updated[0] = updated[0].copy(city = PagerCity.MyLocation(fallback))
            }
            current.copy(pages = updated, locationDenied = true, showLocationBanner = true)
        }
        loadWeatherForPage(0)
    }

    fun dismissLocationBanner() {
        _state.update { it.copy(showLocationBanner = false) }
    }

    fun selectPage(index: Int) {
        _state.update { it.copy(currentPage = index) }
    }

    fun loadWeatherForPage(pageIndex: Int) {
        val page = _state.value.pages.getOrNull(pageIndex) ?: return
        val coords = page.city.coordinates() ?: return
        weatherJobs[pageIndex]?.cancel()
        weatherJobs[pageIndex] = viewModelScope.launch {
            _state.update { current ->
                val updated = current.pages.toMutableList()
                updated[pageIndex] = updated[pageIndex].copy(
                    weatherState = CityWeatherUiState.Loading,
                )
                current.copy(pages = updated)
            }
            getWeather(coords)
                .catch { e ->
                    _state.update { current ->
                        val updated = current.pages.toMutableList()
                        if (pageIndex < updated.size) {
                            updated[pageIndex] = updated[pageIndex].copy(
                                weatherState = CityWeatherUiState.Error(
                                    e.message ?: "未知错误",
                                ),
                            )
                        }
                        current.copy(pages = updated)
                    }
                }
                .collect { result ->
                    _state.update { current ->
                        val updated = current.pages.toMutableList()
                        if (pageIndex < updated.size) {
                            updated[pageIndex] = updated[pageIndex].copy(
                                weatherState = CityWeatherUiState.Success(
                                    weather = result.weather,
                                    fromCache = result.fromCache,
                                    timestamp = result.timestamp,
                                ),
                            )
                        }
                        current.copy(pages = updated)
                    }
                }
        }
    }

    private fun loadWeatherForNewPages() {
        _state.value.pages.forEachIndexed { index, page ->
            if (page.weatherState is CityWeatherUiState.Loading && page.city.coordinates() != null) {
                if (weatherJobs[index]?.isActive != true) {
                    loadWeatherForPage(index)
                }
            }
        }
    }
}
```

- [ ] **Step 2: Verify build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/WeatherPagerViewModel.kt
git commit -m "feat: add WeatherPagerViewModel for multi-city pager state management"
```

---

## Task 5: Create CityListViewModel

**Files:**
- Create: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/CityListViewModel.kt`

- [ ] **Step 1: Create CityListViewModel**

```kotlin
package com.yongda.weatherapp.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yongda.weatherapp.domain.GeocodingException
import com.yongda.weatherapp.domain.model.CityResult
import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.domain.model.WeatherInfo
import com.yongda.weatherapp.domain.model.WeatherResult
import com.yongda.weatherapp.domain.repository.FavoriteCityRepository
import com.yongda.weatherapp.domain.usecase.GetWeatherUseCase
import com.yongda.weatherapp.domain.usecase.SearchCityUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CityListEntry(
    val city: CityResult,
    val isMyLocation: Boolean,
    val weather: CityListWeatherState,
)

sealed interface CityListWeatherState {
    data object Loading : CityListWeatherState
    data class Loaded(
        val temperature: Double,
        val temperatureMax: Double,
        val temperatureMin: Double,
        val description: String,
    ) : CityListWeatherState
    data object Failed : CityListWeatherState
}

data class PreviewState(
    val city: CityResult,
    val weather: PreviewWeatherState,
)

sealed interface PreviewWeatherState {
    data object Loading : PreviewWeatherState
    data class Success(
        val weather: WeatherInfo,
        val fromCache: Boolean,
        val timestamp: Long,
    ) : PreviewWeatherState
    data class Error(val message: String) : PreviewWeatherState
}

class CityListViewModel(
    private val getWeather: GetWeatherUseCase,
    private val searchCity: SearchCityUseCase,
    private val favoriteCityRepository: FavoriteCityRepository,
    private val myLocationCoordinates: Coordinates?,
) : ViewModel() {

    private val _entries = MutableStateFlow<List<CityListEntry>>(emptyList())
    val entries: StateFlow<List<CityListEntry>> = _entries.asStateFlow()

    private val _searchResults = MutableStateFlow<List<CityResult>>(emptyList())
    val searchResults: StateFlow<List<CityResult>> = _searchResults.asStateFlow()

    private val _previewState = MutableStateFlow<PreviewState?>(null)
    val previewState: StateFlow<PreviewState?> = _previewState.asStateFlow()

    private var searchJob: Job? = null

    init {
        loadCityList()
    }

    private fun loadCityList() {
        viewModelScope.launch {
            val favorites = favoriteCityRepository.favoriteCities()
            val myLocationEntry = CityListEntry(
                city = CityResult(
                    name = "我的位置",
                    country = null,
                    admin1 = null,
                    coordinates = myLocationCoordinates ?: Coordinates(39.9042, 116.4074),
                ),
                isMyLocation = true,
                weather = CityListWeatherState.Loading,
            )
            val favoriteEntries = favorites.map { city ->
                CityListEntry(
                    city = city,
                    isMyLocation = false,
                    weather = CityListWeatherState.Loading,
                )
            }
            _entries.value = listOf(myLocationEntry) + favoriteEntries
            loadAllWeather()
        }
    }

    private fun loadAllWeather() {
        viewModelScope.launch {
            coroutineScope {
                _entries.value.mapIndexed { index, entry ->
                    async {
                        val coords = entry.city.coordinates
                        try {
                            val result = getWeather(coords).first { !it.fromCache || true }
                            val loaded = CityListWeatherState.Loaded(
                                temperature = result.weather.current.temperature,
                                temperatureMax = result.weather.dailyForecast.firstOrNull()?.temperatureMax
                                    ?: result.weather.current.temperature,
                                temperatureMin = result.weather.dailyForecast.firstOrNull()?.temperatureMin
                                    ?: result.weather.current.temperature,
                                description = result.weather.current.condition.description,
                            )
                            index to loaded
                        } catch (_: Exception) {
                            index to CityListWeatherState.Failed
                        }
                    }
                }.awaitAll().forEach { (index, weatherState) ->
                    _entries.update { current ->
                        current.toMutableList().also {
                            if (index < it.size) {
                                it[index] = it[index].copy(weather = weatherState)
                            }
                        }
                    }
                }
            }
        }
    }

    fun search(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            try {
                _searchResults.value = searchCity(query)
            } catch (_: GeocodingException) {
                _searchResults.value = emptyList()
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _searchResults.value = emptyList()
    }

    fun previewCity(city: CityResult) {
        _previewState.value = PreviewState(city = city, weather = PreviewWeatherState.Loading)
        viewModelScope.launch {
            getWeather(city.coordinates)
                .catch { e ->
                    _previewState.update { current ->
                        current?.copy(
                            weather = PreviewWeatherState.Error(e.message ?: "未知错误"),
                        )
                    }
                }
                .collect { result ->
                    _previewState.update { current ->
                        current?.copy(
                            weather = PreviewWeatherState.Success(
                                weather = result.weather,
                                fromCache = result.fromCache,
                                timestamp = result.timestamp,
                            ),
                        )
                    }
                }
        }
    }

    fun dismissPreview() {
        _previewState.value = null
    }

    fun addFavorite(city: CityResult) {
        viewModelScope.launch {
            favoriteCityRepository.addFavorite(city)
            _previewState.value = null
            _searchResults.value = emptyList()
            loadCityList()
        }
    }
}
```

- [ ] **Step 2: Verify build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/CityListViewModel.kt
git commit -m "feat: add CityListViewModel for city list with weather summaries and search"
```

---

## Task 6: Create new UI components (PagerIndicator, LocationDeniedBanner, CityWeatherCard)

**Files:**
- Create: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/components/PagerIndicator.kt`
- Create: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/components/LocationDeniedBanner.kt`
- Create: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/components/CityWeatherCard.kt`

- [ ] **Step 1: Create PagerIndicator**

```kotlin
package com.yongda.weatherapp.presentation.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
fun PagerIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            val size by animateDpAsState(
                targetValue = if (isSelected) 8.dp else 6.dp,
                label = "indicator_size",
            )
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
                        },
                    ),
            )
        }
    }
}
```

- [ ] **Step 2: Create LocationDeniedBanner**

```kotlin
package com.yongda.weatherapp.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yongda.weatherapp.presentation.theme.spacing

@Composable
fun LocationDeniedBanner(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = MaterialTheme.spacing.md,
                    end = MaterialTheme.spacing.xs,
                    top = MaterialTheme.spacing.xs,
                    bottom = MaterialTheme.spacing.xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
        ) {
            Text(
                text = "开启定位可查看当前位置天气",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp),
            ) {
                Text(
                    text = "✕",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}
```

- [ ] **Step 3: Create CityWeatherCard**

```kotlin
package com.yongda.weatherapp.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yongda.weatherapp.presentation.CityListWeatherState
import com.yongda.weatherapp.presentation.theme.spacing
import kotlin.math.roundToInt

@Composable
fun CityWeatherCard(
    cityName: String,
    subtitle: String?,
    weatherState: CityListWeatherState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
            ) {
                Text(
                    text = cityName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when (weatherState) {
                    is CityListWeatherState.Loaded -> {
                        Text(
                            text = weatherState.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is CityListWeatherState.Loading -> {
                        Text(
                            text = "加载中...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is CityListWeatherState.Failed -> {
                        Text(
                            text = "加载失败",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            when (weatherState) {
                is CityListWeatherState.Loaded -> {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${weatherState.temperature.roundToInt()}°",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Light,
                        )
                        Text(
                            text = "最高 ${weatherState.temperatureMax.roundToInt()}° 最低 ${weatherState.temperatureMin.roundToInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                else -> {
                    Box(modifier = Modifier)
                }
            }
        }
    }
}
```

- [ ] **Step 4: Verify build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/components/PagerIndicator.kt \
       shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/components/LocationDeniedBanner.kt \
       shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/components/CityWeatherCard.kt
git commit -m "feat: add PagerIndicator, LocationDeniedBanner, CityWeatherCard components"
```

---

## Task 7: Create WeatherPagerScreen

**Files:**
- Create: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/WeatherPagerScreen.kt`

- [ ] **Step 1: Create WeatherPagerScreen**

```kotlin
package com.yongda.weatherapp.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.yongda.weatherapp.presentation.components.LocationDeniedBanner
import com.yongda.weatherapp.presentation.components.PagerIndicator
import com.yongda.weatherapp.presentation.components.WeatherContentPanel
import com.yongda.weatherapp.presentation.components.WeatherErrorPanel
import com.yongda.weatherapp.presentation.components.WeatherLoadingSkeleton
import com.yongda.weatherapp.presentation.model.CityWeatherUiState
import com.yongda.weatherapp.presentation.model.PagerCity
import com.yongda.weatherapp.presentation.model.WeatherPagerState
import com.yongda.weatherapp.presentation.model.displayName
import com.yongda.weatherapp.presentation.theme.accentColor
import com.yongda.weatherapp.presentation.theme.spacing
import com.yongda.weatherapp.presentation.theme.weatherSemantic

@Composable
fun WeatherPagerScreen(
    viewModel: WeatherPagerViewModel,
    onNavigateToCityList: () -> Unit,
    initialPage: Int? = null,
) {
    val state by viewModel.state.collectAsState()

    if (state.pages.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            WeatherLoadingSkeleton()
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage ?: state.currentPage,
        pageCount = { state.pages.size },
    )

    LaunchedEffect(initialPage) {
        if (initialPage != null && initialPage != pagerState.currentPage) {
            pagerState.scrollToPage(initialPage)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            viewModel.selectPage(page)
            viewModel.loadWeatherForPage(page)
        }
    }

    val currentPageState = state.pages.getOrNull(pagerState.currentPage)
    val accentBrush = rememberPagerAccentBackground(currentPageState?.weatherState)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(accentBrush),
        )
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onNavigateToCityList,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Text("☰")
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                ) { pageIndex ->
                    val pageState = state.pages.getOrNull(pageIndex) ?: return@HorizontalPager
                    WeatherPage(
                        pagerState = state,
                        pageIndex = pageIndex,
                        onDismissBanner = { viewModel.dismissLocationBanner() },
                        onRetry = { viewModel.loadWeatherForPage(pageIndex) },
                    )
                }
                PagerIndicator(
                    pageCount = state.pages.size,
                    currentPage = pagerState.currentPage,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = MaterialTheme.spacing.xl),
                )
            }
        }
    }
}

@Composable
private fun WeatherPage(
    pagerState: WeatherPagerState,
    pageIndex: Int,
    onDismissBanner: () -> Unit,
    onRetry: () -> Unit,
) {
    val page = pagerState.pages[pageIndex]
    val cityName = page.city.displayName()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = MaterialTheme.spacing.md),
    ) {
        if (pageIndex == 0 && pagerState.showLocationBanner) {
            LocationDeniedBanner(
                onDismiss = onDismissBanner,
                modifier = Modifier.padding(top = MaterialTheme.spacing.sm),
            )
        }
        when (val weather = page.weatherState) {
            is CityWeatherUiState.Loading -> {
                WeatherLoadingSkeleton(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = MaterialTheme.spacing.sm),
                )
            }
            is CityWeatherUiState.Success -> {
                WeatherContentPanel(
                    cityName = cityName,
                    weather = weather.weather,
                    fromCache = weather.fromCache,
                    timestamp = weather.timestamp,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            is CityWeatherUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    WeatherErrorPanel(
                        message = weather.message,
                        onRetry = onRetry,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberPagerAccentBackground(weatherState: CityWeatherUiState?): Brush {
    val semantic = MaterialTheme.weatherSemantic
    val scheme = MaterialTheme.colorScheme
    val accent = when (weatherState) {
        is CityWeatherUiState.Success -> weatherState.weather.current.condition.accentColor(semantic)
        else -> scheme.primary
    }
    return androidx.compose.runtime.remember(weatherState, accent, scheme.primaryContainer, scheme.background) {
        Brush.verticalGradient(
            colors = listOf(
                accent.copy(alpha = 0.18f),
                scheme.primaryContainer.copy(alpha = 0.20f),
                scheme.background,
                scheme.background,
            ),
        )
    }
}
```

- [ ] **Step 2: Verify build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/WeatherPagerScreen.kt
git commit -m "feat: add WeatherPagerScreen with HorizontalPager and FAB"
```

---

## Task 8: Create CityListScreen with search and preview sheet

**Files:**
- Create: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/CityListScreen.kt`

- [ ] **Step 1: Create CityListScreen**

```kotlin
package com.yongda.weatherapp.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yongda.weatherapp.presentation.components.CityWeatherCard
import com.yongda.weatherapp.presentation.components.WeatherContentPanel
import com.yongda.weatherapp.presentation.components.WeatherErrorPanel
import com.yongda.weatherapp.presentation.components.WeatherLoadingSkeleton
import com.yongda.weatherapp.presentation.components.WeatherSearchResults
import com.yongda.weatherapp.presentation.theme.spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityListScreen(
    viewModel: CityListViewModel,
    onSelectCity: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val entries by viewModel.entries.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val previewState by viewModel.previewState.collectAsState()
    var query by remember { mutableStateOf("") }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = MaterialTheme.spacing.md,
                            vertical = MaterialTheme.spacing.sm,
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "天气",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    IconButton(
                        onClick = { /* 设置按钮预留 */ },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Text(
                            text = "⋯",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = MaterialTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
                ) {
                    itemsIndexed(
                        items = entries,
                        key = { index, entry ->
                            if (entry.isMyLocation) "my_location"
                            else "${entry.city.name}-${entry.city.coordinates.latitude}"
                        },
                    ) { index, entry ->
                        CityWeatherCard(
                            cityName = entry.city.name,
                            subtitle = if (entry.isMyLocation) "我的位置" else entry.city.admin1,
                            weatherState = entry.weather,
                            onClick = {
                                onSelectCity(index)
                            },
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(MaterialTheme.spacing.md),
                ) {
                    if (searchResults.isNotEmpty()) {
                        WeatherSearchResults(
                            results = searchResults,
                            onSelect = { city ->
                                viewModel.previewCity(city)
                            },
                            modifier = Modifier.padding(bottom = MaterialTheme.spacing.sm),
                        )
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            viewModel.search(it)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.extraLarge,
                        placeholder = {
                            Text(
                                text = "搜索城市",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
                        ),
                    )
                }
            }
        }
    }

    if (previewState != null) {
        val preview = previewState!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissPreview() },
            sheetState = sheetState,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MaterialTheme.spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { viewModel.dismissPreview() }) {
                        Text(
                            text = "✕",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = preview.city.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(onClick = { viewModel.addFavorite(preview.city) }) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                when (val weather = preview.weather) {
                    is PreviewWeatherState.Loading -> {
                        WeatherLoadingSkeleton(
                            modifier = Modifier.padding(MaterialTheme.spacing.md),
                        )
                    }
                    is PreviewWeatherState.Success -> {
                        WeatherContentPanel(
                            cityName = preview.city.name,
                            weather = weather.weather,
                            fromCache = weather.fromCache,
                            timestamp = weather.timestamp,
                            modifier = Modifier.padding(horizontal = MaterialTheme.spacing.md),
                        )
                    }
                    is PreviewWeatherState.Error -> {
                        WeatherErrorPanel(
                            message = weather.message,
                            onRetry = { viewModel.previewCity(preview.city) },
                            modifier = Modifier.padding(MaterialTheme.spacing.md),
                        )
                    }
                }
            }
        }
    }
}
```

- [ ] **Step 2: Verify build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/CityListScreen.kt
git commit -m "feat: add CityListScreen with city list, floating search, and preview sheet"
```

---

## Task 9: Create AppNavHost and wire up navigation

**Files:**
- Create: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/navigation/AppNavHost.kt`

- [ ] **Step 1: Create AppNavHost**

```kotlin
package com.yongda.weatherapp.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.yongda.weatherapp.presentation.CityListScreen
import com.yongda.weatherapp.presentation.CityListViewModel
import com.yongda.weatherapp.presentation.WeatherPagerScreen
import com.yongda.weatherapp.presentation.WeatherPagerViewModel
import com.yongda.weatherapp.presentation.model.PagerCity
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavHost() {
    val permissionsFactory = rememberPermissionsControllerFactory()
    val permissionsController = remember(permissionsFactory) {
        permissionsFactory.createPermissionsController()
    }
    BindEffect(permissionsController)

    val navController = rememberNavController()
    val pagerViewModel = koinViewModel<WeatherPagerViewModel> { parametersOf(permissionsController) }

    NavHost(
        navController = navController,
        startDestination = "weather_pager",
    ) {
        composable("weather_pager") { backStackEntry ->
            val targetPage = backStackEntry.savedStateHandle
                .get<Int>("target_page")
            WeatherPagerScreen(
                viewModel = pagerViewModel,
                onNavigateToCityList = {
                    navController.navigate("city_list")
                },
                initialPage = targetPage,
            )
        }
        composable("city_list") {
            val pagerState by pagerViewModel.state.collectAsState()
            val myLocationCoords = (pagerState.pages.firstOrNull()?.city as? PagerCity.MyLocation)
                ?.coordinates
            val cityListViewModel = koinViewModel<CityListViewModel> {
                parametersOf(myLocationCoords)
            }
            CityListScreen(
                viewModel = cityListViewModel,
                onSelectCity = { index ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("target_page", index)
                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                },
            )
        }
    }
}
```

- [ ] **Step 2: Verify build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/navigation/AppNavHost.kt
git commit -m "feat: add AppNavHost with weather_pager and city_list navigation"
```

---

## Task 10: Update Koin DI and wire App.kt entry point

**Files:**
- Modify: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/di/FeatureWeatherModule.kt`
- Modify: `shared/src/commonMain/kotlin/com/yongda/weatherapp/App.kt`

- [ ] **Step 1: Update FeatureWeatherModule to register new ViewModels**

Replace the full content of `FeatureWeatherModule.kt`:

```kotlin
package com.yongda.weatherapp.presentation.di

import com.yongda.weatherapp.domain.model.Coordinates
import com.yongda.weatherapp.presentation.CityListViewModel
import com.yongda.weatherapp.presentation.WeatherPagerViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val featureWeatherModule = module {
    viewModel { params ->
        WeatherPagerViewModel(
            permissionsController = params.get(),
            getWeather = get(),
            favoriteCityRepository = get(),
            locationProvider = get(),
        )
    }
    viewModel { params ->
        CityListViewModel(
            getWeather = get(),
            searchCity = get(),
            favoriteCityRepository = get(),
            myLocationCoordinates = params.getOrNull(),
        )
    }
}
```

- [ ] **Step 2: Update App.kt to use AppNavHost**

Replace the full content of `App.kt`:

```kotlin
package com.yongda.weatherapp

import androidx.compose.runtime.Composable
import com.yongda.weatherapp.presentation.navigation.AppNavHost
import com.yongda.weatherapp.presentation.theme.AppTheme

@Composable
fun App() {
    AppTheme {
        AppNavHost()
    }
}
```

- [ ] **Step 3: Verify build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/di/FeatureWeatherModule.kt \
       shared/src/commonMain/kotlin/com/yongda/weatherapp/App.kt
git commit -m "feat: wire AppNavHost, register new ViewModels in Koin"
```

---

## Task 11: Delete old WeatherScreen and WeatherViewModel

**Files:**
- Delete: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/WeatherScreen.kt`
- Delete: `shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/WeatherViewModel.kt`

- [ ] **Step 1: Delete WeatherScreen.kt**

```bash
rm shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/WeatherScreen.kt
```

- [ ] **Step 2: Delete WeatherViewModel.kt**

```bash
rm shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/WeatherViewModel.kt
```

- [ ] **Step 3: Check for any remaining references**

```bash
grep -rn "WeatherScreen\|WeatherViewModel" shared/src/ shared/feature-weather/src/ --include="*.kt"
```

Expected: No hits other than the new `WeatherPagerViewModel` and `WeatherPagerScreen` references. If old `WeatherScreen` import appears in `App.kt`, it should already be replaced in Task 10.

- [ ] **Step 4: Verify build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add -u shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/WeatherScreen.kt \
          shared/feature-weather/src/commonMain/kotlin/com/yongda/weatherapp/presentation/WeatherViewModel.kt
git commit -m "refactor: remove old WeatherScreen and WeatherViewModel"
```

---

## Task 12: Run tests and final verification

**Files:** No new files.

- [ ] **Step 1: Run domain tests**

Run: `./gradlew :shared:domain:allTests`
Expected: All tests PASS

- [ ] **Step 2: Run full Android build**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Run iOS compile check**

Run: `./gradlew :shared:compileKotlinIosArm64`
Expected: BUILD SUCCESSFUL (compiles to klib without Xcode SDK)

- [ ] **Step 4: Commit (if any final fixes were needed)**

```bash
git add -A
git commit -m "chore: fix any compilation issues from integration"
```
