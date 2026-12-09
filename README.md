<p align="center">
  <img alt="Tempo" title="Tempo" src="mockup/svg/horizontal_logo.svg" width="250">
</p>

<p align="center">
  <b>Your own music library, on every Android device you own</b>
</p>

<p align="center">
    <a href="https://github.com/LucioDev404/tempo_ui/releases"><img src="https://i.ibb.co/q0mdc4Z/get-it-on-github.png" width="200"></a>
</p>

Tempo is an open-source music client for Subsonic-compatible servers, built natively for Android. It browses a library over the Subsonic API, streams from the server, plays what you downloaded, and keeps the queue on the device.

This repository is [LucioDev404/tempo_ui](https://github.com/LucioDev404/tempo_ui), a fork. The protocol layer, the playback engine and the feature set come from [CappielloAntonio/tempo](https://github.com/CappielloAntonio/tempo). The interface is rebuilt on Material 3 Expressive, with a fixed palette, a type scale of its own, and a wavy scrubber. This document describes that build from the design tokens up, so a change to a colour or a corner radius has a reference to check against.

## Screens

Dark theme, the signature look of this fork. Home, library, player, search, and an album page:

<p align="center">
    <img src="mockup/dark/01_home.png" width=190>
    <img src="mockup/dark/02_library.png" width=190>
    <img src="mockup/dark/03_player.png" width=190>
    <img src="mockup/dark/04_search.png" width=190>
    <img src="mockup/dark/05_album.png" width=190>
</p>

The same five screens in the light theme:

<p align="center">
    <img src="mockup/light/01_home.png" width=190>
    <img src="mockup/light/02_library.png" width=190>
    <img src="mockup/light/03_player.png" width=190>
    <img src="mockup/light/04_search.png" width=190>
    <img src="mockup/light/05_album.png" width=190>
</p>

## Theme

The app has one theme family and two bodies. `Theme.Tempo.Light` lives in `values/themes_base.xml`, `Theme.Tempo.Dark` in `values-night/themes_base.xml`. `AppTheme` in `values/styles.xml` and `values-night/styles.xml` inherits from them, and the `-v35` variants add `windowOptOutEdgeToEdgeEnforcement`. The system dark mode setting is the only thing that picks a body.

Both bodies are built on `Theme.Material3Expressive` from Material Components 1.14.0, the first stable release that ships it. The house styles in `values/styles.xml` reparent to the Expressive component where the library ships one. Cards, chips, text fields and modal sheets stay on their Material 3 parents, because 1.14.0 has no Expressive version of them. The theme points the component attributes at the house styles, so a screen that asks for a button or a chip gets the house style without naming it. Dynamic colour is off on purpose. The green is the product, and a wallpaper should not be able to replace it.

Dark palette values are declared twice. `values-night/colors.xml` holds the real dark set, and `values/colors.xml` repeats it as a default. A colour declared only under `values-night` throws when something queries it in a configuration where that qualifier does not apply, so every token needs a value in the base folder.

### Palette

| Token | Dark | Light |
| --- | --- | --- |
| `colorPrimary` | `#1ED760` | `#0E7C36` |
| `colorOnPrimary` | `#00210C` | `#FFFFFF` |
| `colorPrimaryContainer` | `#0E3B20` | `#C6F6D5` |
| `colorSecondary` | `#B3B3B3` | `#3F6B51` |
| `colorSurface` | `#121212` | `#FFFFFF` |
| `colorOnSurface` | `#FFFFFF` | `#121212` |
| `colorOnSurfaceVariant` | `#B3B3B3` | `#5C5C5C` |
| `colorSurfaceContainerLow` | `#181818` | `#FAFAFA` |
| `colorSurfaceContainer` | `#1C1C1C` | `#F5F5F5` |
| `colorSurfaceContainerHigh` | `#232323` | `#EFEFEF` |
| `colorSurfaceContainerHighest` | `#2A2A2A` | `#E9E9E9` |
| `colorOutline` | `#4D4D4D` | `#C4C4C4` |
| `colorError` | `#FFB4AB` | `#B3261E` |

Dark is near black with the surface steps going up to `#2A2A2A`, and one saturated green for anything actionable. Light keeps white surfaces and moves the primary to `#0E7C36`, because `#1ED760` does not hold contrast on white.

`elevationOverlayEnabled` is false in both bodies. Material's elevation tint mixes the primary into a raised surface, which turns grey cards green. The surfaces are flat, and the steps in the table are what separates them.

### Type

Inter, loaded per weight from `res/font`. The scale is defined in `values/typography.xml`.

| Style | Size | Weight | Colour |
| --- | --- | --- | --- |
| `DisplayLarge` | 40sp | 800 | `colorOnSurface` |
| `HeadlineLarge` | 26sp | 800 | `colorOnSurface` |
| `HeadlineMedium` | 22sp | 700 | `colorOnSurface` |
| `TitleLarge` | 20sp | 700 | `colorOnSurface` |
| `TitleMedium` | 13sp | 500 | `colorOnSurfaceVariant` |
| `TitleSmall` | 12sp | 400 | `colorOnSurfaceVariant` |
| `LabelMedium` | 15sp | 500 | `colorOnSurface` |
| `BodyMedium` | 14sp | 400 | `colorOnSurface` |
| `BodySmall` | 12sp | 400 | `colorOnSurfaceVariant` |
| `EyebrowLabel` | 11sp | 700, uppercase, 0.08 tracking | `colorOnSurfaceVariant` |
| `TextLink` | 13sp | 700 | `colorPrimary` |

The gap inside the scale is the point: heavy 40sp titles against 11sp grey labels. Each style names its weight twice, once as `@font/inter_<weight>` and once as `android:textFontWeight`. The attribute arrived in API 28 and `minSdk` here is 24, so on 24 through 27 the font file is the only thing that carries the weight. Both are required. A style that keeps only the attribute renders regular text on old devices, and a style that keeps only the file loses the variable weight on new ones.

### Components

The house styles are the only way a screen should ask for a component.

| Style | Parent | Used for |
| --- | --- | --- |
| `Widget.Tempo.Button` and its `Tonal`, `Outlined`, `Text` variants | `Widget.Material3Expressive.Button.*` | Dialog and page actions |
| `Widget.Tempo.Button.Play` | `Widget.Material3Expressive.Button.IconButton.Filled` | The circular play control |
| `Widget.Tempo.Button.TonalIcon` | `Widget.Material3Expressive.Button.IconButton.Tonal` | Transport controls |
| `Widget.Tempo.Card`, `Widget.Tempo.Card.Outlined` | `Widget.Material3.CardView.Filled`, `.Outlined` | Album, artist, playlist and genre cards |
| `Widget.Tempo.Chip` | `Widget.Material3.Chip.Filter` | Filters above a list |
| `Widget.Tempo.BottomNavigationView` | `Widget.Material3Expressive.BottomNavigationView` | The tab bar, on the stock Expressive container, active indicator and labels |
| `Widget.Tempo.SearchBar` | `Widget.Material3Expressive.SearchBar` | Search field |
| `Widget.Tempo.TextInputLayout` | `Widget.Material3.TextInputLayout.OutlinedBox` | Settings inputs |
| `Widget.Tempo.Toolbar` | `Widget.Material3Expressive.Toolbar` | Top bars |
| `Widget.Tempo.BottomSheet` | `Widget.Material3.BottomSheet.Modal` | Option sheets |
| `ThemeOverlay.Tempo.MaterialAlertDialog` | `ThemeOverlay.Material3Expressive.MaterialAlertDialog` | Dialogs, including the shape and the title type |
| `ThemeOverlay.Tempo.BottomSheetDialog` | `ThemeOverlay.Material3.BottomSheetDialog` | Sheets |

`values/dimens.xml` holds the corner scale the styles draw from: `corner_xs` 4dp, `corner_sm` 8dp, `corner_md` 12dp, `corner_lg` 16dp, `corner_lg_plus` 20dp, `corner_xl` 28dp, `corner_xl_plus` 32dp, `corner_xxl` 48dp. Cards sit on the Expressive large corner. Anything a finger has to hit is at least 48dp, including the option rows inside sheets.

### The scrubber

The player progress bar is a custom view, `MaterialTimeBar`, which extends media3's `DefaultTimeBar`. It keeps that class's contract, meaning the drag handling, the accessibility actions and the listeners the player already binds with a hard cast, and hands the drawing to `WavyProgressRenderer`. The renderer paints track, buffered and played segments as one continuous wave, sharing one phase so the segments stay in step with the same speed.

The same view is the mini player's bar, so a drag reads the same on both surfaces and there is one gesture to keep right.

The wave only animates while the bar is on screen. It does not follow the system animation scale: the wave is the indicator, not decoration, so a device with animations switched off would otherwise show a still bar. The loop is driven by `postOnAnimation`, which keeps it at vsync and stops it as soon as the bar leaves the screen. One wavelength takes 0.28s, which at the 16dp wavelength is a crest moving at about 170px/s on a 3x screen: a current the eye can follow, slow enough that the line stays behind the played position instead of competing with it. The curve is rebuilt at about twelve segments per wavelength, which keeps the chord error well under a pixel, below what the stroke can show, and keeps the frame cheap on the main thread.

While a finger is down the wave parks and resumes from the same phase on release. During a drag the handle is what the eye should follow, and a line travelling underneath it reads as the handle wandering off the touch.

The bar maps touches and drawing to the same rect. `DefaultTimeBar` insets the bar it uses for touch by half a scrubber diameter, room for the circle it would draw itself, so the layout zeroes the scrubber metrics and `MaterialTimeBar` draws its own handle from the padding box. The handle therefore stays under the finger. While a drag is in progress the playhead follows the touch, then holds the released position until the player reports a position near it, so a seek does not flash back to the old time before the player applies it. The bar's palette is read from the theme once rather than on every frame, because a theme lookup per drawn frame is time the finger waits for.

The mini player's bar is fed by hand, since the mini player is not a media3 control view: `PlayerBottomSheetFragment` passes it the position and duration it polls, turns a release into a `seekTo`, and re-reads the position once the seek has landed so a paused player does not show the time from before the drag. The bar guards `C.TIME_UNSET` before the first item is prepared, which used to pin it at zero.

### Motion

Card press states, the wavy progress indicator and the standard Expressive transitions. Status and navigation bars take the surface colour of the active theme, with `windowLightStatusBar` set per body so the icons flip with it.

## Screens and navigation

The bottom bar has Home, Library and Downloads. Search sits in the top bar, settings behind the overflow.

| Destination | What it shows |
| --- | --- |
| Home | Music, podcast and radio tabs, with a discovery carousel and section rows for the user's own playlists and favourites |
| Library | Artists, albums, playlists, genres, folders and an index view over the same data |
| Downloads | Tracks and albums held on the device, per server |
| Search | Artists, albums, songs and folders, filtered as you type |
| Album, artist, playlist, genre, podcast channel, song list | A collapsing header with artwork, a play and shuffle row, and the track list |
| Player | Cover, queue, lyrics and the transport, as a bottom sheet that expands |
| Settings | Server, transcoding, scrobbling, playback, theme and storage |

Offline mode, downloads and the queue are tracked per server, so two libraries do not overwrite each other.

## Features

- Subsonic integration. Point the app at a server and browse artists, albums, genres, playlists, decades and folders.
- Streaming and offline playback. Stream from the server, or download for offline use. Offline mode is under active development and is limited when more than one server is configured.
- Playlists. Create, edit and pin them to the home screen.
- Gapless playback.
- Podcasts and internet radio, when the server exposes them.
- Optional Last.fm scrobbling.
- Server-side transcoding profiles per network type.
- Chromecast, in the `tempo` and `play` flavors.
- Android Auto, in the `tempo` and `play` flavors.

## Flavors

The Gradle project builds three applications from the same sources:

| Flavor | Application id | Chromecast and Android Auto |
| --- | --- | --- |
| `tempo` | `com.cappielloantonio.tempo` | Yes |
| `notquitemy` | `com.cappielloantonio.notquitemy.tempo` | No |
| `play` | `com.cappielloantonio.play.tempo` | Yes |

## Build

Requirements:

- JDK 17
- Android SDK platform 35 and build-tools 35.0.0
- The FFmpeg decoder AAR committed at `libs/lib-decoder-ffmpeg-release.aar`

Point Gradle at your SDK in `local.properties`:

```properties
sdk.dir=/path/to/Android/sdk
```

Build a debug APK for one flavor:

```bash
./gradlew assembleTempoDebug
# app/build/outputs/apk/tempo/debug/app-tempo-debug.apk
```

Run what CI runs:

```bash
./gradlew test
./gradlew lintTempoDebug lintNotquitemyDebug lintPlayDebug
./gradlew assembleTempoDebug assembleNotquitemyDebug assemblePlayDebug
```

Debug builds report themselves as `3.9.1-ci` with `versionCode` 27, so a CI artifact never replaces a release install. A release takes its version from the tag that triggered the workflow: `app/build.gradle` reads `RELEASE_VERSION_NAME` and `RELEASE_VERSION_CODE`. A local release build without those variables stays on `3.9.0` with `versionCode` 26.

## CI and signing

`.github/workflows/ci.yml` runs on every push and pull request: unit tests, lint for the three flavors, the three debug APKs, then one artifact per APK. A failing lint step also uploads the HTML and text reports, because the build log only names the first issue.

`.github/workflows/github_release.yml` runs on a `x.y.z` tag. The tag is the release version: `app/build.gradle` reads `RELEASE_VERSION_NAME` and `RELEASE_VERSION_CODE`, and the workflow computes the code as `major * 10000 + minor * 100 + patch` (3.9.0 becomes 30900, so minor and patch have to stay below 100). The workflow builds the signed tempo APK, checks the signature with `apksigner`, renames the artifact to `Tempo-<version>.apk`, writes its SHA-256, and creates the GitHub release. Generated release notes are grouped by the categories in `.github/release.yml`, and the workflow prepends the checksum and the install line to them.

Lint fails the build on error, and `app/lint-baseline.xml` freezes the issues that predate the restyle. New code has to be clean. When a baseline entry goes away, lint reports it as `LintBaselineFixed`, which is why a stale baseline eventually forces an update. To rewrite it after a deliberate change:

```bash
./gradlew updateLintBaseline
```

Signing uses a keystore that exists only in repository secrets:

| Secret | Used for |
| --- | --- |
| `KEYSTORE_BASE64` | Base64 of the `.jks` keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS_GITHUB` | Key alias inside the keystore |
| `KEY_PASSWORD_GITHUB` | Key password |

When those variables are present, `app/build.gradle` decodes the keystore into `app/build/ci/` and signs debug and release builds with it. Nothing is committed, and a local build without the variables stays unsigned.

Every action in both workflows is pinned to a Node 24 release, and the Android SDK step installs the exact platform and build tools the Gradle build pins. GitHub's runners force Node 24 on actions still built for it, and an action that bundles an older runtime fails during its own setup rather than in the build, which is the failure mode that used to hide the real one.

## Project layout

| Path | Contents |
| --- | --- |
| `app/src/main/res/values*/` | Theme bodies, palette, type scale, dimensions and house styles |
| `app/src/main/res/layout/` | Screens and list items |
| `app/src/main/java/.../ui/custom/` | `MaterialTimeBar`, `WavyProgressRenderer` |
| `app/src/main/java/.../ui/fragment/` | Screens, by area |
| `app/src/main/java/.../ui/dialog/`, `.../bottomsheetdialog/` | Dialogs and option sheets |
| `.github/workflows/` | CI and release |
| `mockup/` | Screenshots used in this document |

Screenshots are grouped by theme: `mockup/dark` and `mockup/light` hold the same five screens, and `mockup/svg` holds the logo. The phone captures are 1100×2442, with the status bar band cleared.

## Credits

Tempo is written and maintained by [Antonio Cappiello](https://github.com/CappielloAntonio). The Material 3 Expressive interface in this repository is a restyle of that work.

If the app is useful to you, star the [original project](https://github.com/CappielloAntonio/tempo) and support its author on the [sponsorship page](https://www.buymeacoffee.com/a.cappiello).

## License

Tempo is released under the [GNU General Public License v3.0](LICENSE). You can use, study, change and redistribute it under the same terms.
