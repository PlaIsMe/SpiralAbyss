# Savage Ender Dragon health fix

The supplied Forge and Fabric sources both declare Savage Ender Dragon 5.1 for Minecraft 1.20.1 (`dragonfight`). Forge's `EventHandler.onEnterWorld` changes every dragon's base health during entity insertion, including outside the End. Spiral Abyss previously calculated its health multiplier before that callback, so the callback inflated the final HP. For example, floor 5's solo target 1000 divided by vanilla base 200 gives a multiplier of 5; a later base of 700 produces the reported 3500 HP. The upstream default base is 500; the user's actual Savage configuration was not inspected.

`WaveSpawner` now applies normal/Endless scaling once, immediately after successful `ServerLevel.addFreshEntity`, before any entity tick. Native join callbacks finish first, then Abyss calculates its target from the initialized attributes. Both loaders share this fix. Fabric's supplied source only changes base health inside its End-specific fight manager, so it does not contain the Forge join bug.

Bundled solo targets remain 1000 HP on floor 5 and 1500 on floor 6, multiplied by the captured party scale. Datapack overrides, relative scaling, Endless formulas and `SkipRaisingHealth` remain supported. The change affects new wave spawns; start a new attempt after updating. Native End encounters do not use this spawner. This fix does not claim complete Savage mechanics support inside Abyss or handle arbitrary later attribute rewrites.

## Cherry-pick to 1.21.1 NeoForge/Fabric

The inspected local `1.21.1` branch has the same affected block in `common/src/main/java/com/pla/spiral_abyss/encounter/WaveSpawner.java`.

- Keep ownership tags, dragon preparation, equipment, placement, target and puzzle preparation before insertion.
- Move both `WaveScaling.apply` and `applyEndless` immediately after successful `addFreshEntity`, before `WaveAllies.add`. Remove their original calls; do not apply scaling twice or move it into a loader event listener.
- Retain the destination branch's `WaveScaling` implementation, attribute Holder/ResourceLocation APIs, Java 21 configuration and NeoForge dependencies. This ordering fix requires no attribute API conversion or optional-mod imports.
- Preserve unrelated version/property changes. Reinspect the actual 1.21.1 Savage artifact before claiming its hooks match these 1.20.1 sources.

## Validation

Both reference implementations and the shared/loader join paths were reviewed. The JDK21-launched root build passed for Forge and Fabric in 2m11s with one worker and a 1 GiB single-use daemon (Java 17 compilation remains correct for this branch). Delivered jars contain the corrected post-insertion calls, verified by disassembly, and nonempty common refmaps in `searge` / `named:intermediary`, including the max-health injection targets. No upstream reference classes or test scaffolding were packaged. `git diff --check` passed, and task-owned build processes exited.

Outputs: `SpiralAbyss-forge-1.20.1-1.0.9.jar` and `SpiralAbyss-fabric-1.20.1-1.0.9.jar` in the configured delivery directory. In-game Savage combat and multiplayer checks have not run. Follow-up live checks should cover fresh solo/party floor-5 and floor-6 dragons, an Endless boss, damage/crystal healing/death, optional-mod absence and an unchanged native End fight on each loader.
