# Changelog

## 0.7.4
- Fix: LumenBackpacks backpacks are never moved by Quick stack, Restock or Unload (to the game they are chests, so they could be stashed with plain chests).
- Fix: LumenBackpacks power items and LumenMirror items (magic mirror, place marker) are their own item type: they no longer move, or attract items, just because the vanilla base item matches. Neither mod is required.

## 0.7.3
- Fix: Restock no longer brings new stacks into locked slots that are empty.
- Fix: players without the client mod saw raw translation keys (e.g. `lumenstashrange.stacked`); messages now carry an English or Spanish fallback.
- Fix: `/stashrange set commands false` (or true) now applies at once, without a restart.
- Fix: a broken server config is never written over: `/stashrange reload` reports the failure and `/stashrange set` is refused until it is fixed. An unknown `restockMode` name counts as broken (it used to be silently rewritten as `FILL`).
- Fix: a broken client config is copied to `lumenstashrange-client.json.broken` before it can be replaced.
- Fix: if furnaces or other sided containers are added to `containerTypes`, Restock only takes what a hopper below could take (never the item being smelted).

## 0.7.2
- Keybinds are now unbound by default; assign them in Controls.

## 0.7.1
- TidyUp lock sharing now looks for LumenTidyUp (`lumentidyup`) first and falls back to the old TidyUp 0.3.x

## 0.7.0
- Renamed from StashRange to LumenStashRange. Mod id is now `lumenstashrange` and the jar `lumenstashrange-<version>+26.3.jar`. Remove the old `stashrange` jar. Client and server must both be 0.7.0: network channels moved to the `lumenstashrange` namespace, so older clients stay inactive.
- Config files are now `config/lumenstashrange.json` and `config/lumenstashrange-client.json`. On first start the old file is copied once (the old one is kept).
- The `/stashrange` command keeps its name.
- Needs LumenUI 0.3.0 (renamed from LeivurUI) for the panel and screen-button settings. Saved positions of the screen buttons are lost once (the button ids changed with the mod id); keybinds under Controls are rebound to defaults too.

## 0.6.3
- Fix: the client crashed on startup without LeivurUI installed (the panel screen was constructed straight from the client class). LeivurUI is optional again, as documented. No change for players who have it. The server side is unchanged.

## 0.6.2
- Network channel ids now end in `_v2`. Clients on an older jar no longer share a channel with the server, so the mod stays inactive for them instead of causing a decode error. Client and server must both be 0.6.2.

## 0.5.0
- Unload button (moved here from ChestToShulker): with a chest, double chest or barrel open, empties up to 2 full shulker boxes of your inventory into it, instantly. Whatever does not fit stays in its shulker. Respects locked slots and the item blacklist. Hidden by default: turn it on in LeivurUI, "Screen buttons" (without LeivurUI it is always shown).
- New server options `shulkerExtract` and `shulkerSkipUniformFull`: Quick stack also empties the shulkers you carry into containers that already hold the item loose, and puts your loose items into container shulkers that already hold them (works with EasyShulkerBoxes). Shulkers completely full of one item are left alone by default. Shulkers already inside a container are never emptied by a quick stack.

## 0.3.0
- Fix: Restock after a Quick stack said "nothing to move" because it only completed stacks you still carried. New server option `restockMode` (`TOP_UP`, `FILL` default, `TAKE_ALL`); `FILL` brings back item types you carry or just stashed into free main-inventory slots.
- The "nothing" message now says why: no containers within N blocks, nothing to stack, or no stack to top up. A request during the cooldown now says so instead of doing nothing silently.
- New server options: `enabled`, `restockKeepFreeSlots`, `restockFillHotbar`, `showMessages`, `disabledDimensions`.
- New operator commands `/stashrange show|get|set|reload`; changes apply without a restart.
- A config file that cannot be parsed is no longer overwritten with defaults (the error is logged and the previous settings are kept); `maxRange` is capped at 128 and bad values are clamped.
- Server test covers stack-then-restock, the three restock modes, free-slot reservation, no containers, and the new switches.

## 0.2.0
- Inventory icon buttons (Quick stack, Restock, Panel) with tooltips, following the window.
- New panel (`K`): actions, clickable lock grid, server limits. The server sends its range, cap, cooldown and hotbar rule on join (new `StashInfo` packet; vanilla clients are unaffected).
- Options screen rebuilt on a responsive layout, with a new pickup-sound toggle. Texts in English and Spanish.
- Unit tests for the layout and lock-grid logic.

## 0.1.0
- Server-authoritative quick stack and restock, /quickstack and /restock, keybinds, Alt+click slot lock, flying-item effect.
