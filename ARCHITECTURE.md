# Architecture & Technical Decisions

This document summarizes the bugs uncovered in the starter project, the architecture and library choices applied, and a roadmap for future evolutions.

---

## 1. Bugs, Traps & Anomalies Fixed

| Area | Issue Found | Fix Applied |
|---|---|---|
| **Network endpoint** | `AlbumApiService` pointed to `https://static.leboncoin.fr/img/shared/technical-test.json` (fails DNS resolution). | Switched to `https://leboncoin.github.io/android-technical-test/technical-test.json` (HTTP 200, 5,000 items across 100 albums). |
| **Memory leak** | `AnalyticsHelper` (app-scoped singleton) stored strong `Activity` `Context` references via `initialize(this)` in both `MainActivity` and `DetailsActivity`. | Injected `ApplicationContext` through Koin and removed `initialize(activity)`. Replaced `println()` with debug-guarded `Log.d`. |
| **Release logging leak** | `DataModule` checked `if (!BuildConfig.DEBUG)` and attached `HttpLoggingInterceptor.Level.BODY` in **release** builds. | Inverted to `if (BuildConfig.DEBUG)` with `Level.BASIC` to avoid leaking payloads and logging ~1.14 MB bodies in production. |
| **Coroutines & state** | `AlbumsViewModel` used `GlobalScope.launch`, `MutableSharedFlow(replay = 0)`, and swallowed all exceptions (including `CancellationException`). | Replaced with `viewModelScope`, `StateFlow<AlbumsUiState>` (`WhileSubscribed(5_000)`), and proper `CancellationException` rethrowing with explicit loading/error/offline UI states. |
| **Duplicate launcher icon** | Both `MainActivity` and `DetailsActivity` had `MAIN` / `LAUNCHER` intent-filters and `exported="true"`. | Migrated to single-activity Compose Navigation (`MainActivity` only) and removed `DetailsActivity`. |
| **Broken detail flow** | `MainActivity` passed no `Intent` extra to `DetailsActivity`, which only rendered a `work_in_progress` drawable. | Implemented type-safe Navigation Compose route `AlbumDetailRoute(itemId)` and full `AlbumDetailScreen` backed by reactive Room queries. |
| **Compose modifier bug** | `AlbumItem` reused its incoming `modifier` parameter on both the outer `Card` and inner `AsyncImage`. | Kept `modifier` strictly on the outer `Card` and used `Modifier` on inner children. |
| **Configuration changes** | `LaunchedEffect(Unit) { viewModel.loadAlbums() }` re-fetched all 5,000 items on every rotation. | Moved initial fetch into `AlbumsViewModel.init {}` guarded by `hasCachedAlbums()`, relying on Room `Flow` as single source of truth. |
| **Broken unit tests** | `AlbumsViewModelTest` failed to compile (wrong constructor arguments, `.value` called on `SharedFlow`, no coroutine test scope). | Rewrote and expanded unit tests across `:domain`, `:data`, and `:app` using `kotlinx-coroutines-test` and Turbine. |
| **Build config** | `dependencies {}` nested inside `android {}` in `:data`, mismatched `compileSdk` (`35` vs `36`), missing `consumer-rules.pro`, deprecated Retrofit converter, unused deps/plugins. | Moved `dependencies {}` to top level, aligned `compileSdk = 36` / `targetSdk = 36`, created `consumer-rules.pro`, migrated to Retrofit 3's official `converter-kotlinx-serialization`, and removed unused KSP/test deps. |
| **Accessibility & UI** | Fixed `height(120.dp)` in `AlbumItem`, hardcoded strings, missing edge-to-edge on detail screen, no dark-theme colors, no Coil placeholder/error drawables. | Used `heightIn(min = 120.dp)`, `strings.xml`, global `enableEdgeToEdge()`, dark/light `SparkTheme`, and Coil placeholder/error icons with descriptive `contentDescription`s. |

---

## 2. Multi-Module Architecture

The app follows **Clean Architecture** with **Unidirectional Data Flow (UDF)** across three Gradle modules:

```mermaid
flowchart LR
    APP[":app<br/>Compose UI, Navigation,<br/>ViewModels, Koin App Module"]
    DATA[":data<br/>Retrofit, Room DB, Mappers,<br/>Repository Impl, Koin Data Module"]
    DOMAIN[":domain (Pure Kotlin JVM)<br/>Album Model, Repository Interface,<br/>Use Cases"]

    APP --> DOMAIN
    APP --> DATA
    DATA --> DOMAIN
```

### Module responsibilities
- **`:domain`** (pure `kotlin-jvm`, zero Android or DI framework dependencies):
  - `Album` domain model (including `isFavorite`).
  - `AlbumRepository` contract.
  - Focused use cases: `ObserveAlbumsUseCase`, `ObserveAlbumByIdUseCase`, `RefreshAlbumsUseCase`, `ToggleFavoriteUseCase`.
- **`:data`** (Android library):
  - Retrofit + `kotlinx.serialization` remote data source (`AlbumApiService`, `AlbumDto`).
  - Room database (`AlbumDatabase`, `AlbumDao`, `FavoriteDao`, `AlbumEntity`, `FavoriteEntity`).
  - Mappers (`AlbumDto -> AlbumEntity`, `AlbumWithFavorite -> Album`).
  - Offline-first `AlbumRepositoryImpl` running I/O on an injected `CoroutineDispatcher`.
  - Koin `dataModule`.
- **`:app`** (Android application):
  - Single-activity `MainActivity` hosting `AppNavHost` (type-safe Navigation Compose routes).
  - Feature packages: `ui/albums` and `ui/detail` with state-hoisted composables, `@Immutable` UI states, and ViewModels.
  - `PhotoApp` configuring Koin and Coil 3's `SingletonImageLoader.Factory`.
  - Leak-free `AnalyticsHelper`.

---

## 3. Key Technical Choices & Justifications

| Choice | Justification |
|---|---|
| **Koin 4.1.0 (DI)** | Requested for this project; lightweight Kotlin DSL, zero annotation-processing/plugin overhead in `:app` and `:domain`, keeps `:domain` 100% framework-free, and integrates cleanly with Compose via `koinViewModel()` and `parametersOf(...)`. |
| **Room with decoupled `favorites` table** | Offline persistence survives process restarts. Storing favorites in a separate `favorites(id, created_at)` table joined via `LEFT JOIN` ensures remote catalog refreshes (`replaceAll` inside `@Transaction`) **never** wipe user favorites. |
| **Offline-first Single Source of Truth** | UI always observes Room `Flow`s. Initial startup skips the network when cache exists; explicit pull-to-refresh updates Room inside a transaction. On refresh failure, cached data remains visible with an informative snackbar (full error + Retry state is shown only when the cache is empty). |
| **Room `Flow` + `LazyColumn` (vs Paging 3)** | The dataset has 5,000 lightweight rows. Indexing `album_id`, using `LazyColumn` `key` + `contentType`, and letting Coil downsample images keeps scrolling smooth while enabling instant offline filtering (`All` / `Favorites`) and reactive heart toggles without `PagingData` diffing complexity. See the Evolution Roadmap for when to adopt Paging 3. |
| **Navigation Compose (type-safe routes)** | Single-activity architecture avoids duplicate launchers, keeps state and backstack cohesive, and passes `itemId: Int` cleanly via `@Serializable` `AlbumDetailRoute`. Extracting `route.itemId` in `AppNavHost` preserves it across process death while keeping `AlbumDetailViewModel` pure and JVM-testable. |
| **Coil 3 `SingletonImageLoader`** | Reuses the app's configured `OkHttpClient` (with `User-Agent` header and debug-only logging), allocates a shared 25% memory cache and 50 MB disk cache, and eliminates per-recomposition `ImageRequest` / `NetworkHeaders` allocations. |
| **Spark Design System + dark theme** | Uses Adevinta's existing `SparkTheme` (`lightSparkColors()` / `darkSparkColors()`), `Card`, `ChipTinted`, `ButtonFilled`, `Spinner`, and `Scaffold` with vector drawables to avoid pulling in the large `material-icons-extended` artifact. |
| **Retrofit 3 native Kotlinx Serialization converter** | Replaces the deprecated JakeWharton converter artifact with Retrofit's built-in `converter-kotlinx-serialization`. |

---

## 4. Testing Strategy

All modules have fast, deterministic JVM unit tests:

- **`:domain`** — `RefreshAlbumsUseCaseTest`: verifies cache-hit skip, empty-cache fetch, forced refresh, and error propagation.
- **`:data`** — `AlbumMappersTest`, `AlbumDtoSerializationTest`, `AlbumRepositoryImplTest`: verifies DTO/entity/domain mapping, unknown-key tolerance, favorite preservation across remote refresh, cache retention on network failure, `CancellationException` rethrow, and reactive favorite toggling.
- **`:app`** — `AlbumsViewModelTest`, `AlbumDetailViewModelTest`: verifies initial loading, cache reuse, error/retry recovery, offline refresh snackbar handling, `All`/`Favorites` filtering persisted in `SavedStateHandle`, detail state emissions, `NotFound` handling, and reactive favorite toggling (using `kotlinx-coroutines-test` and Turbine).

Run everything with:

```powershell
.\gradlew.bat :domain:test :data:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug
```

*(Note: this repo targets Gradle 8.11.1, so run with JDK 21 if your shell defaults to a newer JDK.)*

---

## 5. Bonus — Evolution Roadmap

### Short Term (Next Sprint)
1. **Search & Album Grouping:** Add debounced title search (`Flow.debounce` + SQL `LIKE` / FTS4 virtual table) and filtering by `albumId`.
2. **Database & Compose UI Tests:** Add Room in-memory DAO tests (verifying SQL `LEFT JOIN` and `@Transaction` behavior) and Compose UI tests covering list → detail navigation and favorite persistence.
3. **CI/CD & Quality Gates:** Add GitHub Actions workflow running unit tests, Android Lint, `ktlint`/Spotless, Detekt, and debug/release builds on every PR.
4. **R8 & Release Hardening:** Enable `isMinifyEnabled = true` and `isShrinkResources = true` for `release`, validate ProGuard/R8 rules on a signed release APK, and add **Baseline Profiles**.

### Medium Term (Scaling Features & Team)
5. **Feature-Based Multi-Modularization:** Split `:app` into `:feature:albums`, `:feature:detail`, `:core:ui`, `:core:network`, `:core:database`, and `:core:testing` with Gradle Convention Plugins (`build-logic`) to maximize parallel builds and enforce boundaries.
6. **Pagination (`Paging 3` + `RemoteMediator`):** If the backend moves to paginated endpoints or grows beyond ~10k–50k rows, adopt Room `PagingSource` + `RemoteMediator` while keeping `favorites` decoupled.
7. **Incremental Sync & Connectivity Awareness:** Use ETag / `If-Modified-Since` HTTP caching and a `NetworkMonitor` (`ConnectivityManager.NetworkCallback`) to avoid unnecessary 1.14 MB downloads and trigger automatic retry when back online.
8. **Adaptive Layouts:** Support tablets and foldables using a canonical list-detail layout (`ListDetailPaneScaffold`).

### Long Term (Production Polish)
9. **Observability & Analytics:** Replace the `AnalyticsHelper` stub with a real provider behind an interface, plus crash reporting and performance traces (startup, scroll jank via Macrobenchmark).
10. **Localization, Accessibility & Visual Regression:** Add French/English string resources (`values-fr`), TalkBack audit, minimum touch-target verification, and Paparazzi/Roborazzi screenshot tests.
