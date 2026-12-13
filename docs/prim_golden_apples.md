# PRIM historical golden apples

Selection boundary: Java Edition versions released before **release 1.9**, including
historical snapshots. Selection favors sustained survival/combat recovery, not
an invented union of different versions' effects. There is no single mathematical
"strongest" across instant healing, regeneration, absorption and food value.

## Ordinary apple: release 1.8.9

- Nutrition 4, saturation modifier 1.2, always edible; rare, without glint.
- Regeneration II for 100 ticks and Absorption I for 2400 ticks (two hearts).
- Uses native 1.21.1 effects; the ordinary apple does not periodically refill absorption.
- The previously selected 1.0 effects are no longer used by this item. The separate
  legacy effect registration is retained so existing saves can still load it.

Primary evidence: Mojang official 1.8.9 client SHA-1
`3870888a6c3d349d3771a3e9d16c9bf5e076b908` in
`build/tmp/golden-apple-reference/1.8.9.jar`: `zw` and `zt.c`.

## Enchanted apple: snapshot 13w25a

- Nutrition 4, saturation modifier 1.2, always edible, epic rarity and glint.
- Regeneration V: 600 ticks; Resistance I: 6000 ticks; Fire Resistance I: 6000 ticks.
- Absorption I: 2400 ticks, initially 4 HP (2 hearts).
- The snapshot refills these absorption hearts every 600 ticks, even after all
  have been used. It does not grant modern Absorption IV or stack hearts without bound.
- Uses independent `relict:classic_absorption`; attribute removal and milk use
  the normal modern effect lifecycle. No changes to vanilla absorption.

Primary evidence: Mojang official 13w25a client, SHA-1
`b397e5bcf74858ce8f527c62c973087a0ea518a8`, downloaded via the official version
manifest into `build/tmp/golden-apple-reference/13w25a.jar` (not shipped).
`xr.c` defines all four effects and durations; `oa` re-applies the effect modifiers
at remaining-duration multiples of 600; `na` removes/adds 4 absorption HP.
The same behavior is recorded by Mojang issue **MC-18250**:
<https://bugs.mojang.com/browse/MC-18250>.

The official 1.8.9 client (SHA-1 `3870888a6c3d349d3771a3e9d16c9bf5e076b908`)
has the same four effect values in `zt.c`, but lacks this historical replenishment
advantage. We therefore select 13w25a rather than claiming 1.8.9 is the absolute
maximum while silently excluding snapshots.

## Deliberate modern adaptations

Existing independent item IDs, textures and recipes are preserved. Ordinary apple
still costs 8 PRIM gold ingots, and enchanted apple costs 8 PRIM gold blocks, each
around a normal apple. This keeps mod-owned ingredients separate from vanilla
recipes and matches the historical arrangement while using PRIM materials.
