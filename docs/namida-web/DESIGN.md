---
name: Namida Browser Music
description: An artwork-colored Namida music surface adapted to PhoneBridge's browser audio and phone APIs.
colors:
  primary: "var(--nm-primary)"
  on-primary: "var(--nm-on-primary)"
  secondary: "var(--nm-secondary)"
  secondary-container: "var(--nm-sec)"
  on-secondary-container: "var(--nm-on-sec)"
  background: "var(--nm-bg)"
  appbar: "var(--nm-appbar)"
  library-bar: "var(--nm-bar)"
  card: "var(--nm-card)"
  card-container: "var(--nm-cardc)"
  on-surface: "var(--nm-on-surface)"
  title-ink: "var(--nm-large)"
  metadata-ink: "var(--nm-medium)"
  small-ink: "var(--nm-small)"
  playing-row: "var(--nm-now)"
  playing-ink: "var(--nm-now-ink)"
  icon: "var(--nm-icon)"
  mini-track: "var(--nm-mini-track)"
  dialog: "var(--nm-dialog)"
  artwork-badge: "rgba(0,0,0,.72)"
  drawer-scrim: "rgba(0,0,0,.42)"
typography:
  headline:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "clamp(24px, 3vw, 38px)"
    fontWeight: 700
    lineHeight: 1.12
    letterSpacing: "-.03em"
  page-title:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "24px"
    fontWeight: 600
    letterSpacing: "-.025em"
  card-title:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "calc(13px * var(--music-font-scale, 1))"
    fontWeight: 600
    lineHeight: 1.35
  track-title:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "calc(13px * var(--music-font-scale, 1))"
    fontWeight: 500
    lineHeight: 1.3
  metadata:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "calc(11px * var(--music-font-scale, 1))"
    fontWeight: 400
    lineHeight: 1.4
  search:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "14px"
    fontWeight: 400
  button:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "13px"
    fontWeight: 500
  player-title:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "18px"
    fontWeight: 600
    lineHeight: 1.28
  label:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "10px"
    fontWeight: 400
    lineHeight: 1.4
  navigation-label:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "11px"
    fontWeight: 500
  lyrics:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "calc(15px * var(--music-lyrics-scale, 1))"
    fontWeight: 600
    lineHeight: 1.3
    letterSpacing: "-.025em"
  settings-page-title:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "calc(18px * var(--music-font-scale, 1))"
    fontWeight: 500
  settings-field:
    fontFamily: "Lexend Deca, sans-serif"
    fontSize: "14px"
rounded:
  drawer: "0px"
  badge: "4px"
  artwork-small: "6px"
  row: "8px"
  button: "8px"
  chip: "9px"
  artwork: "10px"
  card: "calc(16px * var(--music-radius, 1))"
  search: "12px"
  popup: "12px"
  compact-player: "12px"
  dialog: "24px"
  editor-dialog: "12px"
  settings-section: "calc(16px * var(--music-radius, 1))"
  queue: "32px 32px 0 0"
  circular: "50%"
spacing:
  tight: "4px"
  small: "8px"
  regular: "12px"
  medium: "16px"
  large: "24px"
  touch: "48px"
  drawer-row: "56px"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.button}"
    rounded: "{rounded.button}"
    padding: "0 18px"
    height: "{spacing.touch}"
  button-secondary:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    typography: "{typography.button}"
    rounded: "{rounded.button}"
    padding: "0 18px"
    height: "{spacing.touch}"
  button-transport:
    textColor: "{colors.on-surface}"
    size: "{spacing.touch}"
  search-input:
    backgroundColor: "{colors.card-container}"
    textColor: "{colors.title-ink}"
    typography: "{typography.search}"
    rounded: "{rounded.search}"
    height: "42px"
  navigation-selected:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    rounded: "{rounded.row}"
    height: "{spacing.touch}"
  preset-chip:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    rounded: "{rounded.chip}"
    padding: "7px 11px"
  album-card:
    backgroundColor: "{colors.card-container}"
    rounded: "{rounded.card}"
  playing-track:
    backgroundColor: "{colors.playing-row}"
    textColor: "{colors.playing-ink}"
    rounded: "{rounded.row}"
    padding: "8px"
    height: "max(64px, var(--music-track-height, 80px))"
  playing-queue-track:
    backgroundColor: "{colors.playing-row}"
    textColor: "{colors.playing-ink}"
    padding: "6px 8px"
    height: "88px"
  queue-action:
    textColor: "{colors.icon}"
    size: "{spacing.touch}"
  expanded-favourite:
    textColor: "{colors.icon}"
    size: "{spacing.touch}"
  compact-player:
    backgroundColor: "{colors.card}"
    textColor: "{colors.on-surface}"
    rounded: "{rounded.compact-player}"
    padding: "16px 10px 0 12px"
    height: "80px"
  compact-seek:
    textColor: "{colors.on-surface}"
    height: "16px"
  settings-page:
    backgroundColor: "{colors.card-container}"
    textColor: "{colors.title-ink}"
    typography: "{typography.settings-page-title}"
    rounded: "{rounded.settings-section}"
    padding: "20px 22px"
  native-setting-field:
    backgroundColor: "{colors.card}"
    textColor: "{colors.title-ink}"
    typography: "{typography.settings-field}"
    rounded: "{rounded.row}"
    padding: "10px 12px"
  playing-next-row:
    backgroundColor: "{colors.card}"
    textColor: "{colors.title-ink}"
    rounded: "{rounded.row}"
    padding: "10px"
---

# Design System: Namida Browser Music

## Overview

**Creative North Star: "Namida's Living Record Collection"**

Artwork supplies the atmosphere around a compact, readable library. Locally served Lexend Deca, the original Broken assets, full covers, circular portraits, left navigation, and immersive lyrics connect the browser to the actual phone implementation. Shared phone preferences can replace automatic artwork color with chosen static colors, scale library text and selected radii, and configure the library bar.

This child system governs the music regions and global compact/full players in `app/src/main/assets/bridge.html`. Visual authority is `integrations/namida/DESIGN.md`, upstream revision `fa6b4778450b1f38cb240146fc81ae02aaa9c15a`, and the current phone integration. The user's ultimate one-to-one feature/settings goal remains a goal: this is an HTML/JavaScript client using `HTMLAudioElement` and paired phone APIs. It shares native data and presentation metadata; it does not execute unchanged Flutter or reproduce every native behavior. Host Home, Phones, Map, Cameras, Files, Alerts, Settings, and Monitor retain their interfaces and access.

**Key Characteristics:**

- Live artwork material, shared static-color choices, and light/dark/pitch-black modes.
- Original local typography/icons, configurable library density, and restrained rectangular controls.
- Data-backed collections and seven settings sections from the native SettingEntry tree.
- Persistent desktop navigation, a left drawer, and mapped native library destinations on small screens.
- A standard 80px compact player with a slim progress rail and no compact waveform feedback.
- A full player with real loudness, immersive lyrics, and actual Playing next content.

Evidence checked: the active CSS cascade and inlined desktop-client/phone-settings code; native `settings.browser.dart`, `SettingsSearchController.browserPresentation`, and `PhoneBridgeMusicController`; shared page/font delivery; the stored native, expanded, playback, and shared-settings API summaries; and the expanded review captures. Existing detector output has 64 findings, mainly host/advisory or source-pinned exceptions; it is not a clean release verdict. The final bounded review accepted this increment after confirming corrected lyrics/settings and the native Create Backup handoff; that acceptance does not establish complete parity. Read `PRODUCT.md` for exact capability and validation boundaries.

## Colors

The active cover supplies hue and saturation by default. Shared native theme mode, static light/dark colors, and pitch-black preference can override that choice. Frontmatter `var(...)` values deliberately bind to the source's live root properties, rather than a review album's computed palette.

### Primary

- **Artwork or chosen primary** (`primary`, `on-primary`): play actions, focus, search carets, active links, and setting icons. The primary action foreground is whichever of black or white has the higher WCAG contrast.
- **Secondary material** (`secondary`, `secondary-container`, `on-secondary-container`): selection, secondary actions, and preset chips in the same color family.
- **Playing material** (`playing-row`, `playing-ink`): current library and queue tracks use one opaque container and fully opaque contrast-selected ink for every title, metadata field, duration, and action. The queue's old current-row gradient layer is disabled.

### Neutral

- **Ground, top bar, and library bar:** related but distinct artwork-tinted planes; pitch-black sets the dark page ground to black while retaining the component materials.
- **Card, card-container, and dialog:** separate blends for track/player material, library/settings containers, and overlays.
- **Surface, title, metadata, small, and icon ink:** stronger names and quieter supporting information. Selected-track ink stays fully opaque.
- **Compact rail remainder:** the visible unplayed rail, including while dragging or focused.
- **Year badge and drawer scrim:** fixed dark overlays supporting legibility and an obvious drawer plane.

The browser derives roles with HSL and alpha blending, not Flutter's `ColorScheme.fromSeed`. Its base lightness is (0.4), primary (0.36 light / 0.78 dark), and selected container (0.88 light / 0.26 dark). Light page/app-bar blends use base alpha (60/255) and (25/255) over white. Card/card-container blends use (36/255) and (28/255) over white or dark ground (`#232323`). Dark page/app-bar lightness is normally (0.065/0.1); pitch-black overrides the page. Static colors replace the palette input when automatic color is disabled. These derivations, not a fixture palette, are the reusable contract.

**The Artwork Owns the Color Rule.** Read the live `--nm-*` roles and shared native color preferences for every music surface; keep a review cover or startup tint out of permanent brand tokens.

**The Surface Chooses the Ink Rule.** Pair selected navigation with its selected foreground and playing library and queue tracks with the luminance-selected foreground. Never infer safe selected ink from the host's theme alone.

## Typography

**Display and Body Font:** local Lexend Deca, Latin and Latin Extended WOFF2 at weights (400, 500, 600, 700), `font-display: swap`, with a sans-serif fallback.

**Icon Assets:** `NamidaBroken` and `NamidaBrokenFilled` are local TTF files, verified byte-identical to the integration assets. Registered music names and supplied native page/entry codepoints use original Broken glyphs. Existing inline Broken-style SVG remains the fallback for unmapped controls; missing metadata icons use the existing configure fallback. Portable sidecar previews inline source SVG paths rather than loading an icon font.

**Character:** compact open letterforms establish a readable library hierarchy; the expanded player gives lyrics substantially more scale and room. Shared font preference is applied to the implemented library text roles, not assumed to alter every native/browser label identically.

### Hierarchy

- **Detail headline:** the frontmatter clamp supports wrapping album names; below desktop it becomes (26px), then (25px) at or below (600px). Artist names use a related (32px) title, becoming (25px) on small screens.
- **Page name:** (24px), weight (600), becoming (22px) below desktop. Drawer title is (28px), weight (600).
- **Library title and metadata:** the recorded roles multiply by `--music-font-scale`. The source clamps native `fontScaleFactor` to (0.8–1.6), normalizing against its default (0.85). Track and album names retain their respective weights; metadata remains quieter. Do not retain the superseded small-screen title overrides as fixed sizes after these later scale rules.
- **Compact player:** title/subtitle remain (13px/11px), becoming (12px/10px) below desktop. Full-player base portrait title/artist are (18px/13.5px), weight (600), scaling with measured geometry.
- **Library navigation:** small-screen destination labels use (11px), weight (500). Their number and names come from mapped native navigation rather than a permanently fixed four-tab list.
- **Settings:** page-card names use the scaled settings-page role, with (13px) subtitles at line height (1.5). Editable labels use (14px), weight (500), and supporting text (12px); fields use the settings-field role. Small settings layouts use (17px) page names and (13px) row labels.
- **Original lyric scale:** phone overlay uses 15px and the wide view uses 15–26px, multiplied by the shared lyric scale. Weight is 600 and tracking is normal. Native normal/large bases remain 15sp/26sp.
- **Playing next:** title sizes clamp from (13px) to (18px); artist metadata from (11px) to (14px). Readiness status remains a separate small column, not part of the song name.
- **Small labels:** tabular numerals support duration, year, counts, and statistics. Some phone album count/year text still reaches (9px); that inherited compression is not a minimum for new patterns.

**The Compact Hierarchy Rule.** Keep names stronger than metadata, preserve tabular time values, and let detail titles and setting descriptions wrap without covering controls.

## Layout

Desktop begins at (1000px), with a full-height host sidebar (248px) and the music content filling the remaining space. The scrollable Namida region retains the existing navigation element and exposes the expanded local views, search, and music settings. Search icon/input stay in one horizontal row. Top music bar is (72px); base library padding is (16px 20px).

Below desktop, the host sidebar is hidden for Music. A (64px) top bar, left drawer of width `min(320px, 86vw)`, and (64px) library bar preserve access. The drawer contains the expanded music views and host destinations; it remains scrollable on short screens. Native library-tab order, labels, supplied icons, and supported view mappings populate the small-screen bar, and native `enableBottomNavBar` can hide it. Do not hard-code a count or clone independent navigation state.

Base album layout auto-fills columns with minimum width (164px), gap (18px vertical / 12px horizontal). `--music-album-columns` supplies either the shared native album count, capped at (11), or the automatic grid. The small-screen CSS fallback is two equal columns; the applied shared grid variable takes precedence. Artist grids keep their separate circular-portrait layout. Track columns auto-fill using `min(100%, 420px)`. Shared track height feeds `max(64px, var(--music-track-height, 80px))`; do not flatten a user's chosen row height into the old fixed baseline.

At or below (600px), album detail art is a centered `min(72vw, 300px)` cover above its text/actions. Artist detail keeps a smaller portrait beside the name. The compact player hides Previous at this width while retaining play/pause and Next.

The current web compact panel mirrors original Namida at 82px, with 58px artwork, a 44px circular artwork-colored play control and a 24px seek hit region below the transport. The 2px visible progress rail sits at the foot. Custom compact waveform and scrub-time output remain hidden. setPlayerSpace measures the player and applicable navigation clearance.

The full player interpolates from measured compact artwork, names, and transport. The latest size correction changes the collapsed endpoint only; full-player endpoints are retained. At widths of at least (1000px) and heights of at least (560px), a wide layout uses artwork on the left and the remaining right column for lyrics or Playing next. Lyrics occupy the available right-column width rather than a narrow fixed maximum. Below that threshold, lyrics occupy the artwork region. The full waveform, times, title, and controls retain their own space.

Queue width is capped at (760px). Its (88px) rows have (4px) separation, padding (6px 8px), artwork (60px), and three trailing (48px) columns; jump-to-current uses the matching (92px) stride. On small screens, art becomes (54px), gaps (4px), title (12px), and secondary text (11px). Playing next has its own scrollable list: rows are at least (76px), with columns for artwork (56px), flexible text, readiness (64px), and duration (48px). It reflects actual upcoming queue items.

Settings use a centered maximum width (1000px), stacked native page cards, grouped sections, search, and a Modified settings filter that renders real entries across pages. Editable rows use separate icon, flexible label, value, save, and reset areas. At (650px) and below, values reflow beneath labels rather than compressing the label against the edge. Compound entries preserve native nesting. Library toolbars wrap; small screens give search a full row.

**The Seek Has Its Own Band Rule.** Keep the slim compact progress area separate from artwork and transport; reserve the measured full-player space for real loudness and lyrics.

## Elevation & Depth

Tonal layering leads. Album cards rest flat; artwork, hover lift, compact transport, drawer, player washes, and blurred modal backdrops establish planes selectively. Shared static-color and pitch-black choices alter material while retaining readable foreground pairs. Tint, gradients, blur, and shadows remain part of Namida's native vocabulary.

### Shadow Vocabulary

- **Album hover:** `0 7px 18px -9px var(--nm-shadow)`, paired with an upward shift (3px).
- **Detail art:** `0 12px 28px -15px var(--nm-shadow)`.
- **Compact panel:** `0 8px 26px -12px var(--nm-shadow)`.
- **Drawer:** `0 0 30px var(--nm-shadow)`.
- **Full-player art:** `0 30px 70px -30px color-mix(in srgb, var(--pl-tint) 85%, #000)`.
- **Player configuration dialog:** `0 6px 24px rgba(0,0,0,.18)`, with background blur (5px).
- **Library/settings editor dialog:** `0 12px 40px -14px var(--nm-shadow)`, with a dark backdrop and blur (5px).

The library ease is `cubic-bezier(.05,.7,.1,1)`. Drawer movement takes (360ms), search clipping (400ms), menus (100ms), album hover (200ms), full-player state settlement (300ms), and song changes (600ms). Collapse and queue easing terminate without the earlier overshoot. Shared native `reduceAnimations`, retained browser preference, and system reduced-motion state feed the player's still state. The still path settles geometry immediately and completes without incrementing the animation busy counter; CSS transitions/animation and decorative movement are suppressed while functional seeking and updates remain available.

## Shapes

Use the frontmatter's established rectangular radii. Album cards now read `calc(16px * var(--music-radius, 1))`; native `borderRadiusMultiplier` is clamped to (0–2). Shared settings page/section containers use the same scaled base. This preference does not imply that every browser shape is scaled: controls, thumbnails, dialogs, and the queue retain their own source radii.

Square artwork fills the album container and is clipped at its outer corners. Track/compact thumbnails use the small artwork radius; detail covers use the artwork radius. Artist portraits and the expanded play disc stay circular. Drawer edges remain square, selected rows softly rectangular. Existing full-player sound dialogs retain their larger radius; library/settings editors use the editor-dialog radius. Year badges and small status details remain compact rectangles.

## Components

### Buttons

Library Play uses primary/on-primary; Shuffle and ordinary secondary actions use the selected pair. Album-card play is a (48px) square action over the cover with radius (10px). Metadata and accessible labels follow real play/pause state. Compact play uses the original circular artwork-colored fill; main actions, queue actions, queue-header controls, and expanded favourite use reviewed (48px) targets, while top-bar actions use (56px). Focus is a primary outline (2px), offset (3px). Existing smaller popup/sound utility targets are not a universal pattern for new controls.

Native-only actions explicitly say **Open on the phone** and call the authenticated native settings target by page/title. Create Backup is tagged as a native action, not disguised as an editor for backup-content settings. A successful launch toast names the phone target; errors remain visible. Do not replace these actions with inert capability labels or imply that a browser can run an OS/native flow itself.

### Chips

The old library chip strip remains hidden. Equalizer presets retain their compact chip pattern, radius (9px), padding (7px 11px), and type (12.5px, weight 500). Phone equalizer and This browser equalizer are distinct targets; their shared visual material must not blur which audio engine changes.

### Cards / Containers

Album cards contain complete art, a year overlay when enabled, and real title/artist/count information. Shared settings control the album year, row number, and favourite-icon visibility. Active albums use the selected pair; playing library and queue tracks use opaque playing material/ink. Artist cards show real portraits, falling back to existing initials when unavailable. Missing album art likewise uses explicit initials/material, not invented artwork.

Collections, playlists, saved queues, statistics, local videos, and browser Home reuse the same material and compact hierarchy. Their data comes from the phone or the current browser queue. Home shelves are a browser assembly of available history/library/queue data: labels such as Recent albums/artists do not establish the native recency/mix algorithm. Do not turn the current approximation into a claim of full native Home parity.

### Inputs / Fields

Search remains available in the toolbar and left navigation. Filtering/sort/select actions wrap with the viewport. Typed native setting fields include switches, bounded numbers, text, choices, native-labeled multi-choice lists, list editors, maps, color inputs, and Default/On/Off nullable booleans. The phone schema and codec govern identity, bounds, allowed values, dependencies, visibility, availability, and reset. Editable field height is at least (48px); checkbox switches use their distinct shape. Save status uses a live status element; number/text fields commit with Save or Enter and protect dirty input from polling.

Native settings pages retain their original section order, titles, available icon codepoints, option labels, and nesting. Search and Modified settings reveal actual entries. Entries requiring device-only flows use Open on the phone. Browser-specific audio output controls stay under This browser; shared theme, playback speed, animation, and search choices are not duplicated there as competing preference sources. Phone/browser equalizers and sleep timers identify their separate targets.

### Navigation

The left library region exposes the expanded local views, while the bottom library bar follows supported mappings from native configured navigation. Opening the drawer creates a modal dialog, focuses Close, traps Tab, closes on Escape/scrim click, and returns focus. The persistent host destinations remain reachable. Native-only or unsupported tab behaviors must not be invented to fill a mapping gap. The shared seven settings pages are Theme, Indexer, Playback, Customizations, Extras, Backup & Restore, Advanced; YouTube is absent.

### Compact progress and full waveform

The compact progress rail is below transport, with a 24px transparent range target and the 2px line centered within it. The range supports keyboard/pointer input and position/duration labels. Compact waveform and time-preview output are hidden. The play control uses the original Namida circular gradient and shadow.

The full player retains loudness from `/api/music/loudness/{id}` as unsigned bytes at (50ms) intervals. Requests retry and maintain the existing bounded envelope cache. The expanded canvas applies its existing spread/normalization drawing to real measured data. Missing data uses the fallback state, not synthesized song-shaped bars. Compact artwork opens the full player with pointer or Enter/Space; measured elements carry into expansion.

### Immersive lyrics and Playing next

Opening the full player selects lyrics by default. Show queue explicitly switches to the queue, and Back to the player returns to lyrics. Pending and missing lyrics stay in the lyrics view with a truthful status. Full-player lyrics use original-scale semibold lines (15px phone; 15–26px wide), current-line artwork glow, word bump, and faded/blurred context. Lyrics occupy the artwork region on small screens and a separate right column on wide and short-landscape screens. Shared scaling, reduced-motion preferences, and paused-line reflow remain.

The explicit queue view lists real queued songs, artwork, separate title/artist, readiness state, and duration. Clicking a row changes to that actual queue item. The player header counts the current song within its album; only the queue view counts the current position within the playback queue. Keep the list scrollable and do not show fabricated sample queue data in production.

### Shared state and delivery

A typed native snapshot supplies collections, track metadata, settings pages, current phone state, and navigation. Five-second polling refreshes it while visible and relevant, skips open dialogs, and protects focused/dirty setting edits. The inspected export of 248 values is a platform/version-dependent implementation snapshot, not a fixed count or a promise that every native runtime effect is implemented on the web. Current OS integrations, complete maintenance/import/backup, party/sync, advanced mixes, and unsupported Home shelves remain native.

The `/` and `/classic` handlers serve the same `bridge.html` bytes/ETag and optional gzip response. Development scripts/styles are inlined into that canonical asset; local allowlisted WOFF2/TTF delivery preserves fonts without an external frontend dependency. Browser local video uses MediaStore catalogue data, real thumbnails, and byte-range streams in a native-controls video dialog; phone handoff remains available. YouTube UI, startup, playback, and advanced yt-dlp repair are disabled; dormant vendor code is not an active feature.

## Do's and Don'ts

### Artist and player reference update — 2026-10-22

The user's supplied desktop music screenshots now govern web artist composition. Use a centred circular portrait, a 34–52px semibold artist name, a white central Play disc with smaller translucent options and Shuffle controls, and a low-saturation photographic blur under neutral charcoal. Top songs use unboxed compact rows with real library listen ranking; the latest release is explicitly local. Release artwork sits above regular-weight titles and years, with six-pixel image corners and no solid caption card. Play remains reachable on focus and touch. Split Singles & EPs only when the actual release name identifies the type; do not classify a partially available one-track album as a single.

The user's subsequent correction extends this material across the entire web shell and music library, including Home, search, collections and settings. A shared neutral charcoal palette and low-saturation photographic backdrop replace the route-specific light/pink surfaces. Native phone screens retain their existing design. Keep the host tools reachable in the shared shell.

All release sections use square, unboxed artwork in a vertical grid. A section initially shows up to six releases; Show all expands every release downward in place, and Show fewer restores the preview. This applies to artist Albums, Singles & EPs, Appears on, Home albums and search albums. Home song sections use the same in-place expansion. Expansion survives a library redraw. Restrict list-view sizing to the top-level album library: it must never leak into artist or album detail artwork.

Artists default to track count descending, with alphabetical tie-breaking; explicit user sorts and reverse remain available. The web sidebar/drawer and mapped mobile tabs omit Smart playlists, Videos, Folders, Moods, Tags, Rating, Languages, History and Queue, as marked in the user's screenshot. This removes navigation entries without deleting native collections or disabling the player's explicit queue action. Keep Genres, Most played, Statistics and settings.

Use a consistent responsive page gutter, aligned section heading/action pairs, and a sidebar whose navigation scrolls independently of its logo. Portrait keeps two artwork columns; short landscape uses a compact horizontal artist hero. Artwork remains square in both orientations and after switching list/grid views.

The full player has equal 96px top side regions, with Lyrics display and Continue grouped on the trailing side. Lyrics display exposes the browser-specific visible-line count and the actual native fullscreen effect list. Native fullscreen font scaling, glow, word bump, depth blur, focal scale, feather and shimmer preferences govern their implemented browser effects. Lines lacking reliable word times remain line-timed; never manufacture syllable timing for a line the converter declined.

Reserve 30–38px below playback actions for a noninteractive 34px audio wave. It reads the existing Web Audio analyser after the equalizer, creates no second media source, and paints at most 30fps. Keep the seek waveform static apart from progress/hover/seek. Pause and reduced motion settle to a neutral baseline; queue views hide the separate wave.

### Do:

- **Do** expose Continue on another device in the expanded player, using the Broken device icon, the active surface palette, 48px actions, actual paired destinations, and explicit waiting/error states. Keep playback on the source until the selected receiver starts.

- **Do** consume live artwork/static-color roles and the implemented shared native preferences.
- **Do** preserve local Lexend Deca, original Broken assets, and native setting labels/options/dependencies.
- **Do** pair selected materials with their matching foregrounds and opaque playing-row ink.
- **Do** keep the original compact rail below transport and reserve measured full-player space for waveform and lyrics.
- **Do** identify the phone or browser target for audio controls and native-only actions.
- **Do** preserve data-backed collections, browser audio, local video, handoff, and access to the other host tools.

### Don't:

- **Don't** freeze fixture colors, counts, selected tabs, or generated Home shelves into a permanent native-parity claim.
- **Don't** restore the superseded 130px browser compact waveform or scrub-time feedback.
- **Don't** invent loudness, upcoming tracks, covers, or native behavior for an unsupported browser control.
- **Don't** duplicate shared native preferences as competing browser settings or relabel a native action as an editable value.
- **Don't** advertise YouTube, private services, unchanged Flutter runtime, or complete feature/settings parity.
- **Don't** promote inherited small metadata or utility targets into new reusable minimums.
