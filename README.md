# Khaos Nexus

**Break the gates. Climb the Spire. Become a Paragon hunter.**

Khaos Nexus is an anime-inspired RPG mod for Minecraft 1.21.1 (NeoForge). Ranked dungeon gates tear open across your world, an endless tower waits in its own dimension, and every player picks a hunter class and climbs from E rank to S rank and beyond. It is a complete adventure on its own, and it scales up when you add other mods.

> **Status:** 1.2.0 for Minecraft 1.21.1 (NeoForge). Works on its own and alongside large modpacks.

![Spire town](docs/screenshots/spire-town-overview.png)

## Features
- **Nexus Gates, ranked E to S:** gates tear open near players a few times a day. Early gates lean toward E and D. A solo hunter can open a gate at their rank or one rank above it. Clear the mob wave, or step through into a themed dungeon instance with a boss, for loot by rank. Then the gate collapses.
- **Hunter Tomes (with Ars Nouveau):** casting classes get an Ars spell book that evolves with hunter rank (E to Paragon), gaining slots, glyph tier, source discount and a class attunement while keeping its spells.
- **Dungeon themes:** Rift Bastion, Frostbound Crypt, Overgrown Ruin, Scorched Forge, Sunken Temple, Void Sanctum, Sculk Hollow, Corrupted Cathedral and Crystal Cavern. With Create installed: Create Subway. With Mowzie's Mobs installed: Frostmaw Den and Wroughtnaut Forge Hall. E and D gates use unique rooms for the bundled themes. Themes are picked by biome and fully data-driven.
- **Crimson Rifts and rift overflows:** a rare Crimson Rift locks you in until you clear it, and its boss is stronger, but it pays double XP, bonus Rift Cores and a title. A gate nobody clears breaks open and spills its mobs into the world, and the server is warned.
- **Weekly modifiers:** every week, A and S gates roll rotating modifiers (Glass Cannon, Ironhide, Frenzy and more) that pay bonus XP and cores.
- **8 hunter classes:** Tank, Assassin, Caster, Ranger, Lifebinder, Berserker, Summoner and Necromancer, each with two keybound abilities and a skill tree. Upgrade power, cooldown and radius, take passives, and unlock a capstone at rank A.
- **Hunter ranks E to S, then SS and Paragon:** rank up with hunter XP. Past S, prestige ranks are earned by achievements: clear a Crimson Rift and climb the Spire. They grant a title, an aura and bonus skill points, and SS hunters can open SS gates.
- **Class mastery:** XP earned at rank S fills a per-class mastery track (levels 1–50). Spend the points on sidegrade perks, where each perk pairs a gain with a cost. Respec any time.
- **The Nexus Spire:** a tower in its own dimension. Each floor is 10 themed boss arenas, and the style changes floor by floor. Beat a level's guardian and its rift-gate lights up to take you onward. Every floor opens with a safe town that has an Alchemist, an Armorer (stock scales with your floor and rank), a repair Smith and a checkpoint. Deep floors scale up endlessly, and each floor's final guardian rolls an affix.
- **The Hollow Crown (1.2):** clear Spire floor 8, or use a Crown Shard on a Spire Gate, to enter the Underthrone. Rank A hunters can earn Crown Shards from gate and Spire bosses. Rank S hunters can open the Hollow Crown seal.
- **Leaderboards:** `/khaosnexus top` shows fastest clears per rank, Spire progress per season and weekly-modifier clears.
- **Cosmetic auras:** particle auras unlocked by achievements, shown in the world and on the Hunter Card.
- **Raids** for parties of up to 5, fought in a small arena around a craftable Raid Altar, with a personal loot chest and a lockout.
- **Hunter Card** with profile, nearby gates, skills and forge tabs, plus a cooldown HUD. New hunters receive a starter card on first join. Replacements come from a Guild Clerk, a Guild Desk, or the backup recipe.
- **Hunter's Path:** always-on advancements walk a new hunter through the card, class, first E gate and rank D. FTB Quests servers also get a matching Hunter's Path chapter.
- **Guild Desk shop:** spend Nexus Tokens for Rift Essence, a Faint Gate Compass, and a backup Hunter Card. The trade screen works for Java and Bedrock players. Guild Clerks buy tokens for food and materials.
- **Hunter Forge:** upgrade gear and class weapons with tiered materials, Rift Essence and Rift Cores.
- **Bosses:** the Khaos Warden of the Rift and the Spire Guardian, each with special attacks and an enrage phase.

## Works with your modpack (all optional)
- Apotheosis, Apothic Attributes, Iron's Spells and Ars Nouveau class bonuses, plus FTB stages and Curios.
- FTB Teams: members of the same team count as one hunter party for gates and raids. Built-in parties still work without FTB Teams.
- Optional items when their mods are installed: an Ars Nouveau glyph and shard, a Relics necklace, and Artifacts curios.
- L_Ender's Cataclysm bosses can appear in S-rank gates, with tuned health and damage, no arena griefing and a void rescue.
- `/khaosnexus compat check` reports what was detected.

## Commands
`/khaosnexus spire [enter|leave|checkpoint]` · `top <E..S|spire|weekly>` · `weekly` · `prestige` · `mastery [pick|reset]` · `aura [equip|clear]` · `title` · `party` · `bounty` · `class`

## Configuration
Everything is in `khaosnexus-server.toml`. The post-S content is in the `[endgame]` section and the tower in `[spire]`. Content is datapack-driven: gate modifiers, Spire themes, vendors and affixes, auras, mastery perks, dungeon themes, skill trees and forge tiers each live in a `data/<namespace>/khaosnexus_*` folder that you can override.

**Coming in 1.1** (included, but switched off by default): boss rush, monthly challenge gates, Ascension and 8-player group raids. Server owners can try them early with the matching `[endgame]` toggles.

## How to play
1. You receive a Hunter Card on first join. Use it (or press J) to open your profile, then pick a class (O). Lost the card? Craft one (book + paper + emerald) or buy one from a Guild Clerk.
2. Follow the Hunter's Path advancements. Find a Nexus Gate. Right-click it to start the wave, or step inside to enter its dungeon. A new solo hunter can open E and D gates. A refusal says why and where the last E or D gate was, or when the next natural gate can spawn.
3. Earn hunter XP to rank up and gain skill points. Spend them on the Hunter Card's Skills tab (J). Spend Nexus Tokens at a Guild Desk or Guild Clerk.
4. At any time, use `/khaosnexus spire enter` (or a Spire Gate block) to start climbing the tower.
5. After clearing Spire floor 8, sneak-use a Spire Gate to enter the Underthrone and start the Hollow Crown path.

## Building
`./gradlew build` builds the jar into `build/libs/`. `./gradlew runGameTestServer` runs the headless game tests.

## License
See [LICENSE](LICENSE).
