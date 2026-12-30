---
navigation:
  title: Formats and Icons
  parent: info_text/info_text.md
  icon: minecraft:clock
  position: -40
  keywords:
    - format
    - round
    - decimals
    - percent
    - icon
    - copy
    - command button
    - run
---

# Formats and Icons

Change how a value is written, make it clickable, or put a small picture in your text.

## Formats

Write a format after the tag, with a `|` in between. You can use more than one:

```text
{speed|decimals=1}   {xp_progress|percent|round}
```

These are all the formats:

| Format | What it does | Example |
| --- | --- | --- |
| `round` | Rounds to a whole number | 12.6 shows 13 |
| `floor` | Rounds down | 12.9 shows 12 |
| `decimals=2` | Always this many decimals, 0 to 10 | 20 shows 20.00 |
| `short` | Shortens big numbers | 12345 shows 12.35K |
| `separators` | Splits big numbers | 12345 shows 12,345 |
| `percent` | As a percent | 0.25 shows 25% |
| `time` | Seconds as a time | 90 shows 1:30 |
| `roman` | As a roman numeral | 2 shows II |
| `lowercase` | In small letters | Rain shows rain |
| `uppercase` | In capital letters | Rain shows RAIN |
| `capitalize` | Starts with a capital letter | rain shows Rain |

## Click to copy

Add `|copy` to a value you want to copy:

```text
{x|copy} {y|copy} {z|copy}
```

It looks normal while you play. Open the chat and it gets an underline: <Color color="#FFAA00">click</Color> it to copy
it, or <Color color="#FFAA00">Shift + click</Color> to copy the whole line.

## Click to run a command

Add `|run=` and a command to make a button:

```text
{"Home"|run=/home}
```

Open the chat and it gets a green underline. Hold your mouse over it to see the command, and
<Color color="#FFAA00">click</Color> to run it.

It works as if you typed the command yourself, so it only works for commands that you are allowed to use.

## Icons

An icon is a small picture in your line. The easiest one is an item, by its id:

```text
{icon:clock} {time_24}
```

There are more kinds of icons:

| Write | Shows |
| --- | --- |
| `{icon:minecraft:clock}` | An item. For items from other mods, start with the mod's name. |
| `{icon:held}` | The item in your hand |
| `{icon:look_block}` | The block you look at |
| `{icon:helmet}` | The armor you wear, also chestplate, leggings, and boots |
| `{icon:hotbar_1}` | The item in a hotbar slot, 1 to 9 |
| `{icon:effect:speed}` | The icon of a potion effect |
| `{icon:effects}` | All effects you have right now |
| `{icon:ping}` | Your connection bars |

Icons can be buttons too: `{icon:clock|run=/time set day}`.

> **Tip:** Don't know the id of an item? Hold it and show `{held_id}`. For a block, look at it and show `{look_block_id}`.
