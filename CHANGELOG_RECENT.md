## Gensokyo

* Added a 12,800 脳 10,240 Gensokyo map with its own terrain, biomes, roads, rivers, caves, and landmarks.
* Added the Gensokyo world preset.
* Added and expanded locations across the Human Village, Old Hell, the Lunar Capital, and other parts of Gensokyo.
* Added residences for the Aki sisters and Eternity Larva.
* Adjusted landmark placement, foundations, entrances, and connecting paths.
* Added streetlights, resting spots, shared spaces, residential courtyards, and small stalls to the Human Village.
* Added stables, livestock pens, a chicken coop, and hay storage.
* Added fixed Touhou NPCs at landmarks, with dialogue, activity boundaries, and a configuration option to disable them.
* Added independent NPC portraits and expanded the character roster.
* Fixed NPC station recovery after unloading or removal.
* Reduced small mushroom density in the Magic Forest.
* Adjusted wild boar, mushroom, bee, UFO, ice elemental, and aquatic mob spawning.
* Added Zstd chunk compression for Gensokyo. Existing vanilla chunks remain readable; compressed chunks require the mod to load.
* Fixed Zstd chunk saving with C2ME.

## Dream World & Moon

* Expanded the Dream World with new terrain, islands, ruins, crystal reefs, and exploration rewards.
* Added dream travel items for reaching distant areas and returning to visited locations.
* Added nightmare areas, sealed grounds, guardians, and nightmare crystal progression.
* Updated dream materials, crystals, plants, and item textures.
* Adjusted fairy spawning in the Dream World.
* Reworked the Moon sky with a separate Sun and Earth, regional star brightness, and lunar-ocean sky effects.

## Residents & NPCs

* Added residents tied to generated homes, with beds, daily routines, daytime outings, and nighttime rest.
* Added professions, hunger, food purchases, household supplies, and trade between residents.
* Resident wallets and supplies are separate from player coins and inventories.
* Added player trading with residents, daily stock, purchase limits, and occasional rare goods.
* Added shopkeepers and bookshops with real stock and coin storage.
* Added hauling between assigned supply chests and shops, including recovery for interrupted deliveries.
* Added street resident replacement and recovery.
* Added farming routines, crop harvesting and replanting, and work sounds.
* Added nighttime wandering and outdoor rest for residents without a home.
* Improved navigation through doors, gates, and stairs, including leaving upstairs bedrooms and returning home.
* Added a data-driven NPC quest system with dialogue conditions, stages, rewards, shared objectives, teams, and rotating activities. Story content is still being added.
* Added AI world actions for observing, following, waiting, moving, and working.
* Added persistent AI skill tasks for farming, fishing, shearing, breeding, smelting, sorting chests, and harvesting honey.
* Skill tasks pause when their owner is offline, too far away, or in another dimension, and resume when the owner returns.
* Improved NPC ownership checks, saved tasks, companion following, and customer preference menus.
* Fairies can now fly freely, hover while idle, and land when sitting or leashed.
* Improved maid fairy aiming and fixed knife projectiles not firing.

## Blocks & Decoration

* Added Iroha Maple and Itaya Maple trees, including saplings and complete wood sets.
* Added natural forest generation for both maple species.
* Fixed maple leaves decaying while still attached to a tree.
* Added missing pressure plates for the existing wood sets.
* Reworked lemon wood and fruit leaf textures.
* Added Japanese building and decoration blocks, including tatami, shoji, fusuma, roof tiles, lanterns, low tables, kotatsu, tea sets, and storage furniture.
* Updated furniture models, textures, collision shapes, and placement.
* Added support for placing zabuton on slabs and bed surfaces while keeping the correct seat height.
* Fixed zabuton interaction, removal, and piston movement on Polymer.
* Added dream crystal ore to the shared ore tag.

## Weapons & Equipment

* Added separate thrown entities for Nue's Trident and Gungnir, preserving their enchantments and return behavior.
* Fixed Gungnir's thrown model position and direction.
* Nue's Trident now increases sprinting speed in water.
* Throwing Knives now fire a tighter five-knife spread, with increased damage and speed and bonus damage against undead.
* Reworked the Flower Parasol: right-click briefly grants Speed and Resistance, reflects frontal projectiles, and clears danmaku.
* Added an altar recipe for Power of Nature and strengthened its bubble volleys.
* Fixed Power of Nature ignoring cooldown and durability costs.
* Reworked Vaisravana's Pagoda with aimed golden lasers and a sneak-use area attack that also buffs nearby allies.
* Strengthened the Jeweled Branch of Hourai's fireballs.
* Added a falling melee attack and new hit effects to the Magic Broom.
* Wind-Blessing Gohei now has a higher wind-charge chance in rain and a sneak-use ritual that buffs nearby friendly creatures.
* Reworked the Treasure Hunting Rod with visible ore outlines, vein detection, distance feedback, and markers that disappear when ore is mined.
* Reworked the deployed Bagua Furnace into a charging laser turret with alternating fan volleys.
* Added the Oni Iron Bar and Oni Mask. The mask weakens nearby hostile mobs and prevents oni from attacking the wearer on sight.
* Oni horns can now repair iron bars and oni masks.
* Reworked Exorcism Paper into a stackable thrown purification item, with increased recipe output.
* Adjusted equipment tiers, altar recipes, special weapons, and enchantment availability.
* Shortened oni melee reach and added attack windup and recovery.
* Reduced Iron Bar knockback to prevent repeated airborne hits.
* Added five Lunar weapon types: rifle, pistol, shotgun, submachine gun, and sniper rifle, each with matching magazines.
* Added aiming, recoil, reload behavior, distinct gun sounds, and experience-based damage bonuses to Lunar weapons.
* Reworked Rokanken and Hakuroken with charged dashes, sword waves, parries, purification, and dual-wield counters.
* Fixed sword charging being interrupted by client state and gave the two swords independent cooldowns.
* Added six ofuda types for home protection, sealing, warning, cleansing, guidance, and revealing youkai.
* Updated Lunar Type 4 and Type 5 weapon models and UV mapping.
* Updated dream item textures.

## Danmaku & Combat

* Added graze detection and sound feedback.
* Added target locking with Alt + left-click while holding a supported danmaku weapon.
* Added directional dashing with R and focused movement while sneaking. Dashing does not grant invulnerability.
* Added per-type danmaku hitboxes, durability, and cooldowns, and adjusted projectile damage and speed.
* Added configurable trajectory templates, including fan, view-aligned ring, and horizontal ring patterns.
* Trajectory settings now carry over through loot templates and the Strengthening Table.
* Fixed trajectory height, rotation, spread, and firing direction.
* Added a 64-projectile limit per item use, also applied to NPC danmaku attacks.
* Fixed Note danmaku reflection.
* Updated projectile facing and star danmaku rotation.
* Added client settings for danmaku display.
* Fixed invalid targets and several projectile null errors.

## Recipes, Trading & Drops

* Extended priest trades through level 5, increased Exorcism Paper rewards, and added oni horn purchases.
* Rebalanced monster coin drops, extra materials, and selected exploration chests.
* Adjusted resident prices, buyback limits, and rare goods.
* Added a chance to obtain grapes by breaking vines with a hoe.
* Added recipes for turning crop products back into seeds.
* Fixed altar recipes consuming the wrong material counts.
* Fixed the Danmaku Crafting Table rejecting valid ingredients.
* Fixed items becoming stuck in filtered inventory slots.
* Fixed the Owner Stick, milk effects, Rokanken, and Blessed Spiritual Log interactions.
* Fixed Silver Chests charging twice.
* Fixed missing loot tables and several default role selection errors.

## Compatibility & Other Fixes

* Added Trinkets Updated support for Fabric and NeoForge, with the Polymer compatibility patch included in the Polymer module.
* Fixed a client crash when rendering NPC held items with Bendable Cuboids and Player Animation Library.
* Merged duplicate Reimu and Chimata Fumo entries while keeping aliases for old items and placed blocks.
* Reorganized creative tabs, kitchenware, and decoration items.
* Added Shift-to-expand item descriptions.
* Updated translations and rewrote the Gensokyo Altar guide.
* Fixed the Sprawling Earth music disc not playing.
* Fixed boats sinking when entering higher water.

## Map Tools

* Added a browser-based Gensokyo map editor for terrain, biomes, surfaces, landmarks, and protected areas.
* Added change previews, validation, save, undo, import, and synchronization tools.
* Added CLI and MCP access for map authoring.

## Notes

* New buildings, streetlights, and village decorations appear in newly generated chunks; existing areas are not automatically rebuilt.
* Resident routines, farming commutes, and the new combat controls are still being refined.
* Quest tools are available, but this update does not include a complete story campaign.
