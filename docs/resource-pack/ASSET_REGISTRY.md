# ARKMC Resource Pack Asset Registry

This is the canonical record for every custom visual/audio asset planned for ARKMC. Update it during each dragon phase, at the same time as gameplay implementation. The final pack will be assembled from this registry and the committed source assets.

## Pack strategy

- Target client: vanilla Minecraft client matching the Paper 26.2 server.
- No client-side mod or paid model service is assumed.
- Prefer vanilla resource-pack features and custom model/item definitions supported by the target client.
- For custom animated entities, first validate the exact rendering route on an unmodified client. A server plugin cannot make an unsupported model format render by itself.
- Keep source assets, exported assets, and metadata separate.
- Do not commit third-party assets unless their license permits redistribution; record source URL, author, license, attribution and modifications.

## Naming and folder convention

Use stable lowercase identifiers. Never rename an identifier after it is referenced by code without a migration.

```
resource-pack/
  README.md
  pack.mcmeta
  assets/
    arkmc/
      models/
      textures/
        entity/
        item/
        block/
        gui/
      sounds/
      particles/
      animations/
      manifests/
```

The exact vanilla override/model routing will be finalized only after a 26.2 client compatibility test.

## Per-dragon asset checklist

For every species record:
- Entity model: body, head, jaw, neck, torso, legs, claws, tail, wings, horns, spikes.
- Texture maps: base color, emissive/glow mask where supported, optional overlays.
- Animation clips: idle, blink, breathe, walk, run, takeoff, fly, land, attack, ability cast, hurt, sleep, unconscious, death, tame/interaction.
- Egg: inventory icon, placed appearance, emissive details, cracked stages, hatch effect.
- Nest: block palette, nest model/structure pieces, ambient particles.
- Audio: idle, alert, roar, hurt, attack, wing flap, footsteps, ability, death, hatch.
- Drops: icon/texture/model for each material.
- Equipment: four armor pieces, sword/weapon, icons, models, trim/effect details.
- UI: species icon, level/health/torpor/taming indicators where applicable.
- Technical metadata: identifier, source file, export file, texture dimensions, model format, animation format, client requirements, test status.

## Species registry

| Species ID | Model ID | Main palette | Egg ID | Nest ID | Armor set ID | Weapon ID | Status |
|---|---|---|---|---|---|---|---|
| fire | arkmc:fire_dragon | ember red, obsidian black, molten orange | arkmc:fire_egg | arkmc:fire_nest | arkmc:fire_dragon_armor | arkmc:fire_fang_blade | Planned |
| ice | arkmc:ice_dragon | glacier blue, frost white, cyan | arkmc:ice_egg | arkmc:ice_nest | arkmc:ice_dragon_armor | arkmc:frostbite_blade | Planned |
| poison | arkmc:poison_dragon | deep green, toxic lime, dark jade | arkmc:poison_egg | arkmc:poison_nest | arkmc:venom_dragon_armor | arkmc:venom_stinger | Planned |
| lightning | arkmc:lightning_dragon | storm gold, electric yellow, charcoal | arkmc:lightning_egg | arkmc:lightning_nest | arkmc:storm_dragon_armor | arkmc:thunder_edge | Planned |
| earth | arkmc:earth_dragon | basalt, bronze, moss green | arkmc:earth_egg | arkmc:earth_nest | arkmc:stoneguard_armor | arkmc:tectonic_maul | Planned |
| shadow | arkmc:shadow_dragon | midnight violet, black, amethyst | arkmc:shadow_egg | arkmc:shadow_nest | arkmc:nightstalker_armor | arkmc:umbra_blade | Planned |
| light | arkmc:light_dragon | pearl white, radiant gold, pale blue | arkmc:light_egg | arkmc:light_nest | arkmc:celestial_armor | arkmc:dawnbringer | Planned |
| ancient | arkmc:ancient_dragon | ancient bronze, void purple, bone | arkmc:ancient_egg | arkmc:ancient_nest | arkmc:elder_wyrm_armor | arkmc:void_reaver | Planned |

## Phase 1: Fire Dragon asset manifest

| Asset | Stable identifier | Planned source/export path | Status |
|---|---|---|---|
| Main model | arkmc:fire_dragon | models/entity/fire_dragon.* | Specifying |
| Base texture | arkmc:textures/entity/fire_dragon | textures/entity/fire_dragon.png | Specifying |
| Emissive mask | arkmc:textures/entity/fire_dragon_emissive | textures/entity/fire_dragon_emissive.png | Specifying |
| Egg | arkmc:fire_egg | models/item/fire_egg.*; textures/item/fire_egg.png | Specifying |
| Nest | arkmc:fire_nest | block/model + structure manifest | Specifying |
| Scale drop | arkmc:fire_scale | textures/item/fire_scale.png | Specifying |
| Claw drop | arkmc:fire_claw | textures/item/fire_claw.png | Specifying |
| Fang drop | arkmc:burning_fang | textures/item/burning_fang.png | Specifying |
| Heart drop | arkmc:fire_heart | textures/item/fire_heart.png | Specifying |
| Armor | arkmc:fire_dragon_armor | four equipment icons/models | Specifying |
| Weapon | arkmc:fire_fang_blade | textures/item/fire_fang_blade.png | Specifying |
| Sounds | arkmc:fire_dragon.* | sounds + sounds.json | Specifying |
| Animations | arkmc:fire_dragon.* | animations/fire_dragon.* | Specifying |

## Licensing and provenance

For every imported or adapted asset, add:
- Original asset title and creator.
- Exact source URL.
- License name and license URL.
- Whether commercial use and modification are allowed.
- Required attribution text.
- Local changes made for ARKMC.

Original ARKMC-created assets should be marked `Original ARKMC`. Do not silently copy assets from other Minecraft plugins, mods, games or model sites.

## Validation gate

The resource pack is not marked complete until:
1. It passes pack format/client loading checks for the target client.
2. Every referenced model, texture and sound exists.
3. All item identifiers match plugin item definitions.
4. No missing-texture or missing-model errors appear in client logs.
5. The entity rendering route and animations are visibly verified in an unmodified vanilla client.
