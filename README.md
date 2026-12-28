# wear-compose-m3-square

给方形和矩形手表恢复 **Wear Compose Material 3 滚动指示器与分页指示器**。独立 Android 库，不依赖 LX Music，不调用 M2，也不模拟进度。在圆屏上使用当前 AndroidX 原生组件。本项目并非 Google 或 AndroidX 官方组件库。

**Why?** Wear M3 removed its non-round renderers after 1.0.0-alpha33. This library ports the flat branches forward, not the whole old UI toolkit. Four scroll state adapters and both Wear pager orientations use real layout and pager state. See [upstream provenance](UPSTREAM.md).

| 场景 / Component | 支持 |
|---|---|
| 垂直滚动 | `ScrollState`、`LazyListState`、`ScalingLazyListState`、`TransformingLazyColumnState` |
| 分页 | Wear Foundation `PagerState`；水平分页在底部，垂直分页在侧边 |
| 形状 | `ScreenShape.Auto` 读取系统圆屏标记；可强制 `Round` / `Rectangular`（预览或系统误报时有用） |
| 主题和方向 | 采用调用方 Wear M3 的颜色；支持自定义颜色、横向 RTL 镜像、纵向 RTL 换边与反向列表 |
| 适用范围 | 整页提示，不是可拖动滚动条；不接管表冠、触摸、朗读或页面导航 |

### 接入 / Use

未发布 Maven 坐标。**推荐直接复制 `indicator/` 模块**，在自己的 `settings.gradle.kts` 中 `include(":indicator")`，在 app 中 `implementation(project(":indicator"))`。该模块需要 AGP 的内置 Kotlin 与 Compose 编译插件；版本见根 build 文件。当作本地 AAR 时 Gradle 不会自动读取传递依赖，需显式添加 Wear Compose M3、Foundation **1.7.2** 与兼容的 Compose Foundation（本项目用 BOM **2026.12.00**）。库的最低 API 为 **26**。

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

For a vertical pager, use `AdaptiveVerticalPageIndicator(pager)`. The indicator modifier sizes the **overlay**, not the stroke. Supply a bounded parent; place it *after* your scrolling content. If using a scaffold that already draws an indicator, replace its indicator slot rather than drawing two. For reverse scrolling in a plain `Column`, pass `reverseDirection = true`. Use `positionAnimationSpec = snap()` for immediate tracking. Lazy list thumb size is an approximation of visible items, not their total pixel height. The indicator is decorative: accessibility and scrolling actions belong on the underlying list or pager.

**视觉行为。** 方屏滚动轨迹 50dp，端头圆角，轨迹边缘距容器 2dp；沿用旧版直轨叠画效果，而非挪用圆屏的刻痕。分页显示最多六个槽位；更多页以小圆点、滑动窗口和随手势伸缩的选中胶囊表达，不会为每一页创建一个节点。空分页不画，单页一个点。无可滚内容时方屏滚动条不画；没有独立自动隐退计时器，需要自动隐退时请通过上层 Scaffold 控制。这个库只提供两个组件，不承诺整个 M3 系列在方屏上的适配。

### Build & try

JDK 21, Android SDK platform 37.1, Gradle Wrapper 9.5.1。示例不要求设备是手表，可直接安装到普通 Android 手机。左右切换 12 个页面，上下滚动行；点 **Shape** 依次预览系统识别、矩形和圆形指示器。

```sh
./gradlew :indicator:testDebugUnitTest :indicator:assembleRelease :sample:assembleDebug
adb install -r sample/build/outputs/apk/debug/sample-debug.apk
```

源码与二进制采用 [Apache License 2.0](LICENSE)；改编来源见 [NOTICE](NOTICE)。


Repository: https://github.com/guoyujie666/wear-compose-m3-square
