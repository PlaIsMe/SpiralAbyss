package com.pla.spiral_abyss.forge.compat;

import com.pla.spiral_abyss.config.AbyssConfig;
import com.pla.spiral_abyss.config.ApotheosisConfig.Tier;
import com.pla.spiral_abyss.encounter.MobSpawnData;
import com.pla.spiral_abyss.encounter.WaveSpawner;
import com.pla.spiral_abyss.encounter.data.MobCategory;
import com.pla.spiral_abyss.encounter.data.MobCatalog;
import com.pla.spiral_abyss.forge.mixin.ApothBossStatsAccessor;
import com.pla.spiral_abyss.world.AbyssDimension;
import dev.shadowsoffire.apotheosis.Apotheosis;
import dev.shadowsoffire.apotheosis.adventure.AdventureConfig;
import dev.shadowsoffire.apotheosis.adventure.boss.ApothBoss;
import dev.shadowsoffire.apotheosis.adventure.boss.BossRegistry;
import dev.shadowsoffire.apotheosis.adventure.boss.BossStats;
import dev.shadowsoffire.apotheosis.adventure.compat.GameStagesCompat;
import dev.shadowsoffire.apotheosis.adventure.loot.LootCategory;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.util.NameHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;

import java.util.Arrays;

/** Applies native invader stats to an existing wave mob without replacing its AI, weapon role or encounter identity. */
public final class ApothicInvaders {
    private ApothicInvaders() {}

    public static void apply(Mob mob, ServerPlayer target, MobCategory category, int floor) {
        var data = mob.getPersistentData();
        if (!Apotheosis.enableAdventure || !mob.level().dimension().equals(AbyssDimension.LEVEL)
                || !data.hasUUID(WaveSpawner.RUN_TAG) || data.getBoolean("apoth.boss") || data.contains("apoth.miniboss")) return;
        var random = mob.getRandom();
        var mobId = EntityType.getKey(mob.getType());
        if (category == null) category = MobCatalog.categoryForExplicitMob(mobId);
        Tier tier = AbyssConfig.APOTHEOSIS.roll(random, mobId, category, floor);
        if (tier == null) return;
        var rarityId = new ResourceLocation("apotheosis", tier.key);
        LootRarity rarity = RarityRegistry.INSTANCE.getValue(rarityId);
        if (rarity == null) return;

        // Prefer a live, stage-eligible template for this species. Other species borrow the
        // combat stats of one native template with the exact tier; no mount or spawn NBT is copied.
        ApothBoss template = BossRegistry.INSTANCE.getRandomItem(random, target.getLuck(),
                boss -> boss.getEntity() == mob.getType() && stats(boss, rarity) != null,
                GameStagesCompat.IStaged.matches(target));
        if (template == null) {
            String fallback = switch (tier) {
                case UNCOMMON, RARE -> "overworld/zombie";
                case EPIC -> "the_nether/wither_skeleton";
                case MYTHIC -> "the_end/enderman";
            };
            template = BossRegistry.INSTANCE.getValue(new ResourceLocation("apotheosis", fallback));
            if (template == null || template.getWeight() <= 0 || !GameStagesCompat.hasStage(target, template.getStages())) return;
        }
        BossStats stats = stats(template, rarity);
        if (stats == null) return;
        for (var modifier : stats.modifiers()) {
            if (modifier.attribute() == Attributes.MAX_HEALTH && data.getBoolean(MobSpawnData.SKIP_RAISING_HEALTH)) continue;
            if (mob.getAttribute(modifier.attribute()) != null) modifier.apply(random, mob);
        }
        for (var effect : stats.effects()) {
            if (random.nextFloat() < effect.chance()) mob.addEffect(effect.create(random, mob instanceof Creeper ? 6000 : Integer.MAX_VALUE));
        }
        String name = NameHelper.setEntityName(random, mob);
        mob.setCustomName(mob.getCustomName().copy().withStyle(style -> style.withColor(rarity.getColor())));
        // Affix at most one compatible, already-equipped item. The wave keeps its native drops policy.
        var slots = Arrays.stream(EquipmentSlot.values())
                .filter(slot -> !mob.getItemBySlot(slot).isEmpty() && !LootCategory.forItem(mob.getItemBySlot(slot)).isNone()).toList();
        if (!slots.isEmpty()) {
            EquipmentSlot slot = slots.get(random.nextInt(slots.size()));
            mob.setItemSlot(slot, ApothBoss.modifyBossItem(mob.getItemBySlot(slot).copy(), random, name, target.getLuck(), rarity, stats));
        }
        data.putBoolean("apoth.boss", true);
        data.putString("apoth.rarity", rarityId.toString());
        if (AdventureConfig.bossGlowOnSpawn) mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 3600));
    }

    private static BossStats stats(ApothBoss boss, LootRarity rarity) {
        if (!rarity.isAtLeast(boss.getMinRarity()) || !rarity.isAtMost(boss.getMaxRarity())) return null;
        return ((ApothBossStatsAccessor) (Object) boss).spiralAbyss$stats().get(rarity);
    }
}
