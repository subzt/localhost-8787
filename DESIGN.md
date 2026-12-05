---
name: "Localhost 8787 — Native Music"
description: "The Android Compose Music surface: compact Namida direction, artwork-derived color, and continuous playback motion."
colors:
  artwork-unavailable: "#7F8A95"
  clean-light-ground: "#FFFFFF"
  clean-dark-ground: "#000000"
  clean-light-surface: "#F2F2F7"
  clean-dark-surface: "#1A1A1C"
typography:
  artist-heading:
    fontFamily: "Lexend Deca"
    fontSize: "24sp"
    fontWeight: 700
    letterSpacing: "-0.4sp"
  album-heading:
    fontFamily: "Lexend Deca"
    fontSize: "20sp"
    fontWeight: 700
    lineHeight: "25sp"
    letterSpacing: "-0.3sp"
  player-title:
    fontFamily: "Lexend Deca"
    fontSize: "21.6sp"
    fontWeight: 600
  player-title-compact:
    fontFamily: "Lexend Deca"
    fontSize: "18sp"
    fontWeight: 600
  track-title:
    fontFamily: "Lexend Deca"
    fontSize: "16sp"
    fontWeight: 500
  album-tile-title:
    fontFamily: "Lexend Deca"
    fontSize: "14sp"
    fontWeight: 600
  album-track-title:
    fontFamily: "Lexend Deca"
    fontSize: "14sp"
    fontWeight: 500
  mini-title:
    fontFamily: "Lexend Deca"
    fontSize: "14sp"
    fontWeight: 600
  medium:
    fontFamily: "Lexend Deca"
    fontSize: "13.5sp"
    fontWeight: 500
  small:
    fontFamily: "Lexend Deca"
    fontSize: "11.7sp"
    fontWeight: 400
  metadata:
    fontFamily: "Lexend Deca"
    fontSize: "12sp"
    fontWeight: 400
  seek-label:
    fontFamily: "Lexend Deca"
    fontSize: "11sp"
    fontWeight: 500
    fontFeature: "tnum"
rounded:
  thumb: "3dp"
  cover: "4dp"
  row: "4dp"
  control: "6dp"
  drawer-trailing: "8dp"
  panel: "10dp"
spacing:
  tight: "4dp"
  compact: "6dp"
  control-gap: "8dp"
  dense-grid-gap: "10dp"
  grid-gap: "12dp"
  credit-gap: "14dp"
  page-gutter: "16dp"
  header-block: "18dp"
  major-inset: "24dp"
components:
  album-tile:
    typography: "{typography.album-tile-title}"
    rounded: "{rounded.row}"
  album-play:
    typography: "{typography.album-tile-title}"
    rounded: "{rounded.control}"
    height: "48dp minimum"
    padding: "8dp 0dp"
  album-shuffle:
    typography: "{typography.album-track-title}"
    rounded: "{rounded.control}"
    height: "48dp minimum"
    padding: "12dp 0dp"
  search:
    rounded: "{rounded.control}"
    height: "46dp"
    padding: "0dp 14dp"
  drawer-item:
    rounded: "{rounded.row}"
    height: "56dp minimum"
    padding: "10dp 12dp"
  icon-action:
    rounded: "{rounded.control}"
    size: "48dp"
  track-row:
    typography: "{typography.track-title}"
    height: "68dp minimum"
  album-track-row:
    typography: "{typography.album-track-title}"
    height: "60dp minimum"
  mini-shelf:
    height: "68dp"
    padding: "12dp"
  mini-seek-target:
    typography: "{typography.seek-label}"
    height: "48dp"
---

# Design System: Localhost 8787 — Native Music

## Overview

**Creative North Star: "Namida's compact, artwork-led interface"**

Music uses the user's selected Namida direction: compact browsing, covers that determine the surrounding color, Lexend Deca, restrained corners, and playback motion that keeps the selected artwork in view. This is an independent Compose implementation inside the existing player. Preserve the existing library, playback, queue, search, likes, storage, remote controls, and artist-photo recovery behavior.

This document governs only the Android Music library, album and artist pages, left drawer, mini shelf, and full player. Other native app surfaces and the existing browser interface retain their own design systems. Native sizes use Android `dp` for geometry and `sp` for text; they are not CSS pixel tokens. Ground truth is the current Compose implementation and Android emulator captures, not an approved visual comp or a browser imitation.

**Key Characteristics:**

- Artwork-derived tonal grounds with contrast-corrected active controls.
- Joined cover-and-metadata album tiles, compact detail headers, and dense song rows.
- Left drawer navigation with unboxed vector icons.
- Integrated mini shelf with a top progress rule that opens into a real waveform during seeking.
- Continuity from library cover to album header to player, with native Play/Pause state.

Implementation sources: `NamidaStyle.kt`, `MusicFont.kt`, `MusicScreen.kt`, `MusicNavigation.kt`, `NowPlaying.kt`, `MiniPlayerTimeline.kt`, and the shared Music controls in `NowPlayingParts.kt`. The direction contract is `.impeccable/surfaces/n-java-dev-periy-bridge-ui-musicscreen-kt-3f8e7cca.md`.

Emulator evidence lives in `.impeccable/review/native-music/`: `library-light.png`, `album-light.png`, `drawer-light.png`, `artist-light.png`, `player-light.png`, `player-dark.png`, `album-large.png`, `player-landscape-large.png`, `mini-seeking.png`, `mini-after.png`, `mini-upward.png`, and `seek-accessibility.json`. The finish review reported readable portrait and landscape layouts at 130% font scale. The final expanded mini seek target passed emulator checks for horizontal seeking, usable Play/Pause controls, and upward player opening; the native tree exposes an `android.widget.SeekBar` labeled `Playback position` with 48dp target height. Actual TalkBack adjustment, physical-phone feel, and user visual approval remain unverified.

## Colors

The palette belongs to the artwork currently supplying context; the fixed frontmatter colors are fallback and clean-surface primitives, not a fixed global Music theme.

### Primary

- **Artwork accent:** derive hue `h` and saturation from the decoded cover tint. In `musicArtworkPalette`, clamp source saturation to `s = min(sourceSaturation, 0.72)`, and define `tone(c, l) = HSL(h, s × c, l)`. Start the accent at `tone(1, 0.36)` in light mode or `tone(1, 0.77)` in dark mode. For up to twelve iterations, if its contrast against the canvas is below 4.5:1, mix 12% toward black in light mode or white in dark mode. This corrected accent supplies Play/Pause, current-state marks, and active navigation.
- **Unavailable artwork tint:** use `artwork-unavailable` while a decoded cover tint is unavailable. This is the input to the same formula, not an accent painted directly onto all controls. `rememberArtworkColors` animates the tint over 400ms. The player's separate cover-motion tint uses the album's generated fallback until artwork is available and animates over 600ms.

### Secondary

- **Tonal control ground:** `tone(0.65, 0.86 light / 0.235 dark)` supplies `secondaryContainer` and `indicator`; it carries primary transport backgrounds, selected navigation, and active album tiles.
- **Joined tile paper:** blend `cardColor` toward each tile's cover tint by 6.5% in light mode or 12% in dark mode. The active album uses the tonal control ground instead.

### Neutral

- **Artwork canvas:** `tone(0.28, 0.93 light / 0.095 dark)` supplies `bg`, `appBar`, and `bar`.
- **Artwork ink:** `tone(0.18, 0.12 light / 0.94 dark)` supplies `onSurface`, `icon`, `large`, and `medium`.
- **Artwork quiet ink:** `tone(0.2, 0.39 light / 0.73 dark)` supplies `small` metadata.
- **Artwork raised ground:** `tone(0.3, 0.98 light / 0.15 dark)` supplies `cardColor` and `dialog`.
- **Clean grounds and surfaces:** the frontmatter's clean primitives belong to `cleanColors`, used when the player is outside a Music artwork surface. Automatic accent there is the foreground ink; an explicit app accent remains supported.
- **Progress rule:** use current `onSurface` at 70% alpha for played content and 16% for remaining content. Song-list hairlines use `onSurface` at 12% alpha. Drawer scrim is black at 40% alpha.

**The Artwork Context Rule.** Resolve colors through `rememberArtworkColors` and `musicArtworkPalette`; do not freeze the color of an example album into global Music tokens. Library context follows the opened album, otherwise the artist's first album, otherwise the current track.

**The Shared Ground Rule.** The collapsed shelf uses its surrounding Music canvas. The full player blends its artwork canvas 28% toward the tonal control ground, with a decoded-loudness modulation of up to 8% toward that ground. Preserve the continuous surface rather than adding a highlighted mini-player container.

## Typography

**Display Font:** Lexend Deca, bundled regular, medium, semibold, and bold resources.
**Body Font:** Lexend Deca within Music; other native surfaces keep their existing typography.

**Character:** Open, rounded letterforms with compact text blocks. Weight establishes hierarchy; artwork supplies the visual scale. There is no separate decorative display face.

### Hierarchy

- **Artist heading:** the `artist-heading` role, up to three lines beside the portrait. Drawer title also uses a bold 24sp heading without the artist's tracking override.
- **Album heading:** the `album-heading` role, up to four lines beside the cover. Section headings share the size and bold weight; the app-bar page title uses bold 20sp.
- **Player title:** `player-title`, reduced to `player-title-compact` when usable height is below 580dp. The artist line uses 13.5sp regular. These are the effective sizes of the source's `24.nsp`, `20.nsp`, and `15.nsp` values.
- **Track title:** `track-title` in library and artist lists, becoming semibold for the current track. Album tracks use `album-track-title`, allow two lines, and use 11sp artist credits. Library credits use 14sp.
- **Album tile:** `album-tile-title` at two columns, with exactly two title lines, a 12sp artist credit, and 11sp year/song count. At three columns the title is 12sp; at four it is 11sp; artist credit becomes 11sp.
- **Shared styles:** `Nm.large` is bold 15.3sp, `Nm.medium` is medium 13.5sp, and `Nm.small` is regular 11.7sp. `nsp` means source size × 0.9; direct `sp` overrides do not receive that multiplier.
- **Mini shelf:** `mini-title` over a 12sp regular artist line; each stays on one line with ellipsis. Timings and numeric counts use tabular figures where specified; the seeking label uses `seek-label`.

**The Native Scale Rule.** Preserve `sp` and Android font scaling, and distinguish direct `sp` values from the 0.9 `nsp` helper. Do not add a second scale factor or adopt this Music typeface across the rest of the app.

## Layout

The compact app bar is 56dp below the status inset, with 48dp actions, a page label, and search. Navigation opens from the left; Albums, Artists, Songs, and Liked remain available without a top navigation strip.

Album browsing starts at two columns with 16dp side gutters and 12dp horizontal and vertical gaps. Existing pinch behavior changes the density between two, three, and four columns; denser grids use 10dp gaps. Tiles join a square cover directly to its metadata block, using 10dp horizontal/9dp vertical metadata padding at two columns and 7dp horizontal padding at denser settings.

Album detail uses a leading cover beside the title and credits, then metadata, transport, track count/order, and tracks. The actual cover width is `39% of available header width`, clamped to `104–152dp`; the direction contract's 132dp cover is an approximate compact-phone result, not a fixed token. Header gutters are 16dp, vertical padding is 18dp, and the cover-to-copy gap is 16dp. The artist header uses a 96dp circular portrait beside the name, then transport. Artist browsing uses three columns with 12dp gutters, 10dp horizontal gaps, and 16dp vertical gaps.

Song rows grow from their minimum height instead of clipping scaled text. Album rows start at 60dp, general song rows at 68dp; general rows carry a 46dp thumbnail. Content reserves the system bottom inset, mini shelf room when a track is present, and 16dp of additional space.

The mini shelf is 68dp high, inset 12dp from the screen sides, with 44dp artwork and 48dp transport targets. Its visible top rule remains slim. The seek hit area is 48dp high, beginning 40dp above the shelf so most of it sits above transport controls.

The full player recomputes geometry from available bounds. Landscape is `width > height × 1.15`: artwork occupies the left region and controls use the right 56% of the width. Compact mode is usable height below 580dp; top and waveform rows become 48dp, the main transport becomes 56dp instead of 68dp, and the title is reduced. Artwork fits the remaining space instead of assuming a fixed phone aspect ratio. Metadata may be hidden in compact mode to keep transport available.

## Elevation & Depth

Tonal layering and real artwork create most depth. The mini shelf has zero elevation and no highlighted panel. Album header artwork and the floating shuffle action use 4dp elevation. Full-player artwork grows from zero to 8dp elevation while expanding, with black ambient shadow at 12% alpha and spot shadow at 20%. The drawer and dialogs use their native modal layers; the drawer's scrim covers the shared mini player. On supported Android versions, the existing sound dialog blurs the player by up to 8.7dp as it fades in.

**The Restrained Depth Rule.** Keep browsing tiles and the collapsed shelf flat. Use the implemented artwork elevation and modal layering for depth; do not convert every library item into a floating card.

## Shapes

Use the frontmatter's restrained geometry: small corners on covers and thumbnails, slightly broader corners on controls, and a modest panel radius. The drawer rounds only its trailing corners. Artist portraits remain circular, as do previous/next press areas and heart hit areas. Preserve vector icons with line treatment for supporting actions and solid transport silhouettes. The full player's control ground is a restrained rounded rectangle; the collapsed transport remains unboxed.

## Components

### Buttons

Direct transport is clear and tactile. Album and artist Play/Pause actions use the tonal control ground, corrected accent, a 24dp icon, an 8dp icon-to-label gap, and a 14sp semibold label. Shuffle is the quieter sibling on `cardColor`, with a 17dp icon and medium label. Both expand from a 48dp minimum and press to 96% scale. Play changes to Pause while that album or artist is actively playing and toggles the existing player.

App-bar, close, overflow, and utility actions use 48dp hit areas with unboxed vector icons. The full player's Play/Pause icon is 46dp, becoming 30dp in the mini shelf; its tonal control ground fades out on collapse. Full transport and heart controls keep their existing native accessibility descriptions.

### Chips

Sound quick choices retain their compact existing treatment: `MusicShape.Row`, tonal ground at 50% alpha when on and 20% when off, 7.56dp horizontal/3.78dp vertical padding, and an animated mark. These small sound-dialog controls are a local pattern, not the default target size for new primary actions. Do not propagate their density to library navigation or transport.

### Cards / Containers

Album tiles are joined sleeves: square artwork and its tonal metadata form one clipped, pressable unit. No extra gap separates the image and metadata, and no shadow lifts the tile. The current album uses the selected tonal ground with a playing-bars indicator. Artist portraits retain their existing photo/fallback behavior rather than becoming rectangular album tiles.

### Inputs / Fields

Search is the existing shallow, single-line field on the raised artwork ground. It uses `search` geometry, 15sp text, quiet placeholder ink, and a foreground cursor, requesting focus when opened. Search replaces the app-bar content through its existing transition. Preserve native text entry and keyboard focus behavior; no separate decorative border is established by the implementation.

### Navigation

The left modal drawer uses 84% available width capped at 304dp. Its body scrolls while the exit action remains at the foot. Rows show icon, label, and tabular count. Active rows use the tonal control ground, accent icon/text, semibold label, and selected semantics; inactive rows use a 60%-alpha canvas ground. The dialog layer keeps drawer and scrim above the shared mini shelf.

### Track rows

Dense rows use title, quieter artist, duration, and existing liked/current states. Album rows show track numbers or playing bars instead of repeating cover thumbnails. Current titles become semibold. General rows retain a subtle separator under the text area, a long press to open the album, and a left swipe to queue next. These gestures and existing menus remain functional parts of the component.

### Mini shelf and timeline

The shelf belongs to its page. A thin 1.5dp rule at the top shows playback progress. Only during seeking does it reveal the decoded loudness envelope, with 2.5dp bar pitch, up to 32dp bar height, and a tabular position/duration label. The transition is 180ms with `FastOutSlowInEasing`. If analysis is unavailable, retain the honest rule; never substitute a decorative waveform. The 48dp seek target exposes adjustable progress semantics in seconds. Horizontal scrub seeks, while upward dragging continues to open the player; preserve the gesture arbitration in `miniScrub`.

### Player continuity and motion

The selected cover travels into the album header; album and artist pushes take 400ms with `LinearToEaseOut`, and existing predictive-back motion reverses that relationship. Initial visible list items rise 25dp and fade, normally over 400ms with 50ms staggering; grid entrances use the existing shorter 400/3ms duration. Player expansion and collapse settle over 300ms using the source's bespoke curves; song changes travel sideways over 600ms. Press feedback uses the component's existing scale, and heart state changes keep their spring. Preserve these relationships instead of assigning a generic transition to every element.

The sidecar contains illustrative HTML/CSS translations for panel inspection. They use a calculated fallback-artwork light palette and sample labels. CSS pixels in those browser snippets are preview equivalents only; Compose formulas, native units, real media, and native interaction code remain authoritative.

## Do's and Don'ts

### Do:

- **Do** resolve Music colors from artwork and keep active-control contrast correction.
- **Do** join each album cover to its metadata and keep album and artist headers compact.
- **Do** preserve the left drawer, native Play/Pause state, existing player features, and artwork continuity.
- **Do** keep the mini shelf on the surrounding canvas and reveal decoded loudness only while seeking.
- **Do** retain native font scaling, expanding row heights, 48dp primary action targets, and adjustable mini progress semantics.
- **Do** validate native changes with Android captures and label any sample content used for previews.

### Don'ts:

- **Don't** turn one album's palette or the unavailable-artwork tint into a fixed global accent.
- **Don't** add an oversized centered album header, top navigation strip, or highlighted mini-player container to this Music surface.
- **Don't** replace real loudness analysis with an invented waveform or steal upward player-opening gestures for seeking.
- **Don't** propagate Music's typography and palette to other native surfaces or the browser interface.
- **Don't** treat browser snippet previews, emulator captures, or a finish review as user visual approval or physical-phone validation.

Not canonized or repaired: `PRODUCT.md` describes the older browser platform; several source comments also describe earlier clean/centered Music treatments. Current Compose behavior wins. These files and other app surfaces are outside this documentation pass. Emulator gesture evidence does not establish actual TalkBack adjustment, physical-phone feel, or user visual approval.
