# ARKMC Dragon Development Plan

ARKMC will be developed in **eight dragon phases**. Each phase focuses on one species from its visual identity through its complete gameplay implementation. We will finish and validate a phase before starting the next species.

## Development rule for every phase

Each dragon phase follows this checklist. I will fill in sensible missing details where needed and document assumptions, rather than making you specify every technical value.

1. **Design lock** — silhouette, body proportions, colors, eyes, horns, scales, claws, tail, wings, textures, animations, sounds and visual effects.
2. **Entity and AI** — server-side entity foundation, ground/air movement, target selection, aggression, territory, patrol, idle, sleep, flee/retreat, defend-nest, attack patterns and reactions to players/other mobs.
3. **Stats and combat** — level range, health, armor, damage, attack reach, cooldowns, movement/flight speed, stamina, torpor, knockback resistance, growth stages and level scaling.
4. **Abilities** — trigger/control, range, damage or status effects, cooldown, stamina/resource cost, friendly-fire rules, visuals, sound and counterplay.
5. **Egg and hatching** — unique egg item/texture, nest placement, pickup rules, incubation conditions, temperature/time, progress display, hatchling appearance/stats and protection against duplication or item loss.
6. **Nest and world spawning** — biome/terrain/altitude rules, spawn weight, per-world and per-chunk caps, maximum alive count, minimum spacing, spawn attempts, safe spawn checks, nest count, guard radius, respawn delay and chunk-unload behaviour.
7. **Taming and ownership** — knockout threshold, torpor gain/decay, preferred food, food effectiveness, taming progress, starvation/interruptions, inventory safety, naming, owner permissions and tame failure/recovery.
8. **Death, loot and crafting** — death event handling, guaranteed and chance-based drops, level-scaled quantities, rare materials, loot protection/ownership rules, despawn/cleanup, species-specific armor and weapon recipes, stats, durability, special set bonuses and repair ingredients.
9. **Player interaction** — inspection range, spyglass details, commands/menus, follow/stay/guard/ride controls, mount restrictions, passenger safety and ability controls.
10. **Performance and exploits** — entity caps, AI tick throttling, distance-based activity, cooldown validation, anti-duplication, anti-farming safeguards, safe chunk unload/reload and protection against excessive block changes.
11. **Persistence and recovery** — save dragon UUID/species/level/location/health/owner/inventory/behaviour, taming and torpor state, nest/egg/incubation state and respawn data in SQLite. Recover safely after restart or crash.
12. **Tests and phase gate** — unit/integration tests, compile, inspect logs, verify the gameplay loop on a test Paper server and check that all earlier dragons still work.

No numeric balance value or final appearance is treated as approved until it is recorded in that dragon's specification. Initial values will be proposed by me, then tuned from testing.

## Eight phases

| Phase | Dragon | Starting identity and signature gameplay |
|---|---|---|
| 1 | Fire Dragon | Red/black scales, ember eyes, horns; fire breath, fireball and burn aura |
| 2 | Ice Dragon | Blue/white body, crystal spikes, icy wings; frost breath and freeze |
| 3 | Poison Dragon | Deep green scales, toxic spikes; poison breath and toxic cloud |
| 4 | Lightning Dragon | Gold/charged appearance, electric wing details; lightning strike and speed burst |
| 5 | Earth Dragon | Stone-like armor, heavy build; earth slam and rock shield |
| 6 | Shadow Dragon | Black/purple silhouette, violet eyes; shadow strike and temporary invisibility |
| 7 | Light Dragon | White/gold radiant design; healing aura and holy attack |
| 8 | Ancient Dragon | Largest/oldest visual tier, void effects; void blast and teleport |

These are starting concepts, not final art or balance specifications. Each phase will define its own complete species-specific values and mechanics.

## Species-specific death loot and equipment

Every dragon will have its own material family. For example, the Fire Dragon may yield scales, a claw, a fang and a rare heart/core. These materials will be used for that species' armor and weapons. Other dragons will receive equivalent but thematically distinct materials and recipes.

For each species, I will define:
- Which drops are guaranteed and which are chance-based.
- How level affects quantity or rare-drop chance, with sensible caps.
- Whether looting enchantments affect drops and how to prevent farming exploits.
- Armor piece recipes, defense, durability and any complete-set bonus.
- Weapon recipes, damage, attack speed, durability and special ability.
- Repair material and crafting station/workbench requirements, if needed.
- Clear item names, lore, icons and resource-pack textures.

A dragon's death must trigger its custom loot exactly once. Drops must not duplicate on chunk reload, server restart or repeated death callbacks. Tamed dragons will have a separate configurable death/drop policy so players cannot exploit killing their own dragons for unlimited materials.

## Shared foundation before species implementation

The common framework is built once and reused by all eight phases:

- Dragon species registry and shared stat/configuration model
- Stable entity identity and lifecycle tracking
- Level/stat scaling and configurable spawn controller
- AI/targeting and ability interfaces
- Shared egg, nest, hatching and incubation framework
- Shared knockout, taming, inventory and ownership interfaces
- Death/loot/recipe/equipment framework
- SQLite repository and restart recovery
- Resource-pack versioning and asset layout
- Common test fixtures and GitHub Actions build

This is enabling work, not a ninth dragon phase.

## Phase completion gate

A dragon phase is complete only when:
- Its design, behaviour and balance specification is documented.
- Spawn caps, territory, nest, egg and guarding rules are implemented.
- Combat, abilities, taming, ownership and player interactions work.
- Death loot drops exactly once and its equipment can be crafted and used.
- State survives restart and chunk unload/reload.
- Performance and exploit checks pass.
- Automated tests and GitHub Actions build pass.
- No regression is found in previously completed dragon phases.

A successful CI build proves code compilation and automated checks passed. It does not replace a real Paper-server gameplay test. The mandatory cross-phase regression procedure is documented in [`PHASE_END_AUDIT.md`](PHASE_END_AUDIT.md) and must be completed at the end of every species phase.

## Visual-model constraint

The plugin can use vanilla entities as server-side foundations, but a resource pack alone does not guarantee arbitrary animated 3D entity models on every client. The shared foundation must validate a no-paid-dependency model approach on the target Paper version. If a model or animation cannot be rendered reliably without an extra client mod or plugin, that limitation will be stated rather than hidden.

## Current status

The repository now includes the initial shared engine foundation: stable IDs for all eight species, common behaviour/taming-state enums, validated dragon identity and stat models, a configuration-backed species registry, SQLite persistence for dragon identity, and an atomic exactly-once death/loot claim. The plugin loads the registry on startup; `/arkmc info` reports the registered species count, while `/arkmc reload` rebuilds the registry. Automated tests cover species IDs, identity validation, persistence and exactly-once death claims. These are foundation capabilities, not complete dragon gameplay. Phase 1: Fire Dragon implementation is the next species task. At the end of every phase, the full audit in `PHASE_END_AUDIT.md` will recheck all previously completed phases and shared systems.
