# SoulCompanions

Paper 1.21.11 plugin targeting Java 21.

## Build and install

From this directory, run `mvn package` with network access to the Paper Maven repository. Copy `target/SoulCompanions.jar` into the server's `plugins` directory and start the server.

## Features

Each first-time player receives one of six random soul types. The visible, invulnerable marker armor-stand companion follows its owner and shows a configurable particle halo; it is an in-game visual approximation, not a player-skin NPC. Sneak + swap-hand (SHIFT + F) activates the type's configured ability.

- **Alive / Consumer:** steal a soul by killing a soul-bearing player; five steals permanently unlock Berserk.
- **Dead / Corpse:** summon undead allies for a limited time.
- **Reincarnated / Witch:** unlock mob types by killing them, then summon an unlocked type.
- **Exorcist:** drain enemies nearby and heal for the health actually removed.
- **Voidborn / Abyss:** pull nearby enemies, slow them, and gain stronger effects from kills.
- **Demon / Hellspawn:** build Bloodlust bonus hearts from player kills; death resets the stacks.

Summoned mobs are marked to protect their owner, target hostile mobs and enemy players, and despawn when their configured lifetime ends. Players without a soul can right-click a crafted Soul item to receive a random type.

## Commands

- `/soul` and `/soul info` show player status and the six abilities.
- `/soul summon <mob>` selects an undead summon for Dead or an unlocked summon for Reincarnated.
- `/soul dismiss` removes your active summons.
- `/soul gui` opens the admin configuration menu.
- `/soul reload` reloads config and refreshes the plugin without restarting.
- `/soul give <player> <alive|dead|reincarnated|exorcist|voidborn|demon>` and `/soul reset <player>` require `soulcompanions.admin`.

The Soul recipe is configurable under `soul_recipe` in `config.yml`; crafted Soul items have a maximum stack size of one. Player progress, unlocked/used mobs, cooldowns, kills, and Bloodlust stacks are stored in `data.yml`.
