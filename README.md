# wear-compose-m3-square

English | [简体中文](README.zh-CN.md)

Restore **Wear Compose Material 3 scroll and page indicators** for square and rectangular watches. This independent Android library uses actual scroll and pager state, does not depend on Material 2, and delegates to current native AndroidX indicators on round devices. It is not an official Google or AndroidX library.

Wear Compose M3 removed its non-round renderers after 1.0.0-alpha33. This project forward-ports the flat branches rather than the entire old UI toolkit. See [upstream provenance](UPSTREAM.md).

## Features

| Component | Support |
|---|---|
| Vertical scrolling | `ScrollState`, `LazyListState`, `ScalingLazyListState`, `TransformingLazyColumnState` |
| Paging | Wear Foundation `PagerState`; horizontal pager indicator at the bottom, vertical pager indicator at the side |
| Screen shape | `ScreenShape.Auto` reads the system's round-screen flag; override with `Round` or `Rectangular` for previews or incorrect device configurations |
| Theme and direction | Uses the caller's Wear M3 theme colors; supports custom colors, horizontal RTL mirroring, placement on the logical end edge in RTL, and reversed lists |
| Scope | Decorative full-parent indicators, not draggable scrollbars; no interception of rotary input, touch, accessibility actions, or navigation |

## Installation

The library has not been published to Maven. **Recommended:** copy the `indicator/` module into your project, add `include(":indicator")` to `settings.gradle.kts`, and add `implementation(project(":indicator"))` to your app dependencies. The module uses AGP's built-in Kotlin and the Compose compiler plugin. Match the versions in the root build file.

For a local AAR, add the file and explicitly declare its transitive dependencies:

```kotlin
dependencies {
    implementation(files("libs/wear-compose-m3-square-0.1.1.aar"))
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.wear.compose:compose-foundation:1.7.2")
    implementation("androidx.wear.compose:compose-material3:1.7.2")
}
```

Minimum Android API: **26**. The reference build uses Wear Compose **1.7.2** and the Compose BOM **2026.12.00**. Compatibility with other versions has not been established.


Planned Maven Central coordinates: `io.github.guoyujie666:wear-compose-m3-square:0.1.1`.
Once Central publication is verified, the Maven dependency will be:
```kotlin
implementation("io.github.guoyujie666:wear-compose-m3-square:0.1.1")
```
Until then, use the local module or AAR described above. Maintainer instructions
for local staging and manual upload are in [PUBLISHING.md](PUBLISHING.md).

## Usage

```kotlin
import io.github.guoyujie666.wearsquare.AdaptiveScrollIndicator
import io.github.guoyujie666.wearsquare.AdaptiveHorizontalPageIndicator
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.foundation.pager.HorizontalPager

// Wear MaterialTheme { ... }
val pager = rememberPagerState { 12 }
Box(Modifier.fillMaxSize()) {
    HorizontalPager(state = pager) { page ->
        val list = rememberLazyListState()
        Box(Modifier.fillMaxSize()) {
            LazyColumn(state = list) {
                items(80) { row -> Text("Page $page · Row $row") }
            }
            AdaptiveScrollIndicator(list)
        }
    }
    AdaptiveHorizontalPageIndicator(pager)
}
```

For a vertical pager, use `AdaptiveVerticalPageIndicator(pager)`. The modifier sizes the **overlay**, not the stroke itself. Place the indicator after the scrollable content in a bounded parent. If your scaffold already draws an indicator, replace the relevant indicator slot rather than drawing two.

For reverse scrolling in a plain `Column`, pass `reverseDirection = true`. For immediate tracking, use `positionAnimationSpec = snap()`. Lazy-list thumb size estimates the visible item fraction rather than total pixel height. The indicator remains decorative; accessibility and scrolling actions belong to the underlying list or pager.

### Legacy rectangular appearance

`AdaptiveScrollIndicator` retains the alpha33 flat track: a 50dp centerline, round caps, a 2dp setback from the logical end edge and an overlapping active/inactive stroke. Page indicators show at most six slots, using shrinking outer dots, a moving window and a selected capsule that stretches with swipes to represent additional pages. An empty pager draws nothing; a single page draws one dot. Non-scrollable content has no flat scroll indicator. There is no independent auto-hide timer; let the enclosing scaffold control visibility if needed.

### Expressive rectangular appearance (0.1.1+)

The optional `ExpressiveScrollIndicator` translates the current M3 curved three-segment renderer into a straight track. Its active capsule and inactive track segments have independent rounded ends and a 3dp gap. Short segments shrink and fade as the thumb approaches either edge, and disappear at that edge. It accepts the same four real scroll-state types and parameters and respects reduced motion. Both public methods delegate to native M3 on round devices.

```kotlin
import io.github.guoyujie666.wearsquare.ExpressiveScrollIndicator

// In the same overlay slot as AdaptiveScrollIndicator:
ExpressiveScrollIndicator(list)
```

This is a non-official design extension; `AdaptiveScrollIndicator` remains unchanged.

## Build, download and try

JDK 21, Android SDK platform 37.1, Gradle Wrapper 9.5.1. The demo works on regular Android phones as well as watches. Swipe between twelve pages and scroll each list. Use the upper-left shape control to preview Auto, Square and Round. Use the upper-right style control to compare Expressive and Legacy at the current list position.

```sh
./gradlew :indicator:testDebugUnitTest :indicator:assembleRelease :sample:assembleDebug
adb install -r sample/build/outputs/apk/debug/sample-debug.apk
```

Outputs: `indicator/build/outputs/aar/indicator-release.aar` and `sample/build/outputs/apk/debug/sample-debug.apk`. You can also download those artifacts from a successful [GitHub Actions build](https://github.com/guoyujie666/wear-compose-m3-square/actions). This does not imply publication to Maven or GitHub Releases.

## Verification

The core library includes geometry tests and Compose/Robolectric rendering and gesture tests covering scroll state, RTL, pager boundaries, themes, round native delegation and the separate Expressive geometry. Physical rectangular-watch behavior still needs device verification; the library does not claim to adapt every M3 component to rectangular screens.

## License

Source and binaries are licensed under [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) and [upstream provenance](UPSTREAM.md) for AndroidX attribution and changes.
