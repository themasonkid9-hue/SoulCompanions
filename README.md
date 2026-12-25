# SoulCompanions

Paper 1.21.11 plugin targeting Java 21. Build locally with `mvn package`, then
copy `target/SoulCompanions-1.0.0.jar` into the server's `plugins` directory.
The GitHub Actions workflow builds on pushes and manual dispatch, and uploads
the JAR as the `SoulCompanions-jar` artifact.

The visible companion is an invulnerable, marker Armor Stand wearing dyed
leather armor, with golden dust particles for the Reincarnated halo. Paper
does not provide a built-in player-NPC/skin entity API, so this is a
vanilla-API player-shaped visual rather than an actual custom player skin.

Use `/soul`, `/soul info`, `/soul summon <mob>`, and `/soul dismiss`.
Administrators can use `/soul give <player> <type>` and `/soul reset <player>`.
Summons use their normal Minecraft behavior; mob types without combat AI do
not gain a new attack behavior solely by being summoned.