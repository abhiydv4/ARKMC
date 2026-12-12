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
- [x] Unique Fire Dragon Egg item with PDC UUID identity.
- [x] Admin test command `/arkmc egg give <nest-uuid>` issues a nest's one persisted egg.
- [x] Right-click placement into a Dragon Egg block and tracked-block pickup with database compare-and-set.
- [x] Exact world/block-coordinate lookup and vanilla egg-teleport prevention.
- [x] Explosion handling claims egg destruction in SQLite before allowing the explosion to remove the tracked block; storage failures preserve the egg block.
- [x] Startup reconciliation checks tracked eggs only in already-loaded chunks and marks missing placed eggs DESTROYED without force-loading chunks.
- [x] Repository tests cover recovery listing and one-time destruction claims.
- [ ] Full crash-safe inventory/world reconciliation, pending-operation recovery and live Paper event validation.
- [x] Scheduled real-time egg incubation with configurable 20-minute warm-time requirement.
- [x] Nether warmth and nearby overworld heat-source checks; cold conditions pause rather than reset progress.
- [x] Incubation progress persists in SQLite and heat scans avoid unloaded chunks.
- [x] Hatch claim outbox: a fully incubated egg is atomically consumed and one PENDING hatchling record is saved in SQLite.
- [x] Small ArmorStand + Dragon Head hatchling visual prototype, tagged with a stable hatchling UUID.
- [x] Pending hatch requests retry only in already-loaded chunks; existing tagged entities are detected before retry to avoid duplicate spawning after a crash.
- [x] Automated repository tests for exactly-once egg consumption, incomplete-egg rejection and one-time spawn completion.
- [ ] Final living dragon hatchling model, movement/AI, ownership, and live Paper restart validation.
- [x] Connect the natural spawn scanner to SQLite's nearest-nest query; a database error skips the candidate instead of bypassing spacing.
- [x] Enforce saved nest protection radius for block breaking/placing, explosions and piston movement; admin bypass and fail-closed database errors.
- [x] Add and unit-test the Fire Dragon nest-defense response policy: ignore beyond 24 blocks, warn within 24, defend within 12, and treat intruders within 5 blocks as an immediate egg threat.
- [x] Add pure Fire Dragon threat assessment decisions for same-world, wild/conscious, owner/trusted, line-of-sight, health-retreat and egg-critical checks; this remains decision logic only.
- [x] Add a scheduled Fire Dragon runtime controller that finds tagged prototype entities in already-loaded worlds and synchronizes their position, health and max-health to SQLite every 5 seconds; it does not enable vanilla Ender Dragon AI or perform combat.
- [x] Connect the policy to a scheduled player-proximity monitor: it detects wild Fire Dragon prototypes near saved nests and sends escalating, cooldown-limited territory warnings to nearby players.

- [x] Add a close-range nest-combat prototype: wild tagged Fire Dragons with a saved nest nearby can strike visible intruders within configured range, with damage and per-dragon/player cooldown settings. It does not navigate or fly; the target must already be near the prototype.
- [ ] Connect defense responses to actual dragon movement, targeting and combat. The current Ender Dragon placeholder intentionally has AI disabled, so the monitor does not make it attack.
- [ ] Final Fire Dragon entity/model and vanilla-client validation.
- [ ] Connect defense responses to a real Fire Dragon AI/entity adapter with safe owner/trusted-player exclusions.
- [x] Fire immunity for tagged Fire Dragon prototypes against fire, fire tick, lava and hot-floor damage.
- [x] Exactly-once death claim before loot generation; duplicate death processing suppresses extra drops.
- [x] Wild Fire Dragon loot policy: 4–8 Fire Scales, 1–3 Fire Claws, 0–2 Burning Fangs and configurable 8% base Fire Heart chance.
- [x] Tamed dragons drop nothing by default; loot and tamed-drop behavior are configurable.
- [x] Fire Breath, Fireball and Ember Roar prototype activation with configured range/cooldowns and target effects; living dragon AI and live gameplay balance remain pending.
- [x] Fire Dragon knockout, persistent torpor decay, configured food-based taming progress and owner assignment prototype; naming and living AI remain pending.
- [ ] Crafting, riding and inspection.
- [ ] Full phase-end audit and Paper 26.2 gameplay validation.

The Ender Dragon remains a temporary test placeholder with AI disabled. A scheduled monitor now warns players near a wild prototype's saved nest, with a 10-second per-player/per-nest cooldown. This is warning behavior only, not dragon movement or combat. A separate tested, Bukkit-independent threat-assessment policy now defines safe candidate filtering, warning-only decisions, nest defense, low-health retreat, and egg-critical priority. It still does not execute movement or damage. Natural spawning and automatic nest generation remain disabled. Physical nests can currently be generated manually by an admin after enabling `species.fire.nests.enabled`.

## Fire Dragon nest persistence and physical generation
- SQLite schema version 5 stores dragon taming torpor/progress in addition to nest UUID, world UUID, center coordinates, protection radius, optional egg UUID and creation time, plus a unique Fire Dragon egg row per nest with lifecycle state and incubation progress.
- The repository supports transactional create-if-spaced, lookup, list, nearest-distance, per-world count and deletion.
- The generator builds a 13-block scorched-stone footprint inside a 5x5 area using blackstone, basalt and a magma-block center.
- It checks that every target chunk is already loaded, the world border contains the placement, the terrain is sufficiently level, and every replaced surface block belongs to a conservative natural-terrain allowlist. Player-built blocks, tile entities, liquids and hazards are rejected.
- Original block states are retained in memory. If placement or SQLite persistence fails, the generator restores the original blocks.
- Admin test command: `/arkmc nest fire`. Enable `species.fire.nests.enabled: true` before use. The command is intentionally not an automatic world-generation feature. Issue the nest's unique egg with `/arkmc egg give <nest-uuid>`; right-click a block to place it, then break the tracked egg block to collect it.
- This does not integrate third-party claim plugins. The conservative natural-block check is a basic no-overwrite safeguard, not a claim-protection guarantee. Nest protection is now enforced for ordinary block breaking/placing, block/entity explosions and piston movement. Players with `arkmc.admin` bypass it. If SQLite cannot verify protection, the action is blocked. This listener currently reads saved nests on each relevant event, so a spatial cache may be warranted for servers with many nests.
- A PDC-tagged physical egg item, admin issuance command, placement/pickup event handling and exact-location lookup are implemented. SQLite compare-and-set transitions make duplicate copies of an item unable to create multiple active eggs. Loaded-chunk missing-block reconciliation and explosion destruction handling are implemented. Full crash-safe inventory/world reconciliation is still pending because a process crash between a database transition and a Bukkit inventory/block mutation can leave an egg needing administrative recovery. Real-time incubation is implemented: Nether eggs are warm by default; in other environments an egg needs a nearby heat source within the configured radius. Cold conditions pause progress. The default 20 minutes counts only warm time, and progress is saved to SQLite. Incubating eggs remain collectible and retain progress when relocated. At 100%, a transactional hatch service consumes the egg and writes a PENDING hatchling spawn request in SQLite. The current visible hatchling is a small ArmorStand wearing a Dragon Head, clearly named as a prototype. It carries a stable hatchling UUID in its PersistentDataContainer. Pending requests retry only when the target chunk is already loaded; a chunk scan finds an already-spawned tagged hatchling before retrying, which closes the common crash window between entity spawn and database completion. Automated repository tests cover exactly-once consumption and spawn completion. This is not yet a living dragon with movement, AI, ownership, or a custom model, and it still needs live Paper 26.2 restart testing. The scanner now queries the nearest saved nest in the same world for each candidate and applies the configured minimum spacing. If the database query fails, that candidate is skipped rather than spawning without the spacing check.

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


## Fire Dragon damage and death handling

Tagged Fire Dragon prototype entities ignore fire, fire-tick, lava and hot-floor damage. On death, the listener clears vanilla drops and experience, reads the saved identity, then atomically claims the death in SQLite before rolling loot. This prevents duplicate loot if a death callback is repeated. Wild dragons can drop 4–8 Fire Scales, 1–3 Fire Claws, 0–2 Burning Fangs and a Fire Heart at the configured chance (default 8%). Tamed dragons drop nothing by default. If the database cannot safely claim death, all drops are suppressed and an error is logged. Loot currently uses vanilla item materials with custom display names; custom item models and live Paper gameplay tests remain pending.


## Close-range Fire Dragon nest combat prototype

A scheduled controller checks wild, tagged Fire Dragon prototype entities near persisted nests. It considers players inside the nest's warning/defense zones, excludes the saved owner, requires line of sight, applies the existing threat-assessment policy and strikes only when the player is also within the configured distance of the dragon. Defaults are 5 blocks, 6 damage and a 60-tick cooldown per dragon/player pair. The controller runs on the main thread and stops/restarts with plugin lifecycle and reload. It does not pathfind, fly, pursue targets or provide full dragon AI; players must approach the stationary prototype. Trusted-player persistence and live Paper gameplay validation remain pending.


## Fire Dragon ability prototype

A scheduled controller now connects three configured abilities to wild tagged Fire Dragon prototypes guarding persisted nests. Fire Breath checks a forward cone and range, renders flame/smoke particles, deals direct damage and briefly ignites the target. Fireball launches a non-explosive SmallFireball projectile toward a visible target. Ember Roar damages and knocks back visible players in its radius with flame/smoke effects. Each ability has an independent per-dragon cooldown; ranges, damage and cooldowns are configurable. The controller only scans already-loaded world entities and runs on the main thread. It does not provide dragon navigation, pursuit or flight. The current Ender Dragon placeholder must already be facing/near the player for abilities to trigger. Fireball projectile damage follows Paper's projectile behavior and requires live server balancing. Natural spawning remains disabled.


## Fire Dragon taming prototype

SQLite schema v5 stores torpor and taming progress per dragon. Wild Fire Dragon prototypes can be knocked unconscious when a non-lethal hit would take health to or below the configured knockout percentage (default 20%). The knockout event is cancelled, health is set to the threshold, AI is disabled, and the dragon identity is persisted as UNCONSCIOUS. Torpor starts from the configured Fire Dragon torpor stat and decays once per second by the configured rate. At zero torpor the dragon wakes and returns to WILD. Right-clicking an unconscious prototype while holding the configured food item (default COOKED_BEEF) consumes one item and adds configured taming progress. At 100%, the player becomes owner, the identity changes to TAMED/FOLLOW, and the dragon receives a tamed prototype label. Rules and repository persistence have automated tests. Limitations: this is a prototype feeding interaction, not a custom Ember Meat item; there is no naming prompt, owner command UI, trusted-player system, actual following AI, offline torpor simulation, or live Paper validation yet.


Latest verification: Java 25 Gradle build and automated tests pass for the current Fire Dragon taming implementation. This does not replace a live Paper 26.2 server test; the Ender Dragon remains a temporary placeholder.
