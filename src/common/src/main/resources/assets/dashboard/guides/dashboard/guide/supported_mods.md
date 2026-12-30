---
navigation:
  title: Supported Mods
  parent: index.md
  icon: minecraft:bookshelf
  position: -40
  keywords:
    - mods
    - compatibility
    - minimap
    - Jade
---

# Supported Mods

You can move, resize, and hide parts of other mods in the HUD editor. The editor only shows mods you have installed.

A HUD part that another mod registers with NeoForge, Forge or Fabric gets its own box once it has drawn something.
Jade's tooltip and the minimaps of Xaero's Minimap and JourneyMap get a box too.

Don't see a mod in the editor? Click **Mods** in the menu and tick it. A mod that draws its HUD without registering it
with the loader can't be moved.

On 1.20.1 and 1.21.1 Fabric there is one box per draw hook, so things a mod draws from the same hook move together.

## Mods that add something

- **AppleSkin:** its overlays on the health and food bars move with those bars, and `{exhaustion}` shows a value.
