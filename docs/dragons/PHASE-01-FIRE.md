# Phase 1 Specification: Fire Dragon

Status: **In progress.** Stat scaling, deterministic spawn policy, scheduled scanner and SQLite nest persistence foundation are implemented with automated tests. Natural spawning remains disabled pending physical nest generation, egg lifecycle, real nest-distance integration and replacement of the vanilla placeholder.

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
- [ ] Physical nest structure generation and safe placement.
- [ ] Unique egg creation, storage, pickup and anti-duplication.
- [ ] Connect real nest-distance query to spawn scanner.
- [ ] Replace Ender Dragon placeholder with final Fire Dragon entity/model.
- [ ] Live Paper 26.2 spawn/nest validation.
- [ ] AI, combat abilities, incubation/hatching, taming, loot, crafting, riding and inspection.

## Nest and spawning implementation status

The nest persistence foundation is implemented. SQLite schema version 2 adds the fire_dragon_nests table and a world index. Each record stores a stable nest ID, world UUID, location, protection radius and optional egg ID. The repository supports transactional creation only when no nest in the same world is closer than the configured minimum spacing, as well as lookup, listing, nearest-distance queries, per-world counts and deletion.

Starting configuration: maximum 8 nests per world, 256-block minimum spacing and 24-block protection radius. Nest configuration remains disabled by default.

This does not yet generate physical blocks or eggs. It does not yet protect a nest in the world or feed real nest distances into the natural spawn scanner. Keep all natural-spawn gates disabled.

Next nest tasks:
1. Select a safe surface without damaging player builds.
2. Generate the scorched nest structure and persist its record only after successful placement.
3. Roll back/clean up placed blocks if database persistence fails.
4. Generate a unique egg ID and persist it with the nest.
5. Add nest/egg interaction and anti-duplication.
6. Connect nearest-distance lookup to spawn eligibility.

The remainder of this document retains the Fire Dragon design targets, stats, abilities, AI, taming, loot, equipment, riding and acceptance criteria. None of those are considered implemented unless explicitly checked above and supported by tests.
