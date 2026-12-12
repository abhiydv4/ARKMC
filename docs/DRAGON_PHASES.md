# ARKMC Dragon Development Plan

ARKMC has **eight species phases** and each phase follows **12 development checkpoints**. This creates a 96-checkpoint phase roadmap. Shared engine systems are developed once and reused; they are not a ninth phase.

## The 12 checkpoints in every phase
1. Design lock: silhouette, proportions, palette, textures, animations, sounds and effects.
2. Entity and AI: entity foundation, movement, targeting, aggression, territory, patrol, idle, sleep, retreat, nest defense and combat patterns.
3. Stats and combat: levels, health, armor, damage, reach, cooldowns, movement, flight, stamina, torpor and scaling.
4. Abilities: controls, range, damage/effects, cooldowns, costs, friendly fire, visuals, sound and counterplay.
5. Egg and hatching: unique egg, pickup, incubation, temperature, progress, hatchling and anti-duplication.
6. Nest and world spawning: biome/terrain, spawn weight, caps, spacing, safe locations, nest count, guard radius, respawn and chunk behaviour.
7. Taming and ownership: knockout, torpor, food, progress, interruptions, inventory safety, naming and permissions.
8. Death, loot and crafting: exactly-once drops, rare materials, ownership rules, armor, weapons, recipes and repairs.
9. Player interaction: inspection, spyglass, menus, follow/stay/guard, riding, passenger safety and controls.
10. Performance and exploits: entity caps, AI throttling, cooldown validation, anti-duplication, anti-farming and cleanup.
11. Persistence and recovery: dragon, nest, egg, inventory, taming and respawn data in SQLite; restart/crash recovery.
12. Tests and phase gate: unit/integration tests, CI, Paper gameplay test and cross-phase regression.

## Eight species phases
| Phase | Dragon | Signature gameplay concept |
|---|---|---|
| 1 | Fire Dragon | Fire breath, fireball and burn aura |
| 2 | Ice Dragon | Frost breath and freeze |
| 3 | Poison Dragon | Poison breath and toxic cloud |
| 4 | Lightning Dragon | Lightning strike and speed burst |
| 5 | Earth Dragon | Earth slam and rock shield |
| 6 | Shadow Dragon | Shadow strike and temporary invisibility |
| 7 | Light Dragon | Healing aura and holy attack |
| 8 | Ancient Dragon | Void blast and teleport |

These are starting concepts, not final art or balance specifications. Each phase gets its own complete species specification.

## Shared foundation
The shared framework is built once and reused: species registry, stable identity, stats/config, spawn controller, AI/ability interfaces, egg/nest/hatching, taming/ownership, loot/recipes/equipment, SQLite persistence, resource-pack versioning and CI fixtures. This is not a ninth phase.

## Phase completion gate
A phase is complete only when its gameplay loop works, state survives restarts and chunk unload/reload, performance/exploit checks pass, automated tests and GitHub Actions pass, Paper 26.2 gameplay is validated, and all earlier dragons pass regression tests.

The mandatory cross-phase audit is documented in docs/PHASE_END_AUDIT.md. Green CI alone is not phase sign-off.

## Visual-model constraint
A resource pack alone does not guarantee arbitrary animated 3D entity models on every vanilla client. The rendering path must be proven on an unmodified vanilla 26.2 client before custom model support is claimed.

## Current status
Shared registry, identity, stats model, SQLite dragon identity persistence and exactly-once death claims are implemented. Phase 1 Fire Dragon is in progress: stats, prototype spawn adapter, deterministic spawn policy, scheduled scanner, nest persistence and conservative manual physical nest generation are implemented. Fire Dragon egg identity and SQLite lifecycle persistence are implemented and tested, but physical egg interaction, inventory-safe pickup/placement, real-time incubation and hatching are not complete. Nest protection, scanner-to-nest integration and the remaining Fire Dragon gameplay are also pending. See docs/dragons/PHASE-01-FIRE.md for the detailed checklist.
