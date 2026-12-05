# Localhost 8787

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

Personal users working daily between an Android phone and a computer. Confirmed by the user: optimize for daily personal use.

## Product Purpose

Keep clipboard, files, music, messages, notifications, and device controls within reach in one browser workspace.

## Positioning

The Android phone serves the browser interface directly. Local connections, tunnels, and the phone's website provide access without an account.

## Operating Context

Desktop browsers and smaller touch screens, with light and dark modes. Frequent short tasks: paste text, move files, browse storage, play music, and check devices.

## Capabilities and Constraints

Preserve all existing features and workflows, as requested. The interface is vanilla HTML, CSS, and JavaScript served from Android assets. Preserve element IDs, API contracts, authentication, file transfer, clipboard synchronization, music playback, device map, cameras, chats and calls, notification controls, settings, remote screens, and monitor behavior. No new network dependencies or fabricated device data in the shipping interface.

## Brand Commitments

Preserve the Localhost 8787 name and existing 87 logo. The user authorized a new visual direction for the full browser interface.

## Evidence on Hand

README.md describes workflows; app/src/main/assets/bridge.html is the primary implementation; map.html is the embedded device map. docs/images contains existing screenshots. Current code is authoritative where older screenshots differ.

## Product Principles

- Make frequent personal tasks immediately accessible.
- Show real device and connection state.
- Preserve task continuity across tabs and screen sizes.
- Keep the browser interface self-contained on the phone.
