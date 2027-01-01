# Android Modern Sample Lab

This standalone Android project currently contains runnable implementations and platform demonstrations for cases 01–22.

- Course entry: [Android Modern overview](../../learning/android-modern/README.md)
- Sample instructions: [Runnable sample lab](../../learning/android-modern/sample-lab.md)
- Toolchain baseline: [Compatibility matrix](../../learning/android-modern/compatibility-matrix.md)

Open this directory in Android Studio, or run `gradle :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug :app:assembleRelease :app:lintDebug :app:lintRelease` with JDK 17, Gradle 8.13, and Android SDK Platform 36.

## Implemented sample areas

- Case 01: Kotlin and Java Fragment View lifecycle, View Binding, and RecyclerView ViewHolder Binding.
- Case 02: ViewModel and SavedStateHandle.
- Case 03: viewModelScope, cancellation, and structured concurrency.
- Case 04: query StateFlow, flatMapLatest, Repository, sealed UiState, and lifecycle-aware collection.
- Case 05: Retrofit API, explicit OkHttp client, DTO-to-domain mapping, Repository, and MockWebServer tests.
- Case 06: Room Entity/DAO/Database, Flow-backed Repository, schema migration, and Robolectric tests.
- Case 07: Preferences DataStore, Repository, lifecycle-aware state collection, and persistence tests.
- Case 08: Navigation host, list/detail destinations, stable ID arguments, deep-link declaration, and route validation tests.
- Case 09: Hilt application setup, dependency module, Hilt ViewModel, and fake-repository behavior test.
- Case 10: PagingSource, Pager, PagingDataAdapter, cachedIn, and paging-testing snapshot test.
- Case 11: CoroutineWorker, unique WorkManager request, observable work state, and worker test.
- Case 12: Compose Material 3 LazyColumn screen with instrumented UI test.
- Case 13: Compose saveable state, LaunchedEffect, Snackbar, and Navigation Compose with UI test.
- Case 14: XML View + ComposeView + AndroidView interoperability screen.
- Case 15: Fake Repository and ViewModel success/failure tests.
- Case 16: R8-enabled Release build and Gson keep rules.
- Case 17: responsive Compose list-detail layout for compact and expanded widths.
- Case 18: Room-backed offline-first catalog sample and repository test.
- Case 19: Kotlin Multiplatform commonMain business logic consumed by Android, with iOS targets configured.
- Case 20: edge-to-edge Compose screen, safe drawing insets, and back-dismissable transient UI.
- Case 21: Credential Manager passkey retrieval boundary using server-generated WebAuthn request JSON.
- Case 22: single/multiple Photo Picker using Activity Result contracts without broad media permissions.

Case 04 uses deterministic fake data. Enter `Kotlin` to see a matching result; enter `error` to exercise the error state. The automated tests cover success, failure, and cancellation of an outdated query.

All 22 cases now have a Sample Lab implementation or platform demonstration; verify the exact automated/manual coverage in the Sample Lab guide. See the implementation batches in [the Sample Lab guide](../../learning/android-modern/sample-lab.md). A guide or code snippet is not counted as an implemented sample.
