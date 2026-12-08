# LumenStashRange

![LumenStashRange](docs/thumbnail.png)

**Report issues to:** https://github.com/lumenmcsmp/LumenStashRange/issues

Terraria-style **quick stack** and **restock** for Fabric (Minecraft 26.3, Java 25).

One keypress sends one packet. The server moves items between your inventory and every nearby container in the same tick — no menus opened, no round trip per chest. Default range is 32 blocks (config, hard cap 64).

- **Quick stack** (unbound by default; assign it in Controls): moves items you carry into containers that already hold that item type. Nearest container first.
- **Restock** (unbound by default; assign it in Controls): brings items from nearby containers into your inventory. What exactly depends on the server's `restockMode`: `TOP_UP` only completes stacks you already carry, `FILL` (default) also brings new stacks of items you carry or just stashed (so Quick stack then Restock gives them back), `TAKE_ALL` brings everything that fits. New stacks go to free main-inventory slots, never the hotbar (unless `restockFillHotbar`) or armor.
- **Shulker boxes** (server option `shulkerExtract`, on by default; works with Easy Shulker Boxes): during a Quick stack, your loose items go into a container shulker that already holds them, before any loose stack. Shulkers are never emptied by a Quick stack. Shulkers completely full of one item are left alone (`shulkerSkipUniformFull`).
- **Unload button** (moved here from ChestToShulker): with a chest, double chest or barrel open, a button to the left of the window empties up to 2 full shulker boxes of your inventory into it. What does not fit stays in its shulker. Respects locked slots and the item blacklist. Hidden by default with LumenUI (turn it on in LumenUI, "Screen buttons"); always shown without it.
- **Lumen items are safe**: LumenBackpacks backpacks are never moved, and power items and LumenMirror items are never treated as the vanilla item they are made of.
- **Works without the client mod** via `/quickstack` and `/restock`.
- **Alt+click** a slot in your inventory to lock it (red corner mark); locked slots are never stacked, and Restock brings no new stack into an empty locked slot (it still tops up the stack already there). Hotbar is never stacked by default.
- Flying-item particles and a pickup sound show where items went (client mod only).

**Recommends [LumenUI](https://github.com/lumenmcsmp/LumenUI) 0.3.0 or newer** (shared GUI library) on the client for the settings screen and panel. Not needed on a server; without it the mod still works and just skips the GUI. To build from source, put `lumenui-<version>+26.3.jar` (built from the LumenUI repo) in `libs/`.

## Interface (client mod)
- **Inventory buttons**: three icon buttons to the left of the inventory window (Quick stack, Restock, Panel). Tooltips show the key and the server's range. They follow the window when the recipe book opens.
- **Panel** (key unbound by default, or the third button): Quick stack and Restock buttons, a lock grid (click a slot to lock or unlock it, same as Alt+click), Clear locks, and the server's limits (range, cap, cooldown, hotbar rule).
- **Options** (panel button or Mod Menu): flying items on/off, pickup sound on/off, clear locks.

Skipped on purpose: chests with an unopened loot table, locked/blocked containers, spawn-protected areas, furnaces/hoppers/etc. (only the block entity ids in `containerTypes` count).

## Config
- Server: `config/lumenstashrange.json`: `enabled`, `range`, `maxRange`, `cooldownTicks`, `stackHotbar`, `shulkerExtract`, `shulkerSkipUniformFull`, `restockMode`, `restockKeepFreeSlots`, `restockFillHotbar`, `showMessages`, `disabledDimensions`, `containerTypes`, `blacklist`, `commands`.
- Operators (permission level 2) can change it in game without restarting: `/stashrange show`, `/stashrange get <option>`, `/stashrange set <option> <value>` (saved to the file; lists are comma separated, `none` clears) and `/stashrange reload` (re-reads the file). Connected clients get the new limits right away.
- Client: `config/lumenstashrange-client.json` (`lockedSlots`, `lockTintSlot`, `animation`, `sound`).

## Development
- `./gradlew build` (includes unit tests for the layout and lock-grid logic)
- `./gradlew runServerTest` — headless dedicated server, ~200 chests, checks item conservation, locked slots, loot-table skipping and timing, plus fuzz runs with shulkers and the unload button that verify every total including shulker contents.

Idea inspired by [stack-to-nearby-chests](https://github.com/xiaocihua/stack-to-nearby-chests) (client-only, opens each chest through the GUI). No code is copied from it.
