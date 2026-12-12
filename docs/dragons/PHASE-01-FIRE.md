# Phase 1 Specification: Fire Dragon

Status: **In progress.** Stat scaling, deterministic spawn policy, scheduled scanner, SQLite nest persistence and a conservative manual physical nest generator are implemented with automated tests. Natural spawning remains disabled pending egg lifecycle, real nest-distance integration and replacement of the vanilla placeholder.

## Implementation progress
- [x] Level 1-50 stat calculation and configurable baseline stats.
- [x] Stat tests for levels, bounds and config overrides.
- [x] Temporary Ender Dragon entity adapter and admin spawn command; this is not the final Fire Dragon.
- [x] Deterministic spawn policy and tests for biome, safety, population, distance, nest spacing and day/night chance.
- [x] Scheduled scanner checks only already-loaded chunks and uses safe-space/population checks.
- [x] Scanner is gated by global natural-spawn, Fire Dragon spawn and nest-system-ready switches. All are disabled/not-ready by default.
- [x] FireDragonNest record validates IDs, finite coordinates and positive protection radius.
- [x] SQLite schema version 2 stores nest ID, world UUID, coordinates, protection radius, optional egg UUID and creation time.
- [x] FireDragonNestRepository supports transactional create-if-spaced, lookup, list, nearest-distance, per-world count and deletion.
- [x] Automated tests cover persistence, egg identity, spacing, world isolation, deletion and invalid input.
- [x] Disabled-by-default nest configuration added.
- [x] Deterministic 13-block nest blueprint within a 5x5 footprint.
- [x] Manual nest generator validates loaded chunks, world border, natural surface blocks, terrain slope, nest spacing and per-world cap.
- [x] Generator saves the nest record after block placement and restores original block states if placement or persistence fails.
- [x] Blueprint and natural-surface policy unit tests.
- [ ] Unique egg creation, storage, pickup and anti-duplication.
- [ ] Connect real nest-distance query to spawn scanner.
- [ ] Replace Ender Dragon placeholder with final Fire Dragon entity/model.
- [ ] Live Paper 26.2 spawn/nest validation.
- [ ] AI, combat abilities, incubation/hatching, taming, loot, crafting, riding and inspection.

## Nest generation implementation

The admin test command is `/arkmc nest fire`. It is disabled unless `species.fire.nests.enabled: true`. The generator creates a 13-block scorched-stone pattern (blackstone/basalt ring and magma-block center) in a 5x5 footprint. It does not place fire or lava.

Before changing blocks, it checks:
1. The target world exists and the full footprint is already in loaded chunks.
2. Every target location is inside the world border.
3. The surface consists only of an allowlist of natural terrain materials, with no tile entities.
4. The footprint has no more than two blocks of surface-height variation.
5. The per-world nest cap and configured minimum spacing are respected.

Original block states are retained until SQLite confirms the nest record. If placement or persistence fails, those states are restored. This avoids intentionally replacing player-built blocks, but it is not a substitute for integration with third-party land-claim plugins. The stored protection radius is not yet an active block-protection system.

Natural spawning and automatic nest generation remain disabled. Eggs, egg interaction, nest protection and scanner distance integration are not implemented yet.

## Remaining nest tasks
1. Create and persist a unique egg entity/item identity.
2. Add egg pickup, placement, incubation and anti-duplication.
3. Connect the repository's nearest-distance query to spawn eligibility.
4. Add live Paper 26.2 validation and restart/chunk-unload tests.

The remainder of this document retains the Fire Dragon design targets, stats, abilities, AI, taming, loot, equipment, riding and acceptance criteria. None of those are considered implemented unless explicitly checked above and supported by tests.
