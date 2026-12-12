# ARKMC

ARKMC is a dragon-focused survival plugin for Paper servers. The project is being built in eight species phases, with shared systems reused across all dragons.

## Target platform

- Paper API: 26.2
- Java: 25
- Build: Gradle
- Persistence: SQLite
- CI: GitHub Actions

## Dragon species

1. Fire Dragon
2. Ice Dragon
3. Poison Dragon
4. Lightning Dragon
5. Earth Dragon
6. Shadow Dragon
7. Light Dragon
8. Ancient Dragon

## Current development status

### Shared engine foundation

- [x] Stable IDs and registry for all eight dragon species.
- [x] Shared dragon behavior and tame-state definitions.
- [x] Validated dragon identity and common stat model.
- [x] SQLite identity persistence and atomic exactly-once death/loot claims.
- [x] Protection against an old save snapshot resurrecting a dragon already marked dead.
- [x] `/arkmc info` and admin-only `/arkmc reload`.
- [x] Automated tests for registry IDs, identity validation, SQLite persistence and death-claim idempotency.

### Phase 1: Fire Dragon (in progress)

- [x] Level 1-50 stat scaling model and configurable baseline values.
- [x] Unit tests for level 1, level 50, invalid levels and configuration overrides.
- [x] First server-side entity adapter using the native vanilla Ender Dragon as a temporary prototype.
- [x] Admin test command: `/arkmc spawn fire [level]` (levels 1-50); prototype identity is tagged on the entity with persistent data and saved to SQLite.
- [ ] Replace prototype presentation with the final Fire Dragon appearance after vanilla-client model validation.
- [x] Deterministic Fire Dragon spawn eligibility policy with biome whitelist, safe-location gate, world/chunk caps, player-distance window, nest-spacing gate and day/night chance weighting.
- [x] Scheduled scanner and loaded-chunk-only candidate selection wired to the eligibility policy and SQLite population counts.
- [x] Safe spawn-space check: solid non-hazardous floor, passable 5x5x4 volume, world border and loaded chunk.
- [x] Scanner lifecycle starts with the plugin, stops on disable, and restarts on `/arkmc reload`.
- [x] Three independent natural-spawn gates: global switch, Fire Dragon switch and nest-system-ready switch. All remain disabled by default.
- [ ] Real nest generation/persistence and nest-distance calculation.
- [ ] Replace prototype presentation with the final Fire Dragon entity/model before enabling natural spawning.
- [ ] Live Paper 26.2 spawn validation after nest and entity systems are ready.
- [ ] Fire Dragon AI, territory defense and combat.
- [ ] Fire Breath, Fireball and Ember Roar.
- [ ] Egg, incubation and hatching.
- [ ] Knockout, torpor, food taming, naming and ownership.
- [ ] Exactly-once Fire Dragon loot, armor, weapon and recipes.
- [ ] Mounting, flight, inspection and restart entity reconciliation.
- [ ] Full phase-end audit and live Paper 26.2 server validation.

The current Ender Dragon is explicitly a **temporary test placeholder**. Its default boss mechanics and visuals are not the completed Fire Dragon gameplay. The scheduled scanner is connected, but it cannot spawn anything unless all three config gates are enabled. Keep them disabled: nest distance is not yet backed by a nest repository, and the current entity is still a vanilla placeholder.

## Gameplay roadmap

The complete target experience includes biome-aware wild dragon spawning, guarded nests and eggs, incubation and hatching, knockout taming, owner behavior modes, riding and flight, species abilities, unique loot, equipment, crafting and inspection.

The vanilla-client visual pipeline is still being investigated. A normal resource pack does not automatically provide arbitrary animated 3D models for custom entities, so custom model support will not be claimed until tested on an unmodified vanilla client.

## Build and test

With Gradle 9.2.1 and Java 25 installed:

    gradle clean test build

Paper API is declared as `compileOnly` for the plugin runtime and separately as `testImplementation` so Bukkit configuration classes used by unit tests are present on the test compile/runtime classpaths.

### Latest CI verification

- Run `48983176018` completed successfully: Java 25 setup, Gradle setup, compilation, all tests and plugin JAR upload passed.
- The preceding dependency-classpath failure was corrected by keeping Paper API as `compileOnly` and adding it separately as `testImplementation`.

The GitHub Actions workflow runs the Java 25 build and tests, then uploads the plugin JAR as an artifact.

Expected JAR: `build/libs/ARKMC-0.1.0-SNAPSHOT.jar`

## Latest development step: scheduled Fire Dragon spawn scanner

- Added a repeating scanner task using the configured 90-second interval.
- Samples four candidate positions per online player per scan, within the configured player-distance window.
- Never force-loads a chunk. Candidate positions are considered only when their chunk is already loaded.
- Requires a safe floor, a clear 5x5x4 volume, valid world height and world-border inclusion.
- Counts active wild Fire Dragons from SQLite for world/chunk population caps.
- Applies the tested biome, distance and day/night chance policy before calling the prototype spawner.
- The scanner is started at plugin enable, stopped at plugin disable and restarted after config reload.
- Global spawning, species spawning and nest readiness are separate gates. They are disabled/not-ready by default.
- Nest-distance enforcement is still pending. The scanner passes no-nest distance only behind the nest-readiness gate, so it must remain off until a real nest registry is implemented.

This implementation is a scheduled scanner and candidate selector, not a completed natural-spawn feature. It is not yet validated on a live Paper server.

## Documentation

- [Eight-phase roadmap](docs/DRAGON_PHASES.md)
- [Mandatory phase-end audit](docs/PHASE_END_AUDIT.md)
- [Fire Dragon specification](docs/dragons/PHASE-01-FIRE.md)
- [Resource-pack asset registry](docs/resource-pack/ASSET_REGISTRY.md)
- [Resource-pack project notes](resource-pack/README.md)

## Important status note

A passing automated build proves compilation and automated tests only. It does not prove live gameplay. Each dragon phase remains incomplete until its full acceptance checklist and Paper-server tests pass.
