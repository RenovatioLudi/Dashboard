# Dashboard

[![CurseForge downloads](https://cf.way2muchnoise.eu/1899403.svg)](https://www.curseforge.com/minecraft/mc-mods/dashboard-modern)

A port of [Dashboard](https://github.com/GTNewHorizons/Dashboard) (Minecraft 1.7.10) to 1.20.1
(Forge and Fabric) and 1.21.1, 26.1.2, 26.2, 26.3 and 26.4 (NeoForge and Fabric). It is not affiliated with the
GTNH team.

Dashboard works on your client alone. A server that has it too can show [a few values only it knows](#server-values),
and lets you [count sheep](#counting-sheep) for as long as you like.

On 26.4, NeoForge 26.4.0.9-beta or newer is needed.

This version moves, resizes and hides the parts of Minecraft's own HUD, changes how they look, and adds a few elements
of its own, including your own text with live values. It can move, resize and hide other mods' HUD too.

## Using it

Press **Open HUD Editor** at the bottom of the Esc menu, or bind **Open Dashboard HUD Editor** in Controls, under
**Dashboard** (it has no key by default). You can also use the Config button in the mod list (Forge and NeoForge) or in Mod Menu (Fabric), then
**Open HUD Editor**.

Hover over an element in the editor, then:

| Action | How |
|---|---|
| Move it | Drag it (hold **Shift** to stop it snapping) |
| Move it by 1 pixel | **Arrow keys** |
| Hide or show it | **Right-click** |
| Resize it | Hold **Left Alt** and scroll |
| Change how see-through its background is | Hold **Left Control** and scroll (inventory) |
| Zoom into a picture | Scroll, then drag with the **middle button** to look around |
| Reset its position | **R** |
| Reset its size | **Left Alt + R** |
| Reset its background opacity | **Left Control + R** |
| Lock or unlock it | **L** |
| Attach it to another element, or detach it | **A** |
| Snap it to other elements | Hold **S** while dragging |
| Make it move out of another element's way | **V**, then click the other element |
| Pick which way it moves | **B** |

The config screen in the mod list or Mod Menu also has the editor's settings. **V** and **B** only take effect in game
once **Avoid Overlap** is turned on there.

You can change these keys in Controls, under **Dashboard Editor**. The **?** in the editor menu shows them with your
own keys, and **D** hides the menu.

The editor's **Customize** button opens the look settings:

- **Bars:** the original's seven themes for health, armor, food, air, mount health, experience, horse jump and boss
  bars, the side each bar fills from, and a number next to each bar. Resource packs made for the original's themes work.
- **Crosshair:** the original's crosshair shapes, at 1x to 5x size.
- **Hotbar:** numbers on the slots, showing the bound key or the slot number.
- **Screen Overlays:** how strong the pumpkin, portal, fire, water, vignette and sleep overlays are, how high the fire
  reaches, and how much the screen shakes and wobbles.
- **Rendering:** items to hide when you hold them.
- **Scoreboard:** show or hide the scores' numbers.
- **Status Effects:** what each box shows, how the effects stack and sort, and where their level is written.
- **Armor:** the slot backgrounds, empty slot icons, damage bars and how durability is written.

### Dashboard's own elements

- **Status effects** take the place of Minecraft's effect icons: one box per effect, with its name and time left.
- **Inventory** shows your 27 storage slots while you play.
- **Armor** shows each piece you wear, and its durability if you want it.
- **Item Pickups** lists what you just picked up.
- **Pictures:** every PNG in `config/dashboard/images/` becomes an element you can place. An `images.json` in the same
  folder can set a picture's name, size, position, opacity and animation. Resource packs can add pictures too, and one comes built in: Ethel the Cat, hidden until you unhide it. In chat,
  scroll over a picture to zoom and drag to look around. **Show/Hide Pictures** in Controls has no key by default.

Inventory, armor and item pickups start hidden. Right-click them in the editor to show them.

### Info Text

The editor's **Info Text** button lets you put your own text on the HUD. A line can hold live values such as `{x}`,
`{fps}` or `{biome}`, conditions such as `{if light < 8}...{end_if}`, colors, styles and icons. The **Tags** and
**Preset Lines** boxes list what there is. Each block of text is its own element that you can move and resize.

There are three layouts. Bind **Next HUD Layout** to switch between them.
In the Info Text editor you can also switch layouts and copy blocks from another one.

Put `|copy` after a value, as in `{x|copy}`, and clicking it while the chat is open copies it. Shift-click copies the
whole line.

Put `|run=` and a command after a value or an icon, as in `{"Home"|run=/home}`, to make a button that runs it. Open
the chat and click it. The command runs as if you had typed it.

**Import IGI** in the Info Text editor turns InGame Info XML's `config/InGameInfoXML.cfg`, and the files in
`config/InGameInfoXML/`, into Info Text blocks.

### Guide

With [GuideME](https://modrinth.com/mod/guideme) installed (Forge and NeoForge only), the original mod's guide is in
the game. Type `/guidemec dashboard:guide open` to read it.

### Server values

TPS and tick times, loaded chunks, entities and block entities, server memory and uptime, the world seed and the time
until rain or thunder come from the server. They show `{?}` until a server with Dashboard sends them. Your own
singleplayer world counts. Only the values your visible lines use are sent.

`config/dashboard/server.json` on the server, or **Server** in the config screen in singleplayer, decides what is sent:

- `serverTags`: send any of them. On by default.
- `debugTags`: send TPS, tick times, counts, memory and uptime. On by default.
- `debugTagsOpsOnly`: send those only to ops. Off by default.
- `shareSeed`: send the seed, which also shows slime chunks, to everyone. Off by default. Ops, and everyone in
  singleplayer, get it anyway.

### Counting Sheep

Once in a while, 1 time in 100 by default, sheep jump over a fence while you lie in bed, and Dashboard counts them.
With Dashboard on the server, the night is not skipped until you press **Go to Sleep** or all 100 sheep have jumped.
Without it, the sheep show until the night is skipped as usual. The config screen turns it off or changes the chance,
and also turns off the button in the Esc menu.

### Other mods' HUD

A HUD part that another mod registers with NeoForge, Forge or Fabric gets its own box in the editor once it has drawn
something, and keeps it in later sessions. Tick the mod under **Mods** in the editor menu to see its boxes. Jade's
tooltip and the minimaps of Xaero's Minimap and JourneyMap get a box too, although they draw in their own way.

- On 1.20.1 and 1.21.1 Fabric there is one box per draw hook, so things a mod draws from the same hook move together.
- Any other mod that draws its HUD without registering it with the loader can't be moved.
- On 1.20.1 and 1.21.1, a part made only of hand-built vertices gets no box.
- Anything that covers almost the whole screen stays where it is.
- What a mod draws around a vanilla part while the loader draws that part moves with it, and AppleSkin's overlays go
  where the health and food bars go. A themed bar leaves all of that out, and shows in place of a mod's own redraw of
  the bar. On 1.20.1 Fabric, AppleSkin's preview of restored health follows the food bar.

Settings are saved in `config/dashboard/`.

## Building

You need Python 3, bash, git and JDKs 17, 21 and 25; Gradle downloads everything else it needs.
`tools/build.sh all` builds every version, and `tools/build.sh 26.2` builds one. The jars land in `dist/dev/`.

## Credits

The original mod is [Dashboard](https://github.com/GTNewHorizons/Dashboard), written by Ranzu and contributors for
GT New Horizons. The **Vanilla+** and **Neon Dreams** bar themes are by [Embri](https://github.com/Graymare).
The **Lathe**, **Neonite** and **Pressurized Gas** themes are by Ender Non.

## License

LGPL-3.0, like the original. See `LICENSE` and `COPYING`.
