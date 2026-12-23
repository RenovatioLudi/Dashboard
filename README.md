# Dashboard

A port of [Dashboard](https://github.com/GTNewHorizons/Dashboard) from GT New Horizons (Minecraft 1.7.10) to 1.20.1
(Forge and Fabric) and 1.21.1, 26.1.2, 26.2, 26.3 and 26.4 (NeoForge and Fabric). It is client-side only, and not
affiliated with the GTNH team.

This version moves, resizes and hides the parts of Minecraft's own HUD. The original can also restyle them, add
elements of its own, show custom text and move other mods' HUD. Those are not ported yet.

## Using it

Bind **Open Dashboard HUD Editor** in Controls, under **Dashboard** (it has no key by default), and press that key in a
world. Without a key, use the Config button in the mod list (Forge and NeoForge) or in Mod Menu (Fabric), then
**Open HUD Editor**.

Hover over an element in the editor, then:

| Action | How |
|---|---|
| Move it | Drag it (hold **Shift** to stop it snapping) |
| Move it by 1 pixel | **Arrow keys** |
| Hide or show it | **Right-click** |
| Resize it | Hold **Left Alt** and scroll |
| Reset its position | **R** |
| Reset its size | **Left Alt + R** |
| Lock or unlock it | **L** |
| Attach it to another element, or detach it | **A** |
| Snap it to other elements | Hold **S** while dragging |
| Make it move out of another element's way | **V**, then click the other element |
| Pick which way it moves | **B** |

The config screen in the mod list or Mod Menu also has the editor's settings. **V** and **B** only take effect in game
once **Avoid Overlap** is turned on there.

You can change these keys in Controls, under **Dashboard Editor**. The **?** in the editor menu shows them with your
own keys, and **D** hides the menu.

There are three layouts. Bind **Next HUD Layout** to switch between them.

Settings are saved in `config/dashboard/`.

## Building

`tools/build.sh all` builds every version, and `tools/build.sh 26.2` builds one. The jars land in `dist/dev/`.

## Credits

The original mod is [Dashboard](https://github.com/GTNewHorizons/Dashboard), written by Ranzu and contributors for
GT New Horizons.

## License

LGPL-3.0, like the original. See `LICENSE` and `COPYING`.
