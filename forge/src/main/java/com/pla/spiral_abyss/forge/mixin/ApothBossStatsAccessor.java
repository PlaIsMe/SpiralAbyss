package com.pla.spiral_abyss.forge.mixin;

import dev.shadowsoffire.apotheosis.adventure.boss.BossStats;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Pseudo
@Mixin(targets = "dev.shadowsoffire.apotheosis.adventure.boss.ApothBoss", remap = false)
public interface ApothBossStatsAccessor {
    @Accessor("stats")
    Map<LootRarity, BossStats> spiralAbyss$stats();
}
