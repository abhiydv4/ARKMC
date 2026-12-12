# ARKMC

ARKMC is a dragon-focused survival plugin for Paper servers. The project is being built in eight species phases, with shared systems reused across all dragons.

## Target platform
- Paper API: 26.2
- Java: 25
- Gradle build
- SQLite persistence
- GitHub Actions CI

## Eight dragon phases
1. Fire Dragon
2. Ice Dragon
3. Poison Dragon
4. Lightning Dragon
5. Earth Dragon
6. Shadow Dragon
7. Light Dragon
8. Ancient Dragon

## Development structure
Each phase follows 12 checkpoints: design, entity/AI, stats/combat, abilities, eggs/hatching, nests/spawning, taming/ownership, loot/crafting, player interaction, performance/anti-exploit, persistence/recovery, and testing/phase audit. That is 8 x 12 = 96 phase-level checkpoints. It is a roadmap, not a count of completed tasks. Shared systems are built once and reused.

## Shared engine foundation
- [x] Stable IDs and registry for all eight dragon species.
- [x] Shared dragon behavior and tame-state definitions.
- [x] Validated dragon identity and common stat model.
- [x] SQLite identity persistence and atomic exactly-once death/loot claims.
- [x] Protection against old snapshots resurrecting dead dragons.
- [x] /arkmc info and admin-only /arkmc reload.
- [x] Automated tests for registry, identity, persistence and death-claim idempotency.

## Phase 1: Fire Dragon (in progress)
- [x] Level 1-50 stat scaling and configurable baseline values.
- [x] Automated stat tests.
- [x] Temporary native Ender Dragon entity adapter and admin test spawn command.
- [x] Deterministic spawn eligibility policy and tests.
- [x] Scheduled loaded-chunk-only spawn scanner and safety checks.
- [x] Scanner lifecycle integration and three independent natural-spawn safety gates.
- [x] Fire Dragon nest data model and SQLite persistence repository.
- [x] Nest ID, world, coordinates, protection radius and optional egg ID persistence.
- [x] Transactional minimum-spacing check during nest insertion.
- [x] Nest lookup, list, nearest-distance, per-world count and delete operations.
- [x] Nest persistence, spacing, world-isolation, deletion and validation tests.
- [x] Deterministic 5x5 scorched-stone nest blueprint and natural-terrain placement policy.
- [x] Physical nest generator with loaded-chunk, world-border, terrain, spacing and per-world-limit checks.
- [x] SQLite save after placement with original-block rollback on failure.
- [x] Blueprint and natural-surface policy tests.
- [x] Unique egg UUID/state model and SQLite egg table with one-egg-per-nest constraint.
- [x] Transactional egg creation linked to its nest and compare-and-set lifecycle transitions.
- [x] Repository tests for duplicate creation/pickup, placement transitions, monotonic incubation progress and one-time hatch claim.
- [ ] Physical egg item/block interaction, inventory-safe pickup/drop and event-level anti-duplication.
- [ ] Real-time incubation, temperature rules and hatchling creation.
- [ ] Connect real nest-distance lookup to the natural spawn scanner.
- [ ] Final Fire Dragon entity/model and vanilla-client validation.
- [ ] Fire Dragon AI, abilities, taming, loot, crafting, riding and inspection.
- [ ] Full phase-end audit and Paper 26.2 gameplay validation.

The Ender Dragon remains a temporary test placeholder. Natural spawning and automatic nest generation remain disabled. Physical nests can currently be generated manually by an admin after enabling `species.fire.nests.enabled`.

## Fire Dragon nest persistence and physical generation
- SQLite schema version 3 stores nest UUID, world UUID, center coordinates, protection radius, optional egg UUID and creation time, plus a unique Fire Dragon egg row per nest with lifecycle state and incubation progress.
- The repository supports transactional create-if-spaced, lookup, list, nearest-distance, per-world count and deletion.
- The generator builds a 13-block scorched-stone footprint inside a 5x5 area using blackstone, basalt and a magma-block center.
- It checks that every target chunk is already loaded, the world border contains the placement, the terrain is sufficiently level, and every replaced surface block belongs to a conservative natural-terrain allowlist. Player-built blocks, tile entities, liquids and hazards are rejected.
- Original block states are retained in memory. If placement or SQLite persistence fails, the generator restores the original blocks.
- Admin test command: `/arkmc nest fire`. Enable `species.fire.nests.enabled: true` before use. The command is intentionally not an automatic world-generation feature.
- This does not integrate third-party claim plugins. The conservative natural-block check is a basic no-overwrite safeguard, not a claim-protection guarantee. Nest protection radius is metadata only until protection events are implemented.
- Egg identity and lifecycle persistence are implemented, but there is not yet a physical egg item/block, inventory event handling, real-time incubation or hatchling entity. The scanner still does not use the repository's nearest-nest query.

## Current Phase 1 checkpoint count
- 12 checkpoints are defined for each species phase.
- Checkpoint 1 (design lock) is complete.
- 11 checkpoints remain open; several have partial foundations, but are not counted complete until their full acceptance criteria and gameplay validation pass.

## Build and test
With Gradle 9.2.1 and Java 25:
    gradle clean test build

Paper API is compileOnly for plugin runtime and separately testImplementation for Bukkit classes used by unit tests.

## Documentation
- Eight-phase roadmap: docs/DRAGON_PHASES.md
- Mandatory phase-end audit: docs/PHASE_END_AUDIT.md
- Fire Dragon specification: docs/dragons/PHASE-01-FIRE.md
- Resource-pack asset registry: docs/resource-pack/ASSET_REGISTRY.md

A passing automated build proves compilation and automated tests only. Each phase also requires live Paper-server validation and regression testing.
