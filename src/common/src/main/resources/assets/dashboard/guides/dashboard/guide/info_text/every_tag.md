---
navigation:
  title: Every Tag
  parent: info_text/info_text.md
  icon: minecraft:name_tag
  position: -20
  keywords:
    - tags
    - list of tags
    - TPS
    - server tags
    - seed
    - slime chunk
---

# Every Tag

All the values you can show with [Info Text](./info_text.md). Write them in braces, so `biome` becomes `{biome}`.

> **Tip:** Looking for just one? The **Tags** list in the editor has a search box. <Color color="#FFAA00">Click</Color> a tag
> there to add it to your line.

Tags that are `true` or `false` are made for if statements, like `{if raining}`. See [Writing Lines](./writing_lines.md).

## Position

| Tag | Value |
| --- | --- |
| `x` `y` `z` | Your position, in whole blocks |
| `exact_x` `exact_y` `exact_z` | Your exact position, like 12.37 |
| `eye_y` | The exact height of your eyes |
| `chunk_x` `chunk_z` | The chunk you are in |
| `in_chunk_x` `in_chunk_z` | Where you are inside your chunk, 0 to 15 |
| `facing_name` | The direction you are facing, like North |
| `fine_facing_name` | The same in 8 directions, like North-West |
| `facing_short` `fine_facing_short` | The same in short, like N or NW |
| `facing` `fine_facing` | The same to use in ifs, like north or north_west |
| `compass` | A small compass, with the way you look in red |
| `yaw` | The way you look, -180 to 180. 0 is south, 90 is west. |
| `pitch` | How far up or down you look, -90 (up) to 90 (down) |
| `speed` | How fast you move, in blocks per second |
| `horizontal_speed` | The same without falling and jumping |
| `speed_x` `speed_y` `speed_z` | How fast you move in one direction |

## World

| Tag | Value |
| --- | --- |
| `biome` `biome_id` | The biome you are in, and its id |
| `dimension` `dimension_id` | The dimension you are in, and its id |
| `difficulty` `difficulty_id` | peaceful, easy, normal, or hard and the same as 0 to 3 |
| `hardcore` | `true` in a hardcore world |
| `light` | Light from blocks like torches at your feet, 0 to 15 |
| `sky_light` | Light from the sky at your feet, 0 to 15. Night and rain don't change it. |
| `sun_light` | Light from the sky right now, lower at night and in rain |
| `total_light` | How bright it is, from blocks or sky. Mobs can spawn when it is low. |
| `head_light` `head_sun_light` `head_total_light` | The same at your head |
| `weather` | clear, rain, or thunder |
| `raining` | `true` while rain falls where you are, so not in deserts or snow |
| `snowing` | `true` while snow falls where you are |
| `thundering` | `true` during a thunderstorm, but not in deserts |
| `moon_name` `moon_phase` | The moon phase, like Full Moon, and the same as 0 to 7 |
| `temperature` | The temperature where you stand. Below 0.15 it snows. |
| `biome_temperature` | The biome's own temperature, without the cold of high places |
| `rainfall` | How rainy the biome is, 0 to 1 |
| `can_snow` | `true` where rain falls as snow |

## What you look at

| Tag | Value |
| --- | --- |
| `look_block` | The name of the block, empty when none |
| `look_block_id` | Its id, to use in icons |
| `look_name` `look_id` | The name and id of the block or mob |
| `look_number_id` | Its number id, 0 when none. It can differ between worlds. |
| `look_meta` | A number of the block, like a crop's age or redstone signal strength |
| `look_distance` | How far away it is, in blocks |
| `look_light` `look_sky_light` | Block light and sun light on the side you look at |
| `look_power` | Redstone power reaching the block, 0 to 15 |
| `look_strong_power` | Only the strong power, which goes through solid blocks |
| `look_power_out` | Strong power the block gives off, like 15 for a lever that is on |

Power from comparators is not counted, since the server keeps it to itself.

## Time

| Tag | Value |
| --- | --- |
| `day` `year` | The world's day and year. A year has 365 days. |
| `time_24` `time_12` | The time in the world, like 18:30 or 06:30 PM |
| `hour` `minute` | Only the hour or the minute of that time |
| `day_time` | The time of day in ticks, 0 to 23999. 0 is sunrise. |
| `is_day` `is_night` | `true` during the day or the night. Beds work at night. |
| `world_age` | Seconds this world has been running in total |
| `play_time` | Seconds since you joined |
| `real_time` `real_time_12` | Your computer's clock, like 18:30 or 06:30 PM |
| `real_date` `real_day_of_week` | Your computer's date, like 2026-12-31, and the day, like Monday |

Use the time format for seconds, so `{play_time|time}` shows 1:02:05.

## Player

| Tag | Value |
| --- | --- |
| `health` `max_health` | Your health and the most you can have, 2 per heart |
| `absorption` | Your extra golden hearts, 2 per heart |
| `food` | Your food, 0 to 20 |
| `saturation` | Your saturation, used up before food |
| `exhaustion` | Uses up saturation as it fills. Needs AppleSkin. |
| `air` `air_ticks` | Your air bubbles, 10 when full, and the exact air, 300 when full |
| `armor` | Your armor points, 0 to 20 |
| `xp_level` | Your experience level |
| `xp_progress` | How far you are to the next level, 0 to 1 |
| `xp_this_level` | Experience you collected in this level so far |
| `xp_until_next` | Experience you still need for the next level |
| `xp_cap` | Experience this level takes from start to end |
| `xp_total` | All the experience you collected, spent levels too |
| `score` | The score you see when you die |
| `gamemode` `gamemode_id` | Survival, Creative, Adventure, or Spectator and the same as 0 to 3. |
| `username` | Your player name |
| `burning` | `true` while you are on fire |
| `wet` | `true` while you are in water or out in the rain |
| `eating` | `true` while you eat or drink |
| `invisible` | `true` while you are invisible |
| `invulnerable` | `true` while nothing can hurt you, like in creative |
| `alive` | `true` unless you are on the death screen |

## Movement

| Tag | Value |
| --- | --- |
| `sneaking` `sprinting` `flying` | `true` while you sneak, sprint, or fly |
| `on_ground` `in_water` | `true` while you stand on a block, or are in water |
| `riding` `riding_horse` | `true` while you ride a horse, donkey, mule, or anything else |
| `mount_name` | The name of what you ride, empty when on foot |
| `mount_health` `mount_max_health` | Its health and the most it can have, 2 per heart |
| `mount_speed` | How fast your horse can run, in blocks per second |
| `mount_jump` | How high your horse can jump, in blocks |

## Held item

| Tag | Value |
| --- | --- |
| `held_name` | The name of the item in your hand, empty when none |
| `held_id` | Its id, to use in icons |
| `held_number_id` | Its number id, 0 when none. It can differ between worlds. |
| `held_meta` | How used the tool in your hand is, 0 when new |
| `held_count` `held_total` | How many are in your hand, and in your whole inventory |
| `held_durability` `held_max_durability` | Uses left on your tool, and its original amount |

## Armor

These are for the helmet. For the other pieces, start with `chestplate`, `leggings` or `boots` instead, like
`boots_name`.

| Tag | Value |
| --- | --- |
| `helmet_name` | Its name, empty when none |
| `helmet_id` | Its id, to use in icons |
| `helmet_number_id` | Its number id, 0 when none. It can differ between worlds. |
| `helmet_meta` | How used it is, 0 when new or none |
| `helmet_durability` `helmet_max_durability` | Uses left, and the uses it has when new |

## Inventory

| Tag | Value |
| --- | --- |
| `free_slots` | How many slots are empty in your inventory and hotbar together. 36 when you carry nothing, 0 when full. |
| `hotbar_slot` | The number of the currently active hotbar slot. Ranges from 1 to 9, left to right. |

## Potion effects

| Tag | Value |
| --- | --- |
| `potions` | All your effects, like Speed II 1:30, Haste 0:45 |
| `potion_count` | How many effects you have |
| `potion_ids` | Your effects with their ids, like Speed (minecraft:speed) |
| `speed_time` `speed_level` | Seconds left and the level of one effect, by its name. 0 when you don't have it. |
| `effect_1_name` `effect_1_level` `effect_1_time` | The first effect you have. Up to effect_10 for the tenth. |
| `effect_1_bad` | `true` when it is a bad effect, like Poison |

Use any of these names instead of speed: slowness, haste, mining_fatigue, strength, instant_health, instant_damage,
jump_boost, nausea, regeneration, resistance, fire_resistance, water_breathing, invisibility, blindness, night_vision,
hunger, weakness, poison, wither, health_boost, absorption and saturation.

Effects from other mods work too. Use the name after the colon in the id that `{potion_ids}` shows.

## Nearby players

| Tag | Value |
| --- | --- |
| `nearby_player_count` | How many other players are near you |
| `nearby_player_1_name` | The name of the closest player. Up to nearby_player_10 for the tenth closest. |
| `nearby_player_1_distance` | How far away that player is, in blocks |

Players who sneak are left out.

## Your game

| Tag | Value |
| --- | --- |
| `fps` | Frames per second |
| `memory_used` `memory_max` | Memory the game uses, and the most it may use, in MB |
| `memory_allocated` | Memory the game has set aside so far, in MB |
| `entities` `entities_rendered` | Mobs, items, and players around you, and how many of them are drawn |
| `loaded_chunks` | Chunks your game has loaded |
| `resource_pack` | The name of your top resource pack |

## Your server

These work on every server:

| Tag | Value |
| --- | --- |
| `server_name` | Its name in your server list. In singleplayer, the world's name. |
| `server_address` | Its address, empty in singleplayer |
| `server_ip` `server_port` | The IP address and port you are connected to, empty in singleplayer |
| `ping` | Your ping in ms |
| `players` | How many players are online |
| `view_distance` | The server's view distance, in chunks |

## Only with Dashboard on the server

Your game doesn't know these values, only the server does. They work in singleplayer. On a server, they need Dashboard
installed there too, and the owner can turn them off. If the server doesn't send a value, it shows `{?}`.

| Tag | Value |
| --- | --- |
| `tps` | The server's ticks per second. 20 is perfect, lower means it lags. |
| `mspt` | How long a tick takes, in ms. Over 50 means it lags. |
| `dimension_tps` `dimension_mspt` | The same for the dimension you are in |
| `server_chunks` `server_entities` | Chunks and entities the server has loaded in your dimension |
| `server_tile_entities` | Machines, chests, and other complex blocks in your dimension |
| `server_memory_used` `server_memory_max` | The server's memory, and the most it may use, in MB |
| `server_uptime` | Seconds since the server started |
| `rain_time` `thunder_time` | Seconds until rain or a thunderstorm starts or stops |
| `next_rain` | The same for rain, but short, like 45s, 12m or 2h |
| `slime_chunk` | `true` in a slime chunk |
| `seed` | The world seed |

Most servers keep their seed secret. Then `{seed}` and `{slime_chunk}` only work for ops.
