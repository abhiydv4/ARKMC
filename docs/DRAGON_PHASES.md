# ARKMC Dragon Development Plan

ARKMC will be developed in **eight dragon phases**. Each phase focuses on one species from its visual identity through its complete gameplay implementation. We will finish and validate a phase before starting the next species.

## Development rule for every phase

Each dragon phase follows the same checklist:

1. **Design lock** — approve the dragon's silhouette, body proportions, colors, eyes, horns, scales, wings, animations and sound identity.
2. **Entity and AI** — choose the safest vanilla entity foundation, define ground/air movement, target selection, aggression range, reactions and combat behaviour.
3. **Stats and combat** — define level range, health, armor, damage, attack cooldowns, movement speed, stamina, flight speed, torpor and growth/scaling rules.
4. **Abilities** — specify each ability's trigger, range, damage/effect, cooldown, resource cost, visual effect and sound.
5. **Egg and hatching** — design egg appearance, item identity, incubation conditions, temperature/time rules, hatchling stats and protection against duplication or loss.
6. **Nest and world spawning** — define nest structure/appearance, allowed biomes, altitude/terrain, spawn chance, per-world and per-chunk limits, nearby-player rules, nest guard radius and respawn timing.
7. **Taming and ownership** — set knockout threshold, torpor behaviour, preferred foods, food effectiveness, taming speed, interruption rules, naming and owner permissions.
8. **Drops and equipment** — set species-specific loot, crafting ingredients, armor/weapon recipes, durability and special effects.
9. **Persistence and recovery** — save dragon identity, location, health, owner, inventory, behaviour, nest/egg state and taming state safely in SQLite.
10. **Tests and phase gate** — run compilation and automated tests, inspect logs and verify that earlier dragon phases still work before merging the next phase.

No numeric balance value or final appearance is treated as approved until it is recorded in that dragon's specification.

## Eight phases

| Phase | Dragon | Design direction to decide in that phase |
|---|---|---|
| 1 | Fire Dragon | Red/black scales, ember eyes, horns, fire breath and fireball identity |
| 2 | Ice Dragon | Blue/white body, crystal spikes, icy wings, frost breath and freeze effects |
| 3 | Poison Dragon | Deep green scales, toxic spikes, poison breath and lingering toxic cloud |
| 4 | Lightning Dragon | Gold/charged appearance, electric wing details, lightning strike and speed burst |
| 5 | Earth Dragon | Stone-like armor, heavy build, earth slam and rock shield |
| 6 | Shadow Dragon | Black/purple silhouette, violet eyes, shadow strike and temporary invisibility |
| 7 | Light Dragon | White/gold radiant design, healing aura and holy attack |
| 8 | Ancient Dragon | Largest/oldest visual tier, void effects, void blast and teleport |

The descriptions above are starting concepts, not final art or balance specifications. Each phase will lock its own details before implementation.

## Shared foundation before species implementation

The common framework is built once and reused by all eight phases:

- Dragon species registry and shared stat model
- Safe entity identity and lifecycle tracking
- Level/stat scaling and configurable spawn controller
- SQLite repository and restart recovery
- Shared taming, inventory, ownership and behaviour interfaces
- Resource-pack versioning and asset layout
- Common test fixtures and GitHub Actions build

This is enabling work, not a ninth dragon phase.

## Phase completion gate

A dragon phase is complete only when:

- Its design and balance specification is documented.
- Its spawn, nest, egg and guarding rules are implemented.
- Its combat, abilities, taming and ownership loop works.
- Its drops and equipment are implemented where specified.
- Its persistent state survives a restart.
- Automated tests and the GitHub Actions build pass.
- No regression is found in previously completed dragon phases.

A successful CI build proves the code compiled and its automated checks passed. It does not replace a real Paper-server gameplay test.

## Visual-model constraint

The plugin can use vanilla entities as server-side foundations, but a resource pack alone does not guarantee arbitrary animated 3D entity models on every client. Before committing to a model pipeline, the shared foundation phase must validate a no-paid-dependency approach on the target Paper version. If a particular model or animation cannot be rendered reliably without an extra client mod or plugin, that limitation will be stated rather than hidden.

## Current status

The repository has an initial Gradle/Java plugin skeleton, plugin metadata, default config, SQLite initialization, the arkmc command and a GitHub Actions workflow. The eight species are **planned**, not implemented yet. The next engineering task is the shared foundation and then Phase 1: Fire Dragon.
