# 05 — Terminal Rendering Architecture

Covers `:engine:terminal` (parser and screen model, pure Kotlin) and `:engine:terminal-view` (renderer and input, Android).

## 1. Pipeline

```mermaid
flowchart LR
  PTY[PTY bytes] --> DEC[UTF-8 decoder\nstreaming, replaces invalid with U+FFFD]
  DEC --> P[VT parser\nDEC state machine]
  P --> D[Dispatcher\nCSI / OSC / DCS / ESC handlers]
  D --> SCR[Screen model\nmain + alternate]
  SCR --> SB[Scrollback\npacked ring buffer]
  SCR -->|dirty rows| PUB[Snapshot publisher]
  PUB -->|atomic swap| RC[Render cache\nUI side]
  RC --> R[Row renderer\nRenderNode per row]
  R --> HW[HWUI on Vulkan\nAdreno]
```

Threads: decoder, parser, dispatcher and screen model all run on the session's single emulator thread, so the screen needs no locks. The UI thread only reads published, immutable snapshots.

## 2. Emulator core (`:engine:terminal`)

* **Parser**: the DEC ANSI state machine (Paul Williams' model) as a table-driven parser. It handles ground, escape, CSI, OSC, DCS and SOS/PM/APC states, with parameter and intermediate collection bounded so malicious input cannot grow memory.
* **Compatibility target**: `xterm-256color` terminfo as advertised, validated against vttest and esctest vectors stored in `:testing` and run on the JVM in CI.
* **Supported features in v1**:
  * 16, 256 and 24-bit colour; SGR bold, faint, italic, underline styles (single, double, curly) and underline colour, blink, inverse, strikethrough, overline
  * Alternate screen (1049), origin and scroll regions, left/right margins (DECSLRM), insert/delete, tab stops
  * Mouse: X10, normal, button, any-event tracking; SGR (1006) encoding
  * Bracketed paste (2004), focus events (1004), **synchronized output (2026)** so full-screen apps redraw without tearing at 120 Hz
  * OSC 0/2 title, OSC 4/10/11/12 colours, OSC 7 cwd, OSC 8 hyperlinks, OSC 52 clipboard (policy-gated, 07 §6), OSC 133 prompt marks for "jump to previous prompt"
  * Kitty keyboard protocol (progressive enhancement flags) for modern editors
* **Deferred**: Sixel and Kitty graphics (ADR-012), bidi text.
* **Unicode**: width tables and grapheme-break rules generated at build time from the Unicode Character Database, so they follow the latest Unicode version without hand edits. Emoji presentation and ZWJ sequences occupy one cluster of width 2.

## 3. Screen and scrollback model

| Structure | Representation | Why |
|-----------|----------------|-----|
| Visible cell | One 64-bit value: 21-bit code point + width/wide-continuation flags + 32-bit style ID | Fixed size, cache-friendly, no per-cell objects |
| Grapheme clusters | Side table keyed by (row, col) for cells holding more than one code point | Rare; keeps the common case 8 bytes |
| Styles | Interned table per session (fg, bg, underline colour, attrs, hyperlink ID) | Most screens use a handful of styles |
| Visible rows | `LongArray` per row, recycled; ring index for O(1) scroll | No allocation while scrolling output |
| Scrollback | Rows evicted from the top are encoded (code points as UTF-8, styles run-length) into a **direct `ByteBuffer` ring**, off the Java heap | 20 000 lines × 120 cols costs roughly 5–8 MB, kept outside the 256 MB heap limit |
| Reflow | Soft-wrapped lines carry a continuation flag; on resize, logical lines are re-wrapped lazily from the bottom up | DeX window resizing must not stall |

Limits (from 01 §5): per-session scrollback default 20 000 lines; a global cap evicts the oldest lines of background sessions first.

**Search** in scrollback runs on the emulator thread over the packed encoding and returns match positions, never copying the whole buffer to the UI.

## 4. Snapshot publishing

1. Each mutation marks the row dirty (bitset).
2. At most once per vsync (driven by a frame callback the UI registers), the emulator thread copies dirty rows into a fresh snapshot object (only those rows; clean rows are shared by reference with the previous snapshot) and publishes it with an atomic reference swap.
3. While synchronized output (mode 2026) is active, publishing is suspended until the app ends the update or 150 ms passes.
4. If the UI is not visible (activity stopped, screen off), publishing stops entirely; the model keeps updating. This makes background sessions cost only parsing.

## 5. Renderer (`:engine:terminal-view`)

**Host**: a custom Android `View` (`TerminalView`) embedded in Compose with `AndroidView`. A View is used because a terminal needs direct control of `InputConnection` and of per-row `RenderNode`s, which Compose's text input APIs do not expose. Everything around it (tabs, toolbars, extra-keys row, drawers) is Compose.

**Drawing**:
* Each visible row owns a `RenderNode`. Only rows that changed in the new snapshot are re-recorded; the frame then draws all row nodes. A screen where only the cursor row changes costs one row recording.
* Within a row, consecutive cells with the same style form a *run*, drawn with one text draw call. HWUI's own glyph atlas (on Vulkan on this device) handles glyph caching; a custom GL/Vulkan renderer is not needed for v1 (ADR-013 records when to revisit).
* Backgrounds are drawn as merged rectangles per run before text. Wide cells, box-drawing and block elements are drawn geometrically (not from the font) so lines join seamlessly at any size.
* Cursor (block, bar, underline) is drawn in a separate overlay node, so blinking re-records nothing.
* Scrolling the viewport translates row nodes; smooth scroll and fling run at the display's peak rate.

**Display and battery tuning for this device**:
* Frame-rate voting: request the panel's high rate only during fling, selection drag and output bursts; otherwise request a low rate so the LTPO panel can drop. Uses the View frame-rate APIs available at runtime on Android 15+.
* No continuous animation anywhere; cursor blink stops after 15 s of no input.
* **AMOLED theme**: true black (`#000000`) background by default; default foreground slightly below full white to reduce smear and power; optional dim-grey background for users who see black smear while scrolling.
* Density: the panel runs at 450 dpi in FHD+ mode and 600 dpi in QHD+; font sizes are in sp and cell metrics are recomputed on `densityDpi` change (DeX external displays report different densities).

**Fonts**: bundled monospace font (licence-compatible, chosen in Phase 7) with bold and italic faces; user fonts loadable from `$HOME/.vertex/font.ttf`; ligatures off by default. Fallback for missing glyphs through the system font chain.

## 6. Input

| Source | Handling |
|--------|----------|
| Soft keyboard | Custom `InputConnection` with `TYPE_NULL`-style behaviour to stop autocorrect; composing text shown inline. An extra-keys row (Compose, configurable) provides Esc, Tab, Ctrl, Alt, arrows, PgUp/PgDn |
| Hardware keyboard | Full key map from `KeyEvent` to xterm sequences, including modifier-encoded keys (`CSI 1;5A`), function keys F1–F12, and Kitty protocol when the app requests it. App shortcuts (new tab, switch tab, copy/paste, font zoom) use Ctrl+Shift so they never collide with terminal keys |
| Meta / Win key in DeX | DeX normally captures Meta shortcuts; Vertex requests meta-key capture through Samsung's DeX API where available (verified in Phase 8), otherwise Meta is not forwarded |
| Mouse (DeX, Bluetooth) | When an app has enabled mouse reporting, clicks, drags and wheel are encoded (SGR). Otherwise: drag selects, double/triple click selects word/line, right-click opens a context menu, wheel scrolls scrollback (or sends arrows on the alternate screen) |
| Touch | Tap focuses and shows the keyboard; long-press selects; two-finger pinch changes font size; fling scrolls scrollback |
| Rotation / DeX resize | The activity handles configuration changes itself (orientation, screen size, smallest width, layout, keyboard, density), so the session view and IME state survive. This also avoids Android 17's change that no longer restores IME visibility after an unhandled config change |

## 7. Samsung DeX and large screens

* Activity is resizable and multi-instance; each window can attach to any session. Window title shows the session title (OSC 0/2).
* Layouts: phone portrait (tabs in a bottom bar), landscape and DeX (tabs on top, optional split panes: two sessions side by side in one window).
* Minimum window size sized for 80×24 at the default font.
* Pointer icon becomes an I-beam over the terminal and a hand over hyperlinks.

## 8. Accessibility

Each visible row is exposed as a virtual accessibility node with its text. New output is announced in throttled, line-level batches only while TalkBack is active. Colour palettes meet WCAG contrast for the default foreground/background pair; a high-contrast palette is included.

## 9. Performance budget and verification

| Metric | Budget on the S24 Ultra |
|--------|------------------------|
| Keystroke to glyph on screen | ≤ 1 frame after the shell echoes (8.3 ms at 120 Hz) |
| Throughput | Parse ≥ 100 MB/s of plain text on an A720 core, so `cat` of a large log is bounded by the screen, not the parser |
| Full-screen redraw (DeX 4K, ~300×80 cells) | ≤ 4 ms record + draw |
| Idle CPU with a visible, static terminal | 0 frames, no wakeups |

Verified with Macrobenchmark and frame-timing traces in Phase 13; parser throughput with JVM microbenchmarks.

## 10. Reuse of Termux's terminal library

Termux's `terminal-emulator` and `terminal-view` libraries (Apache-2.0) were evaluated. Vertex writes its own core because its design goals differ: off-heap packed scrollback, snapshot publishing to a separate render cache, synchronized output, the Kitty keyboard protocol, and grapheme clusters. Termux's library remains a reference for edge-case behaviour. See ADR-007; if Greg prefers a faster start, forking it is the alternative.
