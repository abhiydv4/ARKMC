# Phase 1 Specification: Fire Dragon

Status: **In progress.** The stat-scaling implementation, deterministic spawn policy, and scheduled spawn scanner are implemented with automated tests for the policy. Natural spawning remains intentionally disabled pending nest lifecycle and replacement of the vanilla placeholder.

This document is the single source of truth for Phase 1. Values below are safe starting balance proposals and can be tuned through server testing. They are not claims of implemented gameplay.

## Implementation progress

- [x] Level 1-50 stat calculation implemented in `com.abhiydv.arkmc.dragon.fire.FireDragonStats`.
- [x] Level-1 baseline stats are configurable under `species.fire.stats` in `config.yml`; higher levels use the documented per-level scaling increments.
- [x] Unit tests cover level 1, level 50, out-of-range levels, config overrides and invalid config values.
- [x] First controlled entity adapter and admin spawn command implemented using a native Ender Dragon placeholder; entity identity is tagged with persistent data and saved to SQLite.
- [x] CI test classpath corrected: Paper API remains `compileOnly` for the plugin and is also declared as `testImplementation` for Bukkit classes used by tests.
- [x] GitHub Actions run `48982898621` passed compilation, tests and JAR upload.
- [x] Deterministic spawn eligibility policy and unit tests for biome, safety, population, distance, nest-spacing and day/night chance rules.
- [x] Scheduled scanner, loaded-chunk-only candidate search, safe-space checks, persisted wild population counting, and controlled prototype spawn integration implemented.
- [x] Scanner is gated by global natural-spawn, Fire Dragon spawn, and nest-system-ready config switches. All three are false/not ready by default.
- [ ] Nest generation/persistence and real nest-distance calculation.
- [ ] Replace Ender Dragon placeholder with the final Fire Dragon entity/model.
- [ ] Natural spawn validation on a live Paper 26.2 test server after nest and entity systems are ready.
- [ ] AI, combat abilities, egg/hatching, taming, loot, crafting, riding and inspection.

## 1. Identity and visual direction

- Species ID: `fire`
- Display name: Fire Dragon
- Role: aggressive territorial apex predator; strong ground fighter and aerial attacker.
- Silhouette: large muscular quadruped, long neck and tail, broad bat-like wings, swept-back crown horns, smaller cheek horns, hooked claws and layered armored scales.
- Palette: ember red primary scales, obsidian-black plates, molten orange cracks and eye glow.
- Face: predatory muzzle, visible teeth, heavy brow and bright orange eyes.
- Distinctive feature: glowing throat/chest core that brightens before a breath attack.
- Visual mood: realistic fantasy creature, intimidating and ornate, not a recolored vanilla dragon.
- Size target: clearly larger than a player, but constrained to avoid doorway/terrain grief and excessive hitbox size.

## 2. Resource-pack capture

Canonical IDs and file plan are maintained in `docs/resource-pack/ASSET_REGISTRY.md`.

Model parts: torso, chest, neck, skull, jaw, horns, cheek plates, four legs, claws, tail segments, two wings with membrane sections, dorsal spikes and glowing chest core.

Required animations:
- idle breathing and blinking
- head turn / alert
- walk and heavy run
- wing fold / unfold
- takeoff, sustained flight, glide and landing
- bite, claw swipe, tail sweep
- fire breath and fireball cast
- hurt, stagger, knockout, sleep and death
- tame/feeding interaction

Textures: high-detail scale pattern, darker armored plates, ember gradients and a separate emissive mask where supported. Avoid relying on emissive features until verified against the target vanilla client.

Egg visual: dark charcoal shell, irregular molten-orange veins, subtle ember glow, three crown-like ridges and a warm cracked-stage appearance.

Nest visual: scorched stone ring, blackened basalt-like blocks, ash, charred roots, ember clusters and a central warm ash bed. Nest must not permanently burn nearby terrain.

Audio set: low idle rumble, warning hiss, layered roar, wing beats, heavy footsteps, bite/claw impacts, fire breath, fireball launch/impact, hurt, knockout, death and hatch.

## 3. Proposed stats and level scaling

Proposed wild level range: 1-50.

| Stat | Level 1 baseline | Level 50 baseline | Notes |
|---|---:|---:|---|
| Max health | 180 HP | 670 HP | Linear +10 HP per level |
| Armor | 8 | 18 | Damage reduction uses capped formula, not raw armor points |
| Bite damage | 12 | 36.5 | +0.5 per level |
| Claw damage | 16 | 45.4 | +0.6 per level |
| Tail sweep | 20 | 49.4 | +0.6 per level; knockback |
| Fire breath | 4 HP/tick | 9 HP/tick | Short channel; capped duration |
| Ground speed | 0.25 | 0.32 | Relative movement attribute proposal |
| Flight speed | 0.30 | 0.42 | Relative movement attribute proposal |
| Stamina | 100 | 198 | +2 per level |
| Torpor capacity | 100 | 198 | +2 per level |

All combat damage must be configurable. Fire damage should respect world difficulty, armor, fire resistance and protection rules. Avoid setting blocks on fire by default; block grief is disabled.

## 4. Combat and abilities

### Passive: Ember Hide
- Fire Dragon is immune to fire and lava damage.
- It is not immune to all explosions or physical attacks.
- Nearby players receive a subtle heat warning particle/sound, not unavoidable damage.

### Ability A: Fire Breath
- Wild AI uses it at medium range when line of sight is clear.
- Player ability control: crouch + right-click while mounted (final control mapping is configurable).
- Initial range: 12 blocks; cone width: 4 blocks; channel: 2 seconds; cooldown: 10 seconds.
- Applies configurable fire damage and a brief burn effect.
- Does not damage owner, passengers or allied tamed dragons.
- No block ignition or terrain damage.

### Ability B: Fireball
- Trigger: jump + right-click while mounted (configurable).
- Initial range: projectile; cooldown: 16 seconds.
- Direct hit deals more damage than splash; splash radius 3 blocks.
- Projectile is a custom tracked plugin projectile or safe vanilla projectile representation; no destructive explosion.
- Must not duplicate damage on collision callbacks.

### Ability C: Ember Roar
- Trigger: secondary ability control; cooldown: 30 seconds.
- Short-range defensive pulse, radius 6 blocks.
- Briefly discourages or weakens hostile mobs; no long stun-lock on players.
- Visual: ember ring and heat shimmer particles.

## 5. AI and behaviour

- Territory: volcanic, badlands and selected warm biomes; nest-centered territory.
- Wild aggression: attacks players entering its threat radius, but does not pursue indefinitely.
- Nest guard: highest priority. If a player approaches the nest within 24 blocks, warn/roar; within 12 blocks, actively defend; within 5 blocks of the egg, immediate attack unless the dragon is distracted or tamed.
- Hunting: attacks selected hostile mobs for food; avoids attacking fire-immune mobs and other Fire Dragons by default.
- Combat: alternates bite/claw at close range, tail sweep against clustered targets, breath at range, and flight repositioning.
- Rest: returns to nest area, folds wings and sleeps when no threat is present.
- Retreat: if health falls below 15% and no nest/egg is threatened, may retreat to its nest rather than fight to death.
- Tamed behaviour modes: Follow, Stay, Guard, Aggressive (owner-set target rules) and Passive.
- Tamed dragons never target owner, owner party or other tamed dragons by default.
- AI decisions are throttled by distance and activity state to protect server performance.

## 6. Spawning and population limits

### Current code status

`FireDragonSpawnRules` validates biome, safe-location flag, persisted wild population caps, nearest-player distance, nest-spacing distance and day/night chance. `FireDragonSpawnManager` now runs a repeating main-thread task, checks only already-loaded chunks, samples four candidate locations per online player per cycle, requires a solid safe floor and a clear 5x5x4 block volume, reads active dragon counts from SQLite, and calls the prototype spawner only after all policy checks pass.

The scanner is deliberately inert unless all three config gates are enabled:
- `dragons.natural-spawning.enabled`
- `species.fire.spawning.enabled`
- `species.fire.spawning.nest-system-ready`

All three are false/not ready by default. Nest spacing is currently passed as unbounded because no nest repository exists yet; the nest-ready gate prevents natural spawning until real nest distance checks are implemented. The current spawned entity remains a vanilla Ender Dragon placeholder, not the final Fire Dragon. Do not enable the gates on a live server yet.

Proposed defaults, all configurable:
- Allowed biomes: `BASALT_DELTAS`, `NETHER_WASTES`, `BADLANDS`, `ERODED_BADLANDS`, `WOODED_BADLANDS`.
- Maximum wild Fire Dragons per world: 3.
- Maximum wild Fire Dragons per chunk: 1.
- Minimum nest-to-nest distance: 256 blocks (awaiting nest implementation).
- Spawn attempt interval: 90 seconds.
- Candidate distance from the nearest player: 48-96 blocks.
- Day/night chance weighting: 3.43% day and 8% night per eligible candidate.
- Candidate search does not force-load chunks.
- Safe-space selection requires a solid non-hazardous floor and a passable 5x5x4 volume.
- World border and loaded-chunk checks are applied before spawning.

## 7. Nest, egg and hatching

- Nest contains one Fire Dragon Egg by default; rare nest variant may contain two only if world cap allows.
- Adult Fire Dragon defends nest within 24-block territory.
- Egg can be picked up with an explicit interaction and inventory-capacity check; pickup alerts the guarding dragon.
- Egg item carries unique persistent identity to prevent duplication.
- Incubation proposal: warm environment (Nether or a configurable heat source), 20 real minutes by default.
- Progress pauses outside valid temperature conditions; no egg item deletion on invalid placement.
- Cracked stages at 25%, 50% and 75%; hatch animation uses particles/sounds and a hatchling spawn transaction.
- Hatching must atomically consume exactly one egg and create exactly one hatchling.

## 8. Knockout and taming

- Knockout threshold: 20% of current maximum health.
- A knockout is triggered by non-lethal damage crossing the threshold; dragon enters unconscious state instead of dying.
- Unconscious dragon cannot move or attack; torpor decays over time.
- Proposed torpor decay: 0.25 per second; species config may adjust.
- Feeding inventory accepts raw meat, cooked meat and a dedicated Ember Meat item; Ember Meat is most effective.
- Taming progress increases only when a valid food is consumed, not merely because an item sits forever in inventory.
- Taming UI shows progress, torpor and hunger; food inventory is protected from accidental item loss.
- Initial base taming time: 12 minutes with preferred food; lower effectiveness food takes longer.
- If torpor reaches zero before taming completes, dragon wakes and becomes hostile again.
- On completion, prompt owner to enter a name; sanitize length and formatting, prevent duplicate/blank names.
- Owner can choose Passive, Follow, Stay, Guard or Aggressive.
- Owner can open inventory only for their own dragon (or explicitly trusted players).

## 9. Death drops and crafting

Death must create the species loot exactly once. Proposed wild adult drops:
- Fire Scales: 4-8 common
- Dragon Claw: 1-3 common
- Burning Fang: 0-2 uncommon
- Fire Heart: 0-1 rare (base 8% chance, level-adjusted with a strict cap)

Looting enchantment may affect only configured eligible quantities, never guarantee the rare heart. Tamed dragon drops are disabled by default to prevent owner farming; configurable server policy may allow a reduced non-rare drop set.

### Equipment set
- Fire Dragon Helmet, Chestplate, Leggings, Boots.
- Set identity: `arkmc:fire_dragon_armor`.
- Theme: obsidian-black plates, ember-red scale panels, orange glowing seams.
- Set bonus (all four pieces): Fire Resistance I while equipped, with a short reactivation delay and no stacking.
- Armor durability and defense must be balanced against diamond/netherite and exposed as config values.

### Weapon
- Fire Fang Blade (`arkmc:fire_fang_blade`).
- Crafted from Fire Scales, Burning Fang, Fire Heart (rare recipe variant) and a netherite sword base.
- Bonus: small chance to apply a brief burn; internal cooldown prevents rapid repeated procs.
- Durability must be high but not infinite; repair with Fire Scales + Burning Fang.

## 10. Player inspection and riding

- Normal inspection range: 30 blocks.
- Spyglass inspection: 256 blocks by default, configurable; line of sight required.
- Nearby display includes species, level, health, torpor and wild/tamed state.
- Spyglass displays the same public stats at extended range; owner inspection may show additional taming/behaviour details.
- Tamed adult can be mounted by owner or trusted rider.
- Flight has stamina cost, takeoff/landing validation, safe passenger handling and no flight through unloaded chunks.
- Ability controls are configurable and must not conflict with normal inventory interactions.

## 11. Persistence and safety

Persist unique dragon ID, species, level, health, location, owner, custom name, behaviour, tame state, inventory, torpor, stamina, nest link and last-known state.
- Save on meaningful state changes and periodic safe checkpoints.
- Prevent duplicate spawn on chunk load.
- On death, mark entity record as dead before generating drops.
- On hatch, mark egg consumed before spawning hatchling within one transaction.
- Avoid storing Bukkit entity objects in SQLite; store stable identifiers and scalar data.

## 12. Phase 1 acceptance tests

- Spawn caps work per world and per chunk.
- Dragon appears only in allowed biome/location rules.
- Nest and egg are generated once and persist through restart.
- Dragon guards egg and attacks intruders in configured radius.
- Fire immunity and damage types behave as specified.
- All three abilities respect cooldowns, range and friendly-fire rules.
- Damage at 20% max health knocks out once; it does not kill.
- Torpor decays and taming food progresses correctly.
- Name and behaviour survive restart.
- Death loot drops once and crafting recipes work.
- Resource-pack manifest identifiers match registered plugin items.
- GitHub Actions passes compile and automated tests.
- Real Paper 26.2 gameplay test remains required before Phase 1 is marked complete.

## Open implementation constraints

The exact animated 3D entity rendering path must be proven with an unmodified vanilla 26.2 client. The plugin can implement gameplay independently of the final model, but the model/animation export format must not be claimed as complete until visually tested.
