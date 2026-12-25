# SoulCompanions

Paper 1.21.11 plugin targeting Java 21.

## Build and install

From this directory, run `mvn package` with network access to the Paper Maven repository. Copy `target/SoulCompanions.jar` into the server's `plugins` directory and start the server.

## Commands

- `/soul` and `/soul info` show soul and ability information.
- `/soul summon <mob>` selects the Dead or Reincarnated summon used by SHIFT + F.
- `/soul dismiss` removes your currently loaded owned summons.
- `/soul gui` or `/soul admin` opens the admin configuration menu.
- `/soul reload` saves/reloads configuration and replaces the Soul recipe.
- `/soul give <player> <alive|dead|reincarnated>` and `/soul reset <player>` require `soulcompanions.admin`.

The companion is rendered as a small, invulnerable marker armor stand wearing white or black leather armor, with a particle halo. This avoids an NMS or external NPC dependency; it is a player-shaped visual approximation rather than a real player-skin NPC.

Soul-steal kills leave the attacker as Alive so the five-steal Berserk progression remains usable. The victim loses their soul and companion. Natural-death soul loss can be enabled in `config.yml`; it is disabled by default.
