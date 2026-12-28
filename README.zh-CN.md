# wear-compose-m3-square

[English](README.md) | 简体中文

为方形和矩形手表恢复 **Wear Compose Material 3 滚动指示器与分页指示器**。这是独立 Android 库，不依赖 Material 2，以真实的列表和分页状态驱动绘制；圆屏由当前 AndroidX 原生组件负责。本项目并非 Google 或 AndroidX 官方组件库。

Wear Compose M3 在 1.0.0-alpha33 之后移除了非圆屏绘制。本项目只把原有直轨部分移植至现行版本，并未移植整套旧界面库。详见[上游源码出处](UPSTREAM.md)。

## 功能

| 组件 | 支持 |
|---|---|
| 垂直滚动 | `ScrollState`、`LazyListState`、`ScalingLazyListState`、`TransformingLazyColumnState` |
| 分页 | Wear Foundation 的 `PagerState`；水平分页指示器在底部，垂直分页指示器在侧边 |
| 屏幕形状 | `ScreenShape.Auto` 读取系统的圆屏标记；预览或系统误报时可强制指定 `Round` 或 `Rectangular` |
| 主题和方向 | 采用调用方 Wear M3 的主题色；支持自定义颜色、横向 RTL 镜像、纵向 RTL 换边与反向列表 |
| 适用范围 | 整页装饰提示而非可拖动滚动条；不接管表冠、触摸、无障碍操作或页面导航 |

## 接入

本库尚未发布到 Maven。**推荐直接复制 `indicator/` 模块**，在自己的 `settings.gradle.kts` 中加入 `include(":indicator")`，并在应用依赖中加入 `implementation(project(":indicator"))`。该模块使用 AGP 内置 Kotlin 与 Compose 编译插件；请参考根构建文件的版本配置。

如果使用本地 AAR，需显式声明传递依赖：

```kotlin
dependencies {
    implementation(files("libs/wear-compose-m3-square-0.1.1.aar"))
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.wear.compose:compose-foundation:1.7.2")
    implementation("androidx.wear.compose:compose-material3:1.7.2")
}
```

最低 Android API 为 **26**。参考构建采用 Wear Compose **1.7.2** 与 Compose BOM **2026.12.00**，其他版本尚未验证兼容性。


拟发布的 Maven Central 坐标为 `io.github.guoyujie666:wear-compose-m3-square:0.1.1`。
待 Central 正式发布并验证可解析后，可使用以下依赖：
```kotlin
implementation("io.github.guoyujie666:wear-compose-m3-square:0.1.1")
```
发布前请继续使用上面的本地模块或 AAR。维护者本地暂存和手动上传的说明见 [PUBLISHING.md](PUBLISHING.md)。

## 用法

```kotlin
import io.github.guoyujie666.wearsquare.AdaptiveScrollIndicator
import io.github.guoyujie666.wearsquare.AdaptiveHorizontalPageIndicator
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.foundation.pager.HorizontalPager

// 在 Wear MaterialTheme 内使用
val pager = rememberPagerState { 12 }
Box(Modifier.fillMaxSize()) {
    HorizontalPager(state = pager) { page ->
        val list = rememberLazyListState()
        Box(Modifier.fillMaxSize()) {
            LazyColumn(state = list) {
                items(80) { row -> Text("第 $page 页 · 第 $row 行") }
            }
            AdaptiveScrollIndicator(list)
        }
    }
    AdaptiveHorizontalPageIndicator(pager)
}
```

纵向分页时使用 `AdaptiveVerticalPageIndicator(pager)`。`modifier` 控制**整个覆盖层**的尺寸，而不是描边。请提供尺寸有界的父容器，将指示器放在可滚动内容之后。如果现有脚手架已提供指示器，应替换对应的指示器插槽，不要重复绘制。

普通 `Column` 反向滚动时设置 `reverseDirection = true`。如需立即跟随进度，可使用 `positionAnimationSpec = snap()`。惰性列表滑块长度估计的是可见条目比例，而非像素总高度。指示器仅用于装饰，无障碍与滚动操作仍由底层列表或分页组件负责。

### 原版直轨样式

`AdaptiveScrollIndicator` 保留 alpha33 的方屏直轨：50dp 的中心线、圆角端头、距逻辑末端边缘 2dp，已选部分叠画在连续轨道之上。分页显示最多六个槽位；更多页由缩小的边缘圆点、滑动窗口及随手势伸缩的选中胶囊表达。空分页不绘制，单页显示一个点，无可滚内容时不画方屏滚动条。没有独立自动隐退计时器；需要自动隐退时由外层脚手架管理可见性。

### 表现力直轨样式（0.1.1 起）

可选方法 `ExpressiveScrollIndicator` 将当前 M3 圆轨的三段式绘制转成直轨：选中胶囊与两段未选轨迹有独立圆角端头，中间保留 3dp 间隙。滑块接近顶部或底部时，短轨迹段缩小并淡出，到达边界时自然消失。新方法接受相同的四种真实滚动状态和参数，并遵循减少动态效果设置。圆屏上两个方法均委托原生 M3 绘制。

```kotlin
import io.github.guoyujie666.wearsquare.ExpressiveScrollIndicator

// 使用与 AdaptiveScrollIndicator 相同的覆盖层插槽：
ExpressiveScrollIndicator(list)
```

这是本库的非官方设计扩展；原版 `AdaptiveScrollIndicator` 不变。

## 构建、下载与体验

需要 JDK 21、Android SDK 平台 37.1 和 Gradle Wrapper 9.5.1。示例既可装在手表，也可安装到普通 Android 手机。左右切换十二个页面，上下滚动列表；点顶部左侧的形状按钮可在 Auto、Square、Round 间切换，点右侧样式按钮可在当前滚动位置比较 Expressive 与 Legacy。

```sh
./gradlew :indicator:testDebugUnitTest :indicator:assembleRelease :sample:assembleDebug
adb install -r sample/build/outputs/apk/debug/sample-debug.apk
```

构建产物分别位于 `indicator/build/outputs/aar/indicator-release.aar` 与 `sample/build/outputs/apk/debug/sample-debug.apk`，也可从成功的 [GitHub Actions 构建](https://github.com/guoyujie666/wear-compose-m3-square/actions) 下载。这并不代表已发布 Maven 包或 GitHub Release。

## 验证范围

库包含几何测试和 Compose/Robolectric 的绘制与手势测试，覆盖滚动状态、RTL 布局、分页边界、主题切换、圆屏原生委托及新增表现力几何。实体方屏手表仍需实机验证，项目不承诺整个 M3 组件库的方屏适配。

## 许可证

源码及二进制采用 [Apache License 2.0](LICENSE)。AndroidX 的版权归属与改编说明见 [NOTICE](NOTICE) 和[上游源码出处](UPSTREAM.md)。
