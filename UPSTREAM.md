# Upstream provenance

The fork point is Google's published [1.0.0-alpha33 source JAR](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-material3/1.0.0-alpha33/compose-material3-1.0.0-alpha33-sources.jar)
(SHA-256 `c0f972065cdd5b9f29f8873a6f33cf4ceec4f64090c0fc082857ffa3ef32217e`).

The [1.0.0-alpha34 release notes, March 12, 2025](https://developer.android.com/jetpack/androidx/releases/wear-compose#1.0.0-alpha34)
record the removal of non-round indicators. [Gerrit change 3523160](https://android-review.googlesource.com/c/platform/frameworks/support/+/3523160)
is I9a852eb2312d4cd892f28836211db0aa79b3e9e4, merged as
`2d808bc251df115a469cd172d207e5384334ae89` into parent
`ceab25aab2df2279ee2734193a84aefd2f06ee6e`.

| Original source | SHA-256 in alpha33 sources | SHA-256 in parent of removal |
|---|---|---|
| [PageIndicator.kt](https://android.googlesource.com/platform/frameworks/support/+/ceab25aab2df2279ee2734193a84aefd2f06ee6e/wear/compose/compose-material3/src/main/java/androidx/wear/compose/material3/PageIndicator.kt) | fee8bb973d22bf7a95443d9520a7aac861f61d632edeee0a5c820c33483f6e80 | same |
| [ScrollIndicator.kt](https://android.googlesource.com/platform/frameworks/support/+/ceab25aab2df2279ee2734193a84aefd2f06ee6e/wear/compose/compose-material3/src/main/java/androidx/wear/compose/material3/ScrollIndicator.kt) | 3ccc403e58c884d3da0b1645d6d1e53013fdbbab8a4099b67ec4fbc20dfd8828 | 6b98b1a4dc09e36ad4edc569fe35575789df9a75c67419c089c7a39e41fb89d9 |

Flat scroll geometry and lazy visible-item fractions, plus the fractional six-dot
state window and stretch/shrink phases, are forward-ported. We did **not** fork
the old curved renderers, AndroidX internals, M2, or the M3 theme. Dark/light
roles and the round implementation come from the consumer's installed M3.
Original license is retained in the source tree and in the AAR.

## Expressive flat extension (0.1.1)

The opt-in Expressive renderer adapts the three-segment geometry in Google Maven
[Wear Compose M3 1.7.2 sources](https://dl.google.com/dl/android/maven2/androidx/wear/compose/compose-material3/1.7.2/compose-material3-1.7.2-sources.jar),
`ScrollIndicator.kt` functions `drawCurvedIndicatorSegment` and
`drawCurvedIndicator`. Source JAR SHA-256: `9f14e236592d47bff4b5df8b337aa583212532c1e705f00d6dd892d67dbd4bf3`.
The angular partition, round caps, stroke+gap inset, and
fading small circles are translated into linear coordinates with bounds protection.
The state adapters, theme defaults, and native round delegation are reused.
This is not a restored official flat variant from 1.7.2.

## Adaptive edge action (0.1.2)

`AdaptiveEdgeButton.kt` adapts the size/intrinsic layout, separate container and
content easing (4–30dp and 30–38dp), content alignment, typography configuration,
and interaction pattern in `EdgeButton.kt` from the same Wear Compose M3 1.7.2
source JAR (SHA-256 above; Copyright 2024 The Android Open Source Project).
The ellipse and circle-intersection geometry are replaced with bounded, shallow
side insets, asymmetric rounded corners and stable content layout while the
native ScreenScaffold drives the available height. The original upstream round
EdgeButton remains the round implementation. This is an independent adaptation,
not an upstream square EdgeButton.
